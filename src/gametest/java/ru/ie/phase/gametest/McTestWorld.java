package ru.ie.phase.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import ru.ie.phase.Phase;
import ru.ie.phase.content.blocks.generic.NetGraphRebuilder;
import ru.ie.phase.declaration.Blocks;
import ru.ie.phase.foundation.net.ConnectDirection;
import ru.ie.phase.foundation.net.NetIndexed;
import ru.ie.phase.foundation.net.NetNode;
import ru.ie.phase.foundation.net.NetPort;
import ru.ie.phase.foundation.net.electrical.CableAgent;
import ru.ie.phase.foundation.net.electrical.ElectricalNetSpace;
import ru.ie.phase.foundation.net.electrical.NetConsumer;
import ru.ie.phase.foundation.net.electrical.NetGenerator;
import ru.ie.phase.scenario.BlockKind;
import ru.ie.phase.scenario.NetworkSnapshot;
import ru.ie.phase.scenario.ScenarioPos;
import ru.ie.phase.scenario.TestWorld;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Адаптер {@link TestWorld} поверх GameTest.
 *
 * <p>Позиции сценария относительны структуре: GameTestHelper сам
 * переводит их в абсолютные координаты.</p>
 *
 * <p>Для adversarial-сценариев адаптер хранит ссылки на созданные
 * сущности. Это позволяет проверить состояние уже удалённого блока
 * (например, остались ли в генераторе заявки после удаления).</p>
 */
public final class McTestWorld implements TestWorld {

    private final GameTestHelper helper;
    private final Map<ScenarioPos, BlockEntity> known = new LinkedHashMap<>();
    private final List<String> warnings = new ArrayList<>();

    public McTestWorld(GameTestHelper helper) {
        this.helper = helper;
    }

    @Override
    public void place(ScenarioPos pos, BlockKind kind) {
        helper.setBlock(toMc(pos), stateFor(kind));
        BlockEntity entity = helper.getBlockEntity(toMc(pos));
        if (entity != null) known.put(pos, entity);
    }

    @Override
    public void remove(ScenarioPos pos) {
        helper.setBlock(toMc(pos), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
    }

    @Override
    public boolean hasBlock(ScenarioPos pos, BlockKind kind) {
        return helper.getBlockState(toMc(pos)).is(blockFor(kind));
    }

    @Override
    public Optional<String> networkId(ScenarioPos pos) {
        BlockEntity blockEntity = blockEntity(pos);
        if (blockEntity instanceof NetIndexed indexed && indexed.getId() != null) {
            return Optional.of(indexed.getId().toString());
        }
        return Optional.empty();
    }

    @Override
    public NetworkSnapshot network(ScenarioPos pos) {
        BlockEntity blockEntity = helper.getBlockEntity(toMc(pos));
        if (!(blockEntity instanceof CableAgent cable)) {
            throw new IllegalStateException(
                    "в позиции " + pos + " нет кабеля: " + blockEntity);
        }
        if (cable.getId() == null) {
            throw new IllegalStateException("кабель в " + pos + " не получил сетевой id");
        }

        ServerLevel level = helper.getLevel();
        ElectricalNetSpace space = Phase.electrical(level);
        UUID cableId = cable.getId();

        Set<String> nodeIds = new LinkedHashSet<>();
        for (UUID nodeId : cable.nodes()) nodeIds.add(nodeId.toString());

        Set<String> linkIds = new LinkedHashSet<>();
        for (UUID linkId : cable.links()) linkIds.add(linkId.toString());

        Map<String, Float> lossmap = new LinkedHashMap<>();
        cable.lossmap().forEach((generatorId, loss) -> lossmap.put(generatorId.toString(), loss));

        return new NetworkSnapshot(
                cableId.toString(),
                nodeIds,
                linkIds,
                lossmap,
                space.getCableVoltage(cableId),
                blockStateText(pos));
    }

    @Override
    public Optional<Float> voltage(ScenarioPos pos) {
        BlockEntity blockEntity = blockEntity(pos);
        if (blockEntity instanceof NetGenerator generator) {
            return Optional.of(generator.getVoltage());
        }
        if (blockEntity instanceof NetConsumer consumer) {
            return Optional.of(consumer.getVoltage());
        }
        if (blockEntity instanceof CableAgent cable && cable.getId() != null) {
            return Optional.of(Phase.electrical(helper.getLevel()).getCableVoltage(cable.getId()));
        }
        return Optional.empty();
    }

    @Override
    public Optional<Float> actualVoltage(ScenarioPos pos) {
        BlockEntity blockEntity = blockEntity(pos);
        if (blockEntity instanceof NetConsumer) {
            return Optional.of(getFloat(blockEntity, "realVoltage"));
        }
        if (blockEntity instanceof NetGenerator generator) {
            return Optional.of(generator.getVoltage());
        }
        if (blockEntity instanceof CableAgent cable && cable.getId() != null) {
            return Optional.of(Phase.electrical(helper.getLevel()).getCableVoltage(cable.getId()));
        }
        return Optional.empty();
    }

    @Override
    public Optional<Float> amperage(ScenarioPos pos) {
        BlockEntity blockEntity = blockEntity(pos);
        if (blockEntity instanceof NetConsumer consumer) {
            return Optional.of(consumer.getAmperage());
        }
        if (blockEntity instanceof NetGenerator generator) {
            return Optional.of(generator.getAmperage());
        }
        return Optional.empty();
    }

    @Override
    public Optional<Float> nominalVoltage(ScenarioPos pos) {
        BlockEntity blockEntity = blockEntity(pos);
        if (blockEntity instanceof NetGenerator generator) {
            return Optional.of(generator.getNominalVoltage());
        }
        return Optional.empty();
    }

    @Override
    public Optional<Float> cableLoss(ScenarioPos pos) {
        BlockEntity blockEntity = blockEntity(pos);
        if (blockEntity instanceof CableAgent cable) {
            return Optional.of(cable.loss());
        }
        return Optional.empty();
    }

    @Override
    public List<String> agentLinks(ScenarioPos pos) {
        CableAgent cable = requireCable(pos);
        List<String> links = new ArrayList<>();
        for (UUID link : cable.links()) links.add(link.toString());
        return links;
    }

    @Override
    public List<String> nodeLinks(ScenarioPos pos) {
        CableAgent cable = requireCable(pos);
        List<String> links = new ArrayList<>();
        for (UUID node : cable.nodes()) links.add(node.toString());
        return links;
    }

    @Override
    public boolean hasSelfLink(ScenarioPos pos) {
        CableAgent cable = requireCable(pos);
        UUID id = cable.getId();
        return id != null && (cable.links().contains(id) || cable.nodes().contains(id));
    }

    @Override
    public boolean hasDuplicateLinks(ScenarioPos pos) {
        CableAgent cable = requireCable(pos);
        return cable.links().size() != new LinkedHashSet<>(cable.links()).size()
                || cable.nodes().size() != new LinkedHashSet<>(cable.nodes()).size();
    }

    @Override
    public Optional<Float> storedPower(ScenarioPos generator, ScenarioPos consumer) {
        BlockEntity consumerEntity = helper.getBlockEntity(toMc(consumer));
        if (!(consumerEntity instanceof NetIndexed indexed) || indexed.getId() == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(statements(blockEntity(generator)).get(indexed.getId()));
    }

    @Override
    public int pendingConsumerCount(ScenarioPos generator) {
        return statements(blockEntity(generator)).size();
    }

    @Override
    public Optional<Float> loss(ScenarioPos cable, String generatorId) {
        CableAgent agent = requireCable(cable);
        UUID id;
        try {
            id = UUID.fromString(generatorId);
        } catch (IllegalArgumentException error) {
            return Optional.empty();
        }
        return Optional.ofNullable(agent.lossmap().get(id));
    }

    @Override
    public Map<String, Float> finiteValues(ScenarioPos pos) {
        BlockEntity blockEntity = blockEntity(pos);
        Map<String, Float> values = new LinkedHashMap<>();

        if (blockEntity instanceof CableAgent cable) {
            if (cable.getId() != null) {
                values.put("cableVoltage",
                        Phase.electrical(helper.getLevel()).getCableVoltage(cable.getId()));
            }
            values.put("loss", cable.loss());
            cable.lossmap().forEach((id, loss) -> values.put("loss:" + id, loss));
        }
        if (blockEntity instanceof NetGenerator generator) {
            values.put("voltage", generator.getVoltage());
            values.put("nominalVoltage", generator.getNominalVoltage());
            values.put("amperage", generator.getAmperage());
            values.put("drop", getFloat(blockEntity, "drop"));
            values.put("usedPower", getFloat(blockEntity, "usedPower"));
            statements(blockEntity).forEach((id, power) -> values.put("statement:" + id, power));
        }
        if (blockEntity instanceof NetConsumer consumer) {
            values.put("nominalVoltage", consumer.getVoltage());
            values.put("actualVoltage", getFloat(blockEntity, "realVoltage"));
            values.put("amperage", consumer.getAmperage());
            values.put("effectivity", getFloat(blockEntity, "effectivity"));
        }

        return values;
    }

    @Override
    public boolean spaceContains(String id) {
        ElectricalNetSpace space = Phase.electrical(helper.getLevel());
        UUID uuid;
        try {
            uuid = UUID.fromString(id);
        } catch (IllegalArgumentException error) {
            return false;
        }

        for (String fieldName : List.of("agents", "nodes")) {
            Object value = get(space, fieldName);
            if (value instanceof Map<?, ?> map && map.containsKey(uuid)) return true;
        }
        return false;
    }

    @Override
    public void connect(ScenarioPos from, ScenarioPos to) {
        ConnectDirection direction = directionBetween(absolute(from), absolute(to));
        NetPort me = requirePort(from, direction);
        NetPort neighbor = requirePort(to, direction.invert());
        NetGraphRebuilder.connect(Phase.electrical(helper.getLevel()), me, neighbor, direction);
    }

    @Override
    public void connectSelf(ScenarioPos cable) {
        NetPort port = requirePort(cable, ConnectDirection.UP);
        NetGraphRebuilder.connect(Phase.electrical(helper.getLevel()), port, port, ConnectDirection.UP);
    }

    @Override
    public void injectAmperage(ScenarioPos pos, float value) {
        setFloat(blockEntity(pos), "amperage", value);
    }

    @Override
    public void forceConsumerPower(ScenarioPos generator, ScenarioPos consumer, float power) {
        BlockEntity generatorEntity = blockEntity(generator);
        if (!(generatorEntity instanceof NetGenerator netGenerator)) {
            throw new IllegalStateException("в позиции " + generator + " нет генератора");
        }
        BlockEntity consumerEntity = helper.getBlockEntity(toMc(consumer));
        if (!(consumerEntity instanceof NetIndexed indexed) || indexed.getId() == null) {
            throw new IllegalStateException("у потребителя в " + consumer + " нет сетевого id");
        }
        netGenerator.updateConsumer(indexed.getId(), power);
    }

    @Override
    public void recalculate(ScenarioPos consumer) {
        BlockEntity consumerEntity = blockEntity(consumer);
        if (!(consumerEntity instanceof NetIndexed indexed) || indexed.getId() == null) {
            throw new IllegalStateException("у потребителя в " + consumer + " нет сетевого id");
        }
        Phase.electrical(helper.getLevel()).updatePowerStatement(indexed.getId());
    }

    @Override
    public void reload(List<ScenarioPos> positions, boolean reverse) {
        ElectricalNetSpace space = Phase.electrical(helper.getLevel());

        List<BlockEntity> entities = new ArrayList<>();
        for (ScenarioPos pos : positions) {
            BlockEntity entity = helper.getBlockEntity(toMc(pos));
            if (entity == null || entity.isRemoved()) continue;
            entities.add(entity);
        }

        // Симуляция нового сервера только для своего сценария: отцепляем
        // свои элементы от общего пространства, не трогая соседние тесты,
        // которые GameTest исполняет в этом же мире параллельно.
        for (BlockEntity entity : entities) {
            if (entity instanceof CableAgent cable && cable.getId() != null) {
                space.removeAgent(cable.getId());
            }
        }
        for (BlockEntity entity : entities) {
            if (entity instanceof NetNode node && node.getId() != null) {
                space.removeNode(node.getId());
            }
        }

        // save -> load: связи и lossmap не сохраняются и сбрасываются.
        HolderLookup.Provider provider = registryAccess();
        for (BlockEntity entity : entities) {
            CompoundTag tag = entity.saveWithoutMetadata(provider);
            entity.loadWithComponents(tag, provider);
        }

        List<BlockEntity> order = new ArrayList<>(entities);
        if (reverse) Collections.reverse(order);
        for (BlockEntity entity : order) entity.onLoad();
    }

    @Override
    public void unloadChunks(List<ScenarioPos> positions) {
        Set<BlockEntity> unloaded = new LinkedHashSet<>();
        for (ScenarioPos pos : positions) {
            BlockEntity entity = helper.getBlockEntity(toMc(pos));
            if (entity == null || entity.isRemoved()) continue;
            unloaded.add(entity);
        }

        // Порядок как в LevelChunk.clearAllBlockEntities.
        for (BlockEntity entity : unloaded) entity.onChunkUnloaded();
        for (BlockEntity entity : unloaded) entity.setRemoved();
    }

    @Override
    public void repeatOnLoad(ScenarioPos pos) {
        requireLive(pos).onLoad();
    }

    @Override
    public List<String> warnings() {
        return List.copyOf(warnings);
    }

    @Override
    public void roundTripNbt(ScenarioPos pos) {
        BlockEntity entity = requireLive(pos);
        HolderLookup.Provider provider = registryAccess();
        CompoundTag tag = entity.saveWithoutMetadata(provider);

        // Портим поля в памяти, чтобы доказать, что load реально их восстановил.
        set(entity, "id", UUID.randomUUID());
        if (entity instanceof CableAgent) {
            setFloat(entity, "loss", 9f);
        }
        if (entity instanceof NetConsumer) {
            setFloat(entity, "amperage", 123f);
        }
        // D7: drop/usedPower — вычисляемые, в NBT не сохраняются;
        // их намеренно не трогаем и не проверяем как persisted.

        entity.loadWithComponents(tag, provider);
    }

    @Override
    public void corruptNbt(ScenarioPos pos) {
        BlockEntity entity = requireLive(pos);
        HolderLookup.Provider provider = registryAccess();
        CompoundTag tag = entity.saveWithoutMetadata(provider);

        if (entity instanceof CableAgent) {
            // Битый loss и старый формат связей (Java-сериализация).
            tag.putString("loss", "corrupt");
            tag.putByteArray("links", new byte[]{1, 2, 3});
            tag.putByteArray("lossmap", new byte[]{4, 5, 6});
        } else if (entity instanceof NetConsumer) {
            // Битый тип: float-поле заменено строкой.
            tag.putString("amperage", "corrupt");
        } else if (entity instanceof NetGenerator) {
            // Битый id: сущность получит новый id при onLoad.
            tag.putString("netid", "corrupt");
        }

        try (WarnCapture capture = WarnCapture.start()) {
            entity.loadWithComponents(tag, provider);
            warnings.addAll(capture.messages());
        }
    }

    @Override
    public void afterTicks(int ticks, Runnable continuation) {
        if (ticks <= 0) {
            continuation.run();
            return;
        }
        helper.runAfterDelay(ticks, continuation);
    }

    @Override
    public void succeed() {
        helper.succeed();
    }

    @Override
    public void fail(String message) {
        helper.fail(message);
    }

    @Override
    public String describe() {
        return "dimension=" + helper.getLevel().dimension().location()
                + ", tick=" + helper.getTick();
    }

    // ------------------------------------------------------------------
    // Внутренние помощники
    // ------------------------------------------------------------------

    private BlockEntity blockEntity(ScenarioPos pos) {
        BlockEntity current = helper.getLevel().getBlockEntity(helper.absolutePos(toMc(pos)));
        if (current != null) {
            known.put(pos, current);
            return current;
        }
        BlockEntity cached = known.get(pos);
        if (cached == null) {
            throw new IllegalStateException("в позиции " + pos + " нет сущности");
        }
        return cached;
    }

    private BlockEntity requireLive(ScenarioPos pos) {
        BlockEntity entity = helper.getBlockEntity(toMc(pos));
        if (entity == null) {
            throw new IllegalStateException("в позиции " + pos + " нет сущности");
        }
        known.put(pos, entity);
        return entity;
    }

    private CableAgent requireCable(ScenarioPos pos) {
        BlockEntity entity = blockEntity(pos);
        if (!(entity instanceof CableAgent cable)) {
            throw new IllegalStateException("в позиции " + pos + " нет кабеля");
        }
        return cable;
    }

    private NetPort requirePort(ScenarioPos pos, ConnectDirection direction) {
        BlockEntity entity = requireLive(pos);
        NetPort port = NetGraphRebuilder.resolvePort(entity, direction);
        if (port == null || port.getId() == null) {
            throw new IllegalStateException("порт в " + pos + " не разрешён в направлении " + direction);
        }
        return port;
    }

    @SuppressWarnings("unchecked")
    private Map<UUID, Float> statements(BlockEntity generator) {
        Object value = get(generator, "consumerStatements");
        if (value instanceof Map<?, ?> map) return (Map<UUID, Float>) map;
        throw new IllegalStateException("у сущности нет consumerStatements: " + generator);
    }

    private HolderLookup.Provider registryAccess() {
        return helper.getLevel().registryAccess();
    }

    private BlockPos absolute(ScenarioPos pos) {
        return helper.absolutePos(toMc(pos));
    }

    private ConnectDirection directionBetween(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX();
        int dy = to.getY() - from.getY();
        int dz = to.getZ() - from.getZ();

        if (dx == 1 && dy == 0 && dz == 0) return ConnectDirection.EAST;
        if (dx == -1 && dy == 0 && dz == 0) return ConnectDirection.WEST;
        if (dx == 0 && dy == 1 && dz == 0) return ConnectDirection.UP;
        if (dx == 0 && dy == -1 && dz == 0) return ConnectDirection.DOWN;
        if (dx == 0 && dy == 0 && dz == 1) return ConnectDirection.SOUTH;
        if (dx == 0 && dy == 0 && dz == -1) return ConnectDirection.NORTH;

        // Несоседние порты: направление не имеет физического смысла,
        // но нужно для хранения инъецированной связи.
        return ConnectDirection.UP;
    }

    private String blockStateText(ScenarioPos pos) {
        return helper.getBlockState(toMc(pos)).toString();
    }

    private BlockState stateFor(BlockKind kind) {
        return blockFor(kind).defaultBlockState();
    }

    private net.minecraft.world.level.block.Block blockFor(BlockKind kind) {
        return switch (kind) {
            case GENERATOR -> Blocks.GENERATOR.get();
            case CONSUMER -> Blocks.CONSUMER.get();
            case COPPER_CABLE -> Blocks.COPPER_CABLE.get();
            case IRON_CABLE -> Blocks.IRON_CABLE.get();
            case GOLD_CABLE -> Blocks.GOLD_CABLE.get();
        };
    }

    private static BlockPos toMc(ScenarioPos pos) {
        return new BlockPos(pos.x(), pos.y(), pos.z());
    }

    private static Object get(Object target, String name) {
        try {
            Field field = findField(target.getClass(), name);
            return field.get(target);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(
                    "не удалось прочитать поле '" + name + "' у " + target.getClass().getName(),
                    error);
        }
    }

    private static float getFloat(Object target, String name) {
        return ((Number) get(target, name)).floatValue();
    }

    private static void set(Object target, String name, Object value) {
        try {
            Field field = findField(target.getClass(), name);
            field.set(target, value);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(
                    "не удалось записать поле '" + name + "' у " + target.getClass().getName(),
                    error);
        }
    }

    private static void setFloat(Object target, String name, float value) {
        set(target, name, value);
    }

    private static Field findField(Class<?> type, String name) throws NoSuchFieldException {
        Class<?> current = type;
        while (current != null) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }
}

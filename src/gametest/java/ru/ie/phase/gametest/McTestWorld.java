package ru.ie.phase.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.gametest.framework.GameTestHelper;
import ru.ie.phase.Phase;
import ru.ie.phase.declaration.Blocks;
import ru.ie.phase.foundation.net.NetIndexed;
import ru.ie.phase.foundation.net.electrical.CableAgent;
import ru.ie.phase.foundation.net.electrical.ElectricalNetSpace;
import ru.ie.phase.foundation.net.electrical.NetConsumer;
import ru.ie.phase.foundation.net.electrical.NetGenerator;
import ru.ie.phase.scenario.BlockKind;
import ru.ie.phase.scenario.NetworkSnapshot;
import ru.ie.phase.scenario.ScenarioPos;
import ru.ie.phase.scenario.TestWorld;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Адаптер {@link TestWorld} поверх GameTest.
 *
 * <p>Позиции сценария относительны структуре: GameTestHelper сам
 * переводит их в абсолютные координаты.</p>
 */
public final class McTestWorld implements TestWorld {

    private final GameTestHelper helper;

    public McTestWorld(GameTestHelper helper) {
        this.helper = helper;
    }

    @Override
    public void place(ScenarioPos pos, BlockKind kind) {
        helper.setBlock(toMc(pos), stateFor(kind));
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
        BlockEntity blockEntity = helper.getBlockEntity(toMc(pos));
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
        BlockEntity blockEntity = helper.getBlockEntity(toMc(pos));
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
}

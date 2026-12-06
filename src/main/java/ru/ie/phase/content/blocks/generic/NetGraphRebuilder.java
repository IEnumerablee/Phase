package ru.ie.phase.content.blocks.generic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import ru.ie.phase.Phase;
import ru.ie.phase.foundation.net.ConnectDirection;
import ru.ie.phase.foundation.net.NetNode;
import ru.ie.phase.foundation.net.NetPort;
import ru.ie.phase.foundation.net.NetPortHost;
import ru.ie.phase.foundation.net.electrical.CableAgent;
import ru.ie.phase.foundation.net.electrical.ElectricalNetSpace;

import java.util.UUID;

/**
 * Адаптер пересборки графа сети из мира.
 *
 * <p>Связи не хранятся в NBT: после загрузки сущность обходит шесть соседних
 * позиций и идемпотентно восстанавливает связи через пространство сети.
 * Если соседний чанк ещё не загружен, связь оставляет его собственный
 * {@code onLoad}. Клиент граф не собирает.</p>
 */
public final class NetGraphRebuilder {

    private NetGraphRebuilder() {
    }

    /**
     * Пересобрать связи вокруг загруженной сущности.
     */
    public static void rebuild(BlockEntity self) {
        if (self == null) return;

        Level level = self.getLevel();
        if (level == null || level.isClientSide) return;

        ElectricalNetSpace space = Phase.electrical(level);
        BlockPos pos = self.getBlockPos();

        for (ConnectDirection dir : ConnectDirection.values()) {
            NetPort me = resolvePort(self, dir);
            if (me == null || me.getId() == null) continue;

            BlockPos neighborPos = relative(pos, dir);

            // Чанк соседа может быть ещё не загружен. Не форсируем загрузку:
            // собственный onLoad соседа досоединит связь.
            if (!level.hasChunkAt(neighborPos)) continue;

            BlockEntity neighborEntity = level.getBlockEntity(neighborPos);
            NetPort neighbor = resolvePort(neighborEntity, dir.invert());
            if (neighbor == null || neighbor.getId() == null) continue;

            connect(space, me, neighbor, dir);
        }
    }

    /**
     * Идемпотентно соединить два порта в направлении {@code me -> neighbor}.
     */
    public static void connect(ElectricalNetSpace space, NetPort me, NetPort neighbor, ConnectDirection dir) {
        if (space == null || me == null || neighbor == null) return;

        UUID meId = me.getId();
        UUID neighborId = neighbor.getId();
        if (meId == null || neighborId == null || meId.equals(neighborId)) return;

        if (me instanceof CableAgent && neighbor instanceof CableAgent) {
            space.connectAgent2Agent(meId, neighborId, dir);
            return;
        }

        if (me instanceof CableAgent && neighbor instanceof NetNode) {
            space.connectAgent2Node(meId, neighborId, dir);
            return;
        }

        if (me instanceof NetNode && neighbor instanceof CableAgent) {
            space.connectAgent2Node(neighborId, meId, dir.invert());
        }
    }

    /**
     * Разрешить порт сущности: {@link NetPortHost#getPort(ConnectDirection)},
     * иначе сама сущность как {@link NetPort}.
     */
    @Nullable
    public static NetPort resolvePort(@Nullable BlockEntity blockEntity, @Nullable ConnectDirection direction) {
        if (blockEntity == null) return null;
        if (blockEntity instanceof NetPortHost host)
            return direction == null ? null : host.getPort(direction);
        if (blockEntity instanceof NetPort port) return port;
        return null;
    }

    private static BlockPos relative(BlockPos pos, ConnectDirection dir) {
        switch (dir) {
            case NORTH:
                return pos.north();
            case SOUTH:
                return pos.south();
            case WEST:
                return pos.west();
            case EAST:
                return pos.east();
            case UP:
                return pos.above();
            case DOWN:
                return pos.below();
            default:
                throw new IllegalArgumentException("Unknown direction: " + dir);
        }
    }
}

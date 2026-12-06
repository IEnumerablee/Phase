package ru.ie.phase.content.blocks.generic;

import net.minecraft.core.BlockPos;
import ru.ie.phase.foundation.net.ConnectDirection;

/**
 * Адаптер: разрешает направление связи из двух позиций.
 * Ядро не знает {@link BlockPos}.
 */
public final class ConnectDirections {

    private ConnectDirections() {
    }

    public static ConnectDirection getDir(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX();
        int dy = to.getY() - from.getY();
        int dz = to.getZ() - from.getZ();

        if(dy > 0) return ConnectDirection.UP;
        if(dy < 0) return ConnectDirection.DOWN;
        if(dz < 0) return ConnectDirection.NORTH;
        if(dz > 0) return ConnectDirection.SOUTH;
        if(dx > 0) return ConnectDirection.EAST;
        if(dx < 0) return ConnectDirection.WEST;

        throw new IllegalArgumentException("Positions cannot be the equal");
    }
}

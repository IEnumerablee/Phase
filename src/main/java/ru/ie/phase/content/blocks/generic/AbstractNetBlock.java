package ru.ie.phase.content.blocks.generic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.ie.phase.foundation.net.ConnectDirection;
import ru.ie.phase.foundation.net.NetPort;
import ru.ie.phase.foundation.net.NetPortHost;

public abstract class AbstractNetBlock extends Block {

    public AbstractNetBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void onRemove(@NotNull BlockState state, Level level, @NotNull BlockPos pos, @NotNull BlockState state2, boolean p_60519_)
    {
        if(!level.isClientSide() && state2.isAir()) {
            NetPort me = resolvePort(level.getBlockEntity(pos), null);
            if(me != null) remove(level, me);
        }
        super.onRemove(state, level, pos, state2, p_60519_);
    }

    @Override
    public void neighborChanged(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos thisPos, @NotNull Block block, @NotNull BlockPos neighborPos, boolean p_60514_)
    {
        super.neighborChanged(state, level, thisPos, block, neighborPos, p_60514_);

        if(!level.isClientSide()) {
            ConnectDirection dir = ConnectDirections.getDir(thisPos, neighborPos);

            NetPort me = resolvePort(level.getBlockEntity(thisPos), dir);
            NetPort neighbor = resolvePort(level.getBlockEntity(neighborPos), dir.invert());

            if(me != null && neighbor != null)
                connect(level, neighbor, me, dir);
        }
    }

    @Nullable
    protected static NetPort resolvePort(@Nullable BlockEntity blockEntity, @Nullable ConnectDirection direction){
        if(blockEntity instanceof NetPort port) return port;
        if(direction != null && blockEntity instanceof NetPortHost host) return host.getPort(direction);
        return null;
    }

    protected abstract void connect(Level level, NetPort neighbor, NetPort me, ConnectDirection dir);

    protected abstract void remove(Level level, NetPort me);
}

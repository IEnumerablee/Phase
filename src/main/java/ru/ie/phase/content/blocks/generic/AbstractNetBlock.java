package ru.ie.phase.content.blocks.generic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import ru.ie.phase.foundation.net.ConnectDirection;
import ru.ie.phase.foundation.net.NetPort;
import ru.ie.phase.foundation.net.NetPortHost;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public abstract class AbstractNetBlock extends Block {

    public AbstractNetBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onRemove(@NotNull BlockState state, Level level, @NotNull BlockPos pos, @NotNull BlockState state2, boolean p_60519_)
    {
        if(!level.isClientSide() && state2.isAir()) {
            BlockEntity blockEntity = level.getBlockEntity(pos);

            if(blockEntity instanceof NetPortHost host) {
                Set<UUID> removed = new HashSet<>();
                for(ConnectDirection dir : ConnectDirection.values()) {
                    NetPort port = host.getPort(dir);
                    if(port == null || port.getId() == null) continue;
                    if(removed.add(port.getId())) remove(level, port);
                }
            } else {
                NetPort me = NetGraphRebuilder.resolvePort(blockEntity, null);
                if(me != null && me.getId() != null) remove(level, me);
            }
        }
        super.onRemove(state, level, pos, state2, p_60519_);
    }

    @Override
    protected void neighborChanged(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos thisPos, @NotNull Block block, @NotNull BlockPos neighborPos, boolean p_60514_)
    {
        super.neighborChanged(state, level, thisPos, block, neighborPos, p_60514_);

        if(!level.isClientSide()) {
            ConnectDirection dir = ConnectDirections.getDir(thisPos, neighborPos);

            NetPort me = NetGraphRebuilder.resolvePort(level.getBlockEntity(thisPos), dir);
            NetPort neighbor = NetGraphRebuilder.resolvePort(level.getBlockEntity(neighborPos), dir.invert());

            // Порт мог ещё не получить id: его собственный onLoad досоединит.
            if(me != null && neighbor != null && me.getId() != null && neighbor.getId() != null
                    && !me.getId().equals(neighbor.getId()))
                connect(level, neighbor, me, dir);
        }
    }

    protected abstract void connect(Level level, NetPort neighbor, NetPort me, ConnectDirection dir);

    protected abstract void remove(Level level, NetPort me);
}

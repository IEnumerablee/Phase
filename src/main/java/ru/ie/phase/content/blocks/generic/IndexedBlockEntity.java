package ru.ie.phase.content.blocks.generic;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

public abstract class IndexedBlockEntity extends BlockEntity {

    protected UUID id;

    public IndexedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public final void onLoad() {
        if(this.level != null && !this.level.isClientSide) {
            if(id == null)
                createId();
            else
                registerId();

            NetGraphRebuilder.rebuild(this);
        }
    }

    /**
     * D2: при выгрузке чанка сущность уходит из пространства сети.
     * Блок при этом не удаляется: id остаётся в NBT, а на загрузке
     * {@link #onLoad()} зарегистрирует его снова и пересоберёт граф.
     */
    @Override
    public void onChunkUnloaded() {
        if(level != null && !level.isClientSide)
            NetGraphRebuilder.detach(this);
        super.onChunkUnloaded();
    }

    @Override
    protected void saveAdditional(CompoundTag nbt)
    {
        super.saveAdditional(nbt);
        if(id != null)
            nbt.putUUID("netid", id);
    }

    @Override
    public void load(CompoundTag nbt)
    {
        super.load(nbt);

        // Отсутствующий или битый netid не должен ронять загрузку:
        // сущность получит новый id в onLoad.
        id = nbt.hasUUID("netid") ? nbt.getUUID("netid") : null;
    }

    public final UUID getId(){
        return id;
    }

    protected abstract void createId();

    protected abstract void registerId();

}

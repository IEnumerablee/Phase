package ru.ie.phase.content.blocks.cable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import ru.ie.phase.Phase;
import ru.ie.phase.content.blocks.generic.IndexedBlockEntity;
import ru.ie.phase.declaration.BlockEntities;
import ru.ie.phase.foundation.net.*;
import ru.ie.phase.foundation.net.electrical.CableAgent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@NetElement(netTypeId = "electrical")
public class CableEntity extends IndexedBlockEntity implements CableAgent {

    private float loss;
    private Map<UUID, Float> lossmap = new HashMap<>();

    private DirectionalLinkHolder linkHolder = new DirectionalLinkHolder();

    public CableEntity(BlockEntityType<CableEntity> blockEntityType, BlockPos pos, BlockState state) {
        super(blockEntityType, pos, state);
    }

    public static CableEntity create(BlockPos pos, BlockState state, float loss){
        CableEntity entity = new CableEntity(BlockEntities.CABLE_ENTITY.get(), pos, state);
        entity.loss = loss;
        entity.linkHolder = new DirectionalLinkHolder();
        return entity;
    }

    @Override
    public void createLink(UUID id, ConnectDirection dir, LinkType linkType){
        linkHolder.changeLink(dir, linkType, id);
    }

    @Override
    public void removeLink(UUID id) {
        linkHolder.disconnect(id);
    }

    @Override
    protected void saveAdditional(CompoundTag nbt, HolderLookup.Provider registries)
    {
        super.saveAdditional(nbt, registries);
        nbt.putFloat("loss", loss);
    }

    @Override
    protected void loadAdditional(CompoundTag nbt, HolderLookup.Provider registries)
    {
        super.loadAdditional(nbt, registries);

        if(nbt.contains("loss", 99)) {
            loss = nbt.getFloat("loss");
        } else {
            loss = 0f;
            if(nbt.contains("loss"))
                Phase.LOGGER.warn("Invalid loss at {} (key 'loss'); using 0", getBlockPos());
            else
                Phase.LOGGER.warn("Missing loss at {} (key 'loss'); using 0", getBlockPos());
        }

        // Связи и lossmap не хранятся: пересобираются из мира и расчёта.
        // Старые данные связей (Java-сериализация) намеренно игнорируются.
        if(nbt.contains("netdata") || nbt.contains("links") || nbt.contains("lossmap"))
            Phase.LOGGER.warn("Ignoring legacy link data at {} (keys 'netdata'/'links'/'lossmap'); links are rebuilt from world",
                    getBlockPos());

        lossmap = new HashMap<>();
        linkHolder = new DirectionalLinkHolder();
    }

    public ConnectDirection getDir(UUID id){
        return linkHolder.getDirection(id);
    }

    @Override
    public Map<UUID, Float> lossmap() {
        return lossmap;
    }

    @Override
    public List<UUID> nodes() {
        return linkHolder.getLinks(LinkType.NODE);
    }

    @Override
    public List<UUID> links() {
        return linkHolder.getLinks(LinkType.AGENT);
    }

    @Override
    public float loss() {
        return loss;
    }

    @Override
    protected void createId() {
        id = Phase.electrical(level).createAgent(this);
    }

    @Override
    protected void registerId() {
        Phase.electrical(level).addAgent(id, this);
    }
}

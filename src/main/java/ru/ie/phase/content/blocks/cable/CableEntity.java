package ru.ie.phase.content.blocks.cable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import ru.ie.phase.Phase;
import ru.ie.phase.content.blocks.generic.IndexedBlockEntity;
import ru.ie.phase.declaration.BlockEntities;
import ru.ie.phase.foundation.net.*;
import ru.ie.phase.foundation.net.electrical.CableAgent;
import ru.ie.phase.utils.Utils;

import java.io.IOException;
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
    protected void saveAdditional(CompoundTag nbt)
    {
        super.saveAdditional(nbt);
        nbt.putFloat("loss", loss);

        try {
            byte[] netdata = Utils.writeToByteArray(lossmap, linkHolder);
            nbt.putByteArray("netdata", netdata);
        } catch (IOException e) {
            BlockPos pos = getBlockPos();
            Phase.LOGGER.error("Failed to save netdata for block %s %s %s)".formatted(pos.getX(), pos.getY(), pos.getZ()));
            throw new RuntimeException(e);
        }
    }

    @Override
    public void load(CompoundTag nbt)
    {
        super.load(nbt);
        loss = nbt.getFloat("loss");

        lossmap = new HashMap<>();
        linkHolder = new DirectionalLinkHolder();

        if(!nbt.contains("netdata")) return;

        byte[] byteNetdata = nbt.getByteArray("netdata");
        if(byteNetdata.length == 0) return;

        try {
            Object[] netdata = Utils.readByteArray(byteNetdata);

            lossmap = (Map<UUID, Float>) netdata[0];
            linkHolder = (DirectionalLinkHolder) netdata[1];

            if(lossmap == null) lossmap = new HashMap<>();
            if(linkHolder == null) linkHolder = new DirectionalLinkHolder();

        } catch (IOException | ClassNotFoundException | IndexOutOfBoundsException | ClassCastException e) {
            BlockPos pos = getBlockPos();
            Phase.LOGGER.error("Failed to load netdata for block %s %s %s)".formatted(pos.getX(), pos.getY(), pos.getZ()));
            lossmap = new HashMap<>();
            linkHolder = new DirectionalLinkHolder();
        }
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

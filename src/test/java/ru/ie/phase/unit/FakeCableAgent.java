package ru.ie.phase.unit;

import ru.ie.phase.foundation.net.ConnectDirection;
import ru.ie.phase.foundation.net.DirectionalLinkHolder;
import ru.ie.phase.foundation.net.LinkType;
import ru.ie.phase.foundation.net.NetElement;
import ru.ie.phase.foundation.net.electrical.CableAgent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Кабель без Minecraft: те же связи и карта потерь, что у CableEntity.
 */
@NetElement(netTypeId = "electrical")
public class FakeCableAgent implements CableAgent {

    private final UUID id;
    private final float loss;

    private final Map<UUID, Float> lossmap = new HashMap<>();
    private final DirectionalLinkHolder linkHolder = new DirectionalLinkHolder();

    public FakeCableAgent(UUID id, float loss) {
        this.id = id;
        this.loss = loss;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public void createLink(UUID linkId, ConnectDirection dir, LinkType linkType) {
        linkHolder.changeLink(dir, linkType, linkId);
    }

    @Override
    public void removeLink(UUID linkId) {
        linkHolder.disconnect(linkId);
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
    public Map<UUID, Float> lossmap() {
        return lossmap;
    }

    @Override
    public float loss() {
        return loss;
    }

    public ConnectDirection getDir(UUID linkId) {
        return linkHolder.getDirection(linkId);
    }
}

package ru.ie.phase.foundation.net;

import javax.annotation.Nullable;
import java.io.Serializable;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

public class DirectionalLinkHolder implements Serializable {

    private final HashMap<ConnectDirection, LinkEntry> links = new HashMap<>();

    public DirectionalLinkHolder(){
        initLinks();
    }

    public void changeLink(ConnectDirection dir, LinkType linkType, @Nullable UUID id)
    {
        LinkEntry entry = links.get(dir);
        if(entry == null) return;

        entry.linkType = linkType;
        entry.linkId = id;
    }

    public void disconnect(UUID id)
    {
        for(LinkEntry entry : links.values()){
            if(entry.linkId != null && entry.linkId.equals(id)){
                entry.linkType = LinkType.NONE;
                entry.linkId = null;
                return;
            }
        }
    }

    public ConnectDirection getDirection(UUID id)
    {
        for(ConnectDirection dir : ConnectDirection.values()){
            LinkEntry entry = links.get(dir);
            if(entry.linkId != null && entry.linkId.equals(id)) return dir;
        }
        throw new IllegalArgumentException("id not found");
    }

    public List<UUID> getLinks(LinkType linkType)
    {
        return links.values().stream()
                .filter(linkEntry -> linkEntry.linkType == linkType)
                .map(linkEntry -> linkEntry.linkId)
                .toList();
    }

    private void initLinks(){
        for(ConnectDirection direction : ConnectDirection.values())
            links.put(direction, new LinkEntry());
    }

    private static class LinkEntry implements Serializable
    {
        LinkEntry(){
            linkType = LinkType.NONE;
        }

        @Nullable UUID linkId;
        LinkType linkType;

    }
}

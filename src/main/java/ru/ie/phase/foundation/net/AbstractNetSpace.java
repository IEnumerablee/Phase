package ru.ie.phase.foundation.net;

import ru.ie.phase.utils.HashRegistry;
import ru.ie.phase.utils.Utils;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public abstract class AbstractNetSpace<T extends Agent> {

    protected final HashRegistry<NetNode> nodes = new HashRegistry<>();
    protected final HashRegistry<T> agents = new HashRegistry<>();

    protected final Map<UUID, UUID> nodeJoints = new HashMap<>();

    public final UUID createAgent(T agent){
        Utils.checkElement(agent);
        return agents.create(agent);
    }

    public final void addAgent(UUID id, T agent){
        Utils.checkElement(agent);
        agents.put(id, agent);
    }

    public final UUID createNode(NetNode node){
        Utils.checkElement(node);
        return nodes.create(node);
    }

    public final void addNode(UUID id, NetNode node){
        Utils.checkElement(node);
        nodes.put(id, node);
    }

    public void connectAgent2Agent(UUID a1, UUID a2, ConnectDirection dir)
    {
        Agent agent1 = agents.get(a1);
        Agent agent2 = agents.get(a2);

        if(agent1 == null || agent2 == null) return;

        agent1.createLink(a2, dir, LinkType.AGENT);
        agent2.createLink(a1, dir.invert(), LinkType.AGENT);
    }

    public void connectAgent2Node(UUID agentId, UUID nodeId, ConnectDirection dir)
    {
        if(nodeJoints.containsKey(nodeId)) return;

        Agent agent = agents.get(agentId);
        if(agent == null) return;

        agent.createLink(nodeId, dir, LinkType.NODE);
        nodeJoints.put(nodeId, agentId);
    }

    public void removeAgent(UUID id)
    {
        Agent agent = agents.remove(id);
        if(agent == null) return;

        for(UUID linkId : agent.links()){
            Agent linked = agents.get(linkId);
            if(linked != null) linked.removeLink(id);
        }

        for(UUID nodeId : agent.nodes())
            nodeJoints.remove(nodeId);
    }

    public void removeNode(UUID id)
    {
        UUID agentId = nodeJoints.remove(id);

        if(agentId != null){
            Agent agent = agents.get(agentId);
            if(agent != null) agent.removeLink(id);
        }

        nodes.remove(id);
    }
}

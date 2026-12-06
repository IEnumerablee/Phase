package ru.ie.phase.content.blocks.generic;

import net.minecraft.world.level.Level;
import ru.ie.phase.Phase;
import ru.ie.phase.foundation.net.ConnectDirection;
import ru.ie.phase.foundation.net.NetPort;
import ru.ie.phase.foundation.net.electrical.CableAgent;

public class NodeBlock extends AbstractNetBlock {
    public NodeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected final void connect(Level level, NetPort neighbor, NetPort me, ConnectDirection dir) {
        if(neighbor instanceof CableAgent)
            Phase.electrical(level).connectAgent2Node(neighbor.getId(), me.getId(), dir.invert());
    }

    @Override
    protected final void remove(Level level, NetPort me) {
        Phase.electrical(level).removeNode(me.getId());
    }
}

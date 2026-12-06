package ru.ie.phase.unit;

import ru.ie.phase.foundation.net.NetElement;
import ru.ie.phase.foundation.net.NetNode;

import java.util.UUID;

/**
 * Простой сетевой узел без Minecraft.
 */
@NetElement(netTypeId = "electrical")
public class FakeNetNode implements NetNode {

    private final UUID id;

    public FakeNetNode(UUID id) {
        this.id = id;
    }

    @Override
    public UUID getId() {
        return id;
    }
}

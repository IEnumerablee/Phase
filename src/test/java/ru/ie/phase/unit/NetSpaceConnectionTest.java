package ru.ie.phase.unit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.ie.phase.foundation.net.ConnectDirection;
import ru.ie.phase.foundation.net.electrical.ElectricalNetSpace;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L1: связи, отключение и идемпотентность.
 */
class NetSpaceConnectionTest {

    @Test
    @DisplayName("U-C01: подключение кабеля к узлу создаёт связь")
    void uC01_connectCableToNode_createsLink() {
        ElectricalNetSpace space = UnitFixtures.newSpace();
        FakeCableAgent cable = new FakeCableAgent(UnitFixtures.CABLE_A, 0f);
        FakeConsumer consumer = new FakeConsumer(UnitFixtures.CONSUMER, 220f, 10f);

        space.addAgent(UnitFixtures.CABLE_A, cable);
        space.addNode(UnitFixtures.CONSUMER, consumer);

        space.connectAgent2Node(UnitFixtures.CABLE_A, UnitFixtures.CONSUMER, ConnectDirection.NORTH);

        assertTrue(cable.nodes().contains(UnitFixtures.CONSUMER),
                "кабель должен видеть подключённый узел");
    }

    @Test
    @DisplayName("U-C02: отключение узла убирает связь")
    void uC02_disconnectNode_removesLink() {
        ElectricalNetSpace space = UnitFixtures.newSpace();
        FakeCableAgent cable = new FakeCableAgent(UnitFixtures.CABLE_A, 0f);
        FakeConsumer consumer = new FakeConsumer(UnitFixtures.CONSUMER, 220f, 10f);

        space.addAgent(UnitFixtures.CABLE_A, cable);
        space.addNode(UnitFixtures.CONSUMER, consumer);
        space.connectAgent2Node(UnitFixtures.CABLE_A, UnitFixtures.CONSUMER, ConnectDirection.NORTH);

        space.removeNode(UnitFixtures.CONSUMER);

        assertFalse(cable.nodes().contains(UnitFixtures.CONSUMER),
                "после отключения кабель не должен видеть узел");
    }

    @Test
    @DisplayName("U-C03: связь кабель-кабель симметрична, направления инвертированы")
    void uC03_cableToCable_isSymmetricAndInverted() {
        ElectricalNetSpace space = UnitFixtures.newSpace();
        FakeCableAgent cableA = new FakeCableAgent(UnitFixtures.CABLE_A, 0f);
        FakeCableAgent cableB = new FakeCableAgent(UnitFixtures.CABLE_B, 0f);

        space.addAgent(UnitFixtures.CABLE_A, cableA);
        space.addAgent(UnitFixtures.CABLE_B, cableB);

        space.connectAgent2Agent(UnitFixtures.CABLE_A, UnitFixtures.CABLE_B, ConnectDirection.NORTH);

        assertTrue(cableA.links().contains(UnitFixtures.CABLE_B), "A должен видеть B");
        assertTrue(cableB.links().contains(UnitFixtures.CABLE_A), "B должен видеть A");
        assertEquals(ConnectDirection.NORTH, cableA.getDir(UnitFixtures.CABLE_B),
                "направление со стороны A");
        assertEquals(ConnectDirection.SOUTH, cableB.getDir(UnitFixtures.CABLE_A),
                "встречное направление инвертировано");
    }

    @Test
    @DisplayName("U-C09: пустая сеть не бросает исключений")
    void uC09_emptyNetwork_doesNotThrow() {
        ElectricalNetSpace space = UnitFixtures.newSpace();

        assertDoesNotThrow(() -> {
            space.removeAgent(UnitFixtures.UNKNOWN_AGENT);
            space.removeNode(UnitFixtures.UNKNOWN_NODE);
            space.connectAgent2Agent(UnitFixtures.UNKNOWN_AGENT, UnitFixtures.UNKNOWN_NODE,
                    ConnectDirection.NORTH);
            space.connectAgent2Node(UnitFixtures.UNKNOWN_AGENT, UnitFixtures.UNKNOWN_NODE,
                    ConnectDirection.NORTH);
        }, "операции над пустой сетью должны быть безопасны");
    }

    @Test
    @DisplayName("U-C10: повторное подключение не меняет число связей")
    void uC10_connectTwice_doesNotChangeLinkCount() {
        ElectricalNetSpace space = UnitFixtures.newSpace();
        FakeCableAgent cableA = new FakeCableAgent(UnitFixtures.CABLE_A, 0f);
        FakeCableAgent cableB = new FakeCableAgent(UnitFixtures.CABLE_B, 0f);

        space.addAgent(UnitFixtures.CABLE_A, cableA);
        space.addAgent(UnitFixtures.CABLE_B, cableB);

        space.connectAgent2Agent(UnitFixtures.CABLE_A, UnitFixtures.CABLE_B, ConnectDirection.NORTH);
        space.connectAgent2Agent(UnitFixtures.CABLE_A, UnitFixtures.CABLE_B, ConnectDirection.NORTH);

        assertEquals(1, cableA.links().size(), "у A должна быть одна связь");
        assertEquals(1, cableB.links().size(), "у B должна быть одна связь");
        assertEquals(1L, cableA.links().stream().filter(UnitFixtures.CABLE_B::equals).count(),
                "ID B не должен дублироваться");
    }

    @Test
    @DisplayName("U-C11: повторное удаление не бросает исключений")
    void uC11_removeTwice_doesNotThrow() {
        ElectricalNetSpace space = UnitFixtures.newSpace();
        FakeCableAgent cableA = new FakeCableAgent(UnitFixtures.CABLE_A, 0f);
        FakeCableAgent cableB = new FakeCableAgent(UnitFixtures.CABLE_B, 0f);

        space.addAgent(UnitFixtures.CABLE_A, cableA);
        space.addAgent(UnitFixtures.CABLE_B, cableB);
        space.addNode(UnitFixtures.CONSUMER, new FakeConsumer(UnitFixtures.CONSUMER, 220f, 1f));
        space.connectAgent2Agent(UnitFixtures.CABLE_A, UnitFixtures.CABLE_B, ConnectDirection.NORTH);
        space.connectAgent2Node(UnitFixtures.CABLE_B, UnitFixtures.CONSUMER, ConnectDirection.SOUTH);

        space.removeAgent(UnitFixtures.CABLE_B);
        space.removeNode(UnitFixtures.CONSUMER);

        assertDoesNotThrow(() -> {
            space.removeAgent(UnitFixtures.CABLE_B);
            space.removeNode(UnitFixtures.CONSUMER);
        }, "повторное удаление должно быть безопасным");
    }
}

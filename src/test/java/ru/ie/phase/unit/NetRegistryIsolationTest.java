package ru.ie.phase.unit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.ie.phase.foundation.net.ConnectDirection;
import ru.ie.phase.foundation.net.NetRegistry;
import ru.ie.phase.foundation.net.electrical.ElectricalNetSpace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L1.5: один порт живёт в одном {@link ElectricalNetSpace}.
 *
 * <p>Проверяет контракт {@code C-16} на {@link NetRegistry} и фейках:
 * два измерения дают два независимых пространства, а одинаковые UUID
 * в них не конфликтуют. Minecraft не нужен.
 */
class NetRegistryIsolationTest {

    private static final float EPS = 1e-4f;
    private static final String ELECTRICAL = "electrical";
    private static final String OVERWORLD = "minecraft:overworld";
    private static final String NETHER = "minecraft:the_nether";

    @Test
    @DisplayName("K-C16: два порта — каждый в своём NetSpace")
    void kC16_twoPortsEachInOwnNetSpace() {
        NetRegistry registry = new NetRegistry();

        ElectricalNetSpace overworld = registry.getOrCreate(
                OVERWORLD, ELECTRICAL, ElectricalNetSpace::new);
        ElectricalNetSpace nether = registry.getOrCreate(
                NETHER, ELECTRICAL, ElectricalNetSpace::new);

        // Ключ (измерение, тип сети) даёт ровно одно пространство.
        assertNotSame(overworld, nether, "разные измерения — разные пространства");
        assertSame(overworld, registry.getOrCreate(OVERWORLD, ELECTRICAL, ElectricalNetSpace::new),
                "повторный запрос того же ключа возвращает то же пространство");
        assertSame(nether, registry.get(NETHER, ELECTRICAL), "nether доступен по своему ключу");
        assertNull(registry.get("minecraft:the_end", ELECTRICAL),
                "незапрошенное измерение не должно появляться само");

        // Одинаковые ID узлов в двух пространствах — это разные элементы.
        FakeGenerator owGenerator = new FakeGenerator(UnitFixtures.GENERATOR_A, 220f, 10f);
        FakeConsumer owConsumer = new FakeConsumer(UnitFixtures.CONSUMER, 220f, 5f);
        FakeCableAgent owCable = new FakeCableAgent(UnitFixtures.CABLE_A, 10f);

        FakeGenerator netherGenerator = new FakeGenerator(UnitFixtures.GENERATOR_A, 220f, 10f);
        FakeConsumer netherConsumer = new FakeConsumer(UnitFixtures.CONSUMER, 220f, 5f);
        FakeCableAgent netherCable = new FakeCableAgent(UnitFixtures.CABLE_B, 50f);

        overworld.addNode(UnitFixtures.GENERATOR_A, owGenerator);
        overworld.addNode(UnitFixtures.CONSUMER, owConsumer);
        overworld.addAgent(UnitFixtures.CABLE_A, owCable);
        owGenerator.attach(overworld);
        overworld.connectAgent2Node(UnitFixtures.CABLE_A, UnitFixtures.GENERATOR_A,
                ConnectDirection.NORTH);
        overworld.connectAgent2Node(UnitFixtures.CABLE_A, UnitFixtures.CONSUMER,
                ConnectDirection.SOUTH);

        nether.addNode(UnitFixtures.GENERATOR_A, netherGenerator);
        nether.addNode(UnitFixtures.CONSUMER, netherConsumer);
        nether.addAgent(UnitFixtures.CABLE_B, netherCable);
        netherGenerator.attach(nether);
        nether.connectAgent2Node(UnitFixtures.CABLE_B, UnitFixtures.GENERATOR_A,
                ConnectDirection.NORTH);
        nether.connectAgent2Node(UnitFixtures.CABLE_B, UnitFixtures.CONSUMER,
                ConnectDirection.SOUTH);

        // nodeJoints изолированы: один и тот же узел соединён с разными
        // кабелями в разных пространствах. При общем joint второй connect
        // был бы проигнорирован (D4), и потребитель остался бы без связи.
        assertTrue(owCable.nodes().contains(UnitFixtures.CONSUMER),
                "кабель overworld видит свой узел");
        assertTrue(netherCable.nodes().contains(UnitFixtures.CONSUMER),
                "кабель nether видит свой узел, joint не конфликтует");

        overworld.updatePowerStatement(UnitFixtures.CONSUMER);
        nether.updatePowerStatement(UnitFixtures.CONSUMER);

        // Одинаковые UUID и параметры, но потери разные: состояние не общее.
        assertEquals(10f, owCable.lossmap().get(UnitFixtures.GENERATOR_A), EPS,
                "lossmap overworld считает свою потерю");
        assertEquals(50f, netherCable.lossmap().get(UnitFixtures.GENERATOR_A), EPS,
                "lossmap nether считает свою потерю");
        assertEquals(210f, owConsumer.realVoltage(), EPS,
                "overworld: 220 В минус потеря 10 В");
        assertEquals(170f, netherConsumer.realVoltage(), EPS,
                "nether: 220 В минус потеря 50 В");

        // Агенты одного пространства не видны в другом.
        nether.connectAgent2Agent(UnitFixtures.CABLE_B, UnitFixtures.CABLE_A,
                ConnectDirection.EAST);
        overworld.connectAgent2Agent(UnitFixtures.CABLE_A, UnitFixtures.CABLE_B,
                ConnectDirection.EAST);
        assertTrue(owCable.links().isEmpty(),
                "nether-кабель не должен появляться в связях overworld");
        assertTrue(netherCable.links().isEmpty(),
                "overworld-кабель не должен появляться в связях nether");

        // Удаление узла в одном пространстве не трогает другое.
        nether.removeNode(UnitFixtures.CONSUMER);
        assertFalse(netherCable.nodes().contains(UnitFixtures.CONSUMER),
                "узел удалён только в nether");
        assertTrue(owCable.nodes().contains(UnitFixtures.CONSUMER),
                "удаление в nether не отключает overworld");
        assertEquals(210f, owConsumer.realVoltage(), EPS,
                "сеть overworld остаётся рабочей после удаления в nether");
    }
}

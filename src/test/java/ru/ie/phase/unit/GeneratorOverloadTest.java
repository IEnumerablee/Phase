package ru.ie.phase.unit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.ie.phase.foundation.net.ConnectDirection;
import ru.ie.phase.foundation.net.electrical.ElectricalNetSpace;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L1.5: перегрузка генератора на фейках.
 */
class GeneratorOverloadTest {

    @Test
    @DisplayName("K-C07: перегрузка даёт drop > 0 и реальное напряжение ниже номинала")
    void kC07_overload_dropsVoltage() {
        float nominalVoltage = 220f;
        float generatorAmperage = 10f;          // 2200 Вт
        float consumerAmperage = 15f;           // 3300 Вт: перегрузка

        FakeGenerator generator = new FakeGenerator(UnitFixtures.GENERATOR_A,
                nominalVoltage, generatorAmperage);
        FakeConsumer consumer = new FakeConsumer(UnitFixtures.CONSUMER,
                nominalVoltage, consumerAmperage);
        FakeCableAgent cable = new FakeCableAgent(UnitFixtures.CABLE_A, 0f);

        ElectricalNetSpace space = UnitFixtures.newSpace();
        space.addNode(UnitFixtures.GENERATOR_A, generator);
        space.addNode(UnitFixtures.CONSUMER, consumer);
        space.addAgent(UnitFixtures.CABLE_A, cable);
        generator.attach(space);

        space.connectAgent2Node(UnitFixtures.CABLE_A, UnitFixtures.GENERATOR_A, ConnectDirection.NORTH);
        space.connectAgent2Node(UnitFixtures.CABLE_A, UnitFixtures.CONSUMER, ConnectDirection.SOUTH);

        space.updatePowerStatement(UnitFixtures.CONSUMER);

        assertFalse(Float.isNaN(generator.drop()), "drop не должен быть NaN");
        assertTrue(generator.drop() > 0f, "перегрузка должна давать drop > 0: " + generator.drop());

        assertFalse(Float.isNaN(generator.getVoltage()), "напряжение не должно быть NaN");
        assertTrue(generator.getVoltage() < generator.getNominalVoltage(),
                "фактическое напряжение должно быть ниже номинала: " + generator.getVoltage());

        assertFalse(Float.isNaN(consumer.realVoltage()), "напряжение потребителя не должно быть NaN");
        assertTrue(consumer.realVoltage() < nominalVoltage,
                "потребитель должен получить напряжение ниже номинала: " + consumer.realVoltage());
    }
}

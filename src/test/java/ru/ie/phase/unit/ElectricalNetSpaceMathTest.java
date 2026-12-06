package ru.ie.phase.unit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.ie.phase.foundation.net.ConnectDirection;
import ru.ie.phase.foundation.net.electrical.ElectricalNetSpace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L1: потери, напряжение, баланс мощности и уборка мусора.
 */
class ElectricalNetSpaceMathTest {

    private static final float EPS = 1e-4f;

    private static ElectricalNetSpace spaceWith(
            FakeGenerator generator,
            FakeConsumer consumer,
            FakeCableAgent... cables) {
        ElectricalNetSpace space = UnitFixtures.newSpace();
        space.addNode(generator.getId(), generator);
        space.addNode(consumer.getId(), consumer);
        for (FakeCableAgent cable : cables) {
            space.addAgent(cable.getId(), cable);
        }
        generator.attach(space);
        return space;
    }

    @Test
    @DisplayName("U-C04: lossmap хранит минимальную потерю (граф 1/2/10)")
    void uC04_lossmapKeepsMinimalLoss() {
        FakeGenerator generator = new FakeGenerator(UnitFixtures.GENERATOR_A, 220f, 10f);
        FakeConsumer consumer = new FakeConsumer(UnitFixtures.CONSUMER, 220f, 1f);

        FakeCableAgent a = new FakeCableAgent(UnitFixtures.CABLE_A, 1f);
        FakeCableAgent b = new FakeCableAgent(UnitFixtures.CABLE_B, 2f);
        FakeCableAgent c = new FakeCableAgent(UnitFixtures.CABLE_C, 10f);
        FakeCableAgent d = new FakeCableAgent(UnitFixtures.CABLE_D, 5f);

        ElectricalNetSpace space = spaceWith(generator, consumer, a, b, c, d);

        // G - A(1) - B(2) - C(10)
        //            \ D(5)  - C
        space.connectAgent2Node(UnitFixtures.CABLE_A, UnitFixtures.GENERATOR_A, ConnectDirection.NORTH);
        space.connectAgent2Agent(UnitFixtures.CABLE_A, UnitFixtures.CABLE_B, ConnectDirection.NORTH);
        space.connectAgent2Agent(UnitFixtures.CABLE_A, UnitFixtures.CABLE_D, ConnectDirection.WEST);
        space.connectAgent2Agent(UnitFixtures.CABLE_B, UnitFixtures.CABLE_C, ConnectDirection.NORTH);
        space.connectAgent2Agent(UnitFixtures.CABLE_D, UnitFixtures.CABLE_C, ConnectDirection.SOUTH);

        float lossAtA = a.lossmap().get(UnitFixtures.GENERATOR_A);
        float lossAtB = b.lossmap().get(UnitFixtures.GENERATOR_A);
        float lossAtC = c.lossmap().get(UnitFixtures.GENERATOR_A);
        float lossAtD = d.lossmap().get(UnitFixtures.GENERATOR_A);

        // Q-14: loss(B) = loss(A) + loss(B).
        assertEquals(1f, lossAtA, EPS, "потеря первого кабеля");
        assertEquals(lossAtA + b.loss(), lossAtB, EPS, "потеря B = потеря A + потеря кабеля B");
        assertEquals(lossAtB + c.loss(), lossAtC, EPS,
                "потеря C = потеря B + потеря кабеля C");
        assertEquals(3f, lossAtB, EPS, "цепочка 1 + 2 даёт 3");
        assertEquals(13f, lossAtC, EPS, "цепочка 1 + 2 + 10 даёт 13");
        assertTrue(lossAtC < lossAtD + c.loss(),
                "путь A-B-C (13) дешевле пути A-D-C (16)");
    }

    @Test
    @DisplayName("U-C05: напряжение не ниже нуля при отрицательной потере")
    void uC05_negativeLoss_doesNotProduceNegativeVoltage() {
        FakeGenerator generator = new FakeGenerator(UnitFixtures.GENERATOR_A, 220f, 10f);
        FakeConsumer consumer = new FakeConsumer(UnitFixtures.CONSUMER, 220f, 1f);
        FakeCableAgent cable = new FakeCableAgent(UnitFixtures.CABLE_A, -50f);

        ElectricalNetSpace space = spaceWith(generator, consumer, cable);
        space.connectAgent2Node(UnitFixtures.CABLE_A, UnitFixtures.GENERATOR_A, ConnectDirection.NORTH);
        space.connectAgent2Node(UnitFixtures.CABLE_A, UnitFixtures.CONSUMER, ConnectDirection.SOUTH);

        float voltage = space.getCableVoltage(UnitFixtures.CABLE_A);

        assertFalse(Float.isNaN(voltage), "напряжение не должно быть NaN");
        assertTrue(voltage > 0f, "напряжение должно быть реальным, а не заглушкой 0f: " + voltage);
        assertTrue(voltage >= 0f, "напряжение не должно быть ниже нуля: " + voltage);
    }

    @Test
    @DisplayName("U-C06: два генератора делят запрос без остатка")
    void uC06_twoGenerators_sumOfSharesEqualsRequest() {
        FakeGenerator generatorA = new FakeGenerator(UnitFixtures.GENERATOR_A, 220f, 10f);
        FakeGenerator generatorB = new FakeGenerator(UnitFixtures.GENERATOR_B, 220f, 10f);
        FakeConsumer consumer = new FakeConsumer(UnitFixtures.CONSUMER, 220f, 10f);

        FakeCableAgent cableA = new FakeCableAgent(UnitFixtures.CABLE_A, 0f);
        FakeCableAgent cableB = new FakeCableAgent(UnitFixtures.CABLE_B, 0f);

        ElectricalNetSpace space = UnitFixtures.newSpace();
        space.addNode(UnitFixtures.GENERATOR_A, generatorA);
        space.addNode(UnitFixtures.GENERATOR_B, generatorB);
        space.addNode(UnitFixtures.CONSUMER, consumer);
        space.addAgent(UnitFixtures.CABLE_A, cableA);
        space.addAgent(UnitFixtures.CABLE_B, cableB);
        generatorA.attach(space);
        generatorB.attach(space);

        space.connectAgent2Node(UnitFixtures.CABLE_A, UnitFixtures.GENERATOR_A, ConnectDirection.NORTH);
        space.connectAgent2Node(UnitFixtures.CABLE_B, UnitFixtures.GENERATOR_B, ConnectDirection.NORTH);
        space.connectAgent2Agent(UnitFixtures.CABLE_A, UnitFixtures.CABLE_B, ConnectDirection.EAST);
        space.connectAgent2Node(UnitFixtures.CABLE_A, UnitFixtures.CONSUMER, ConnectDirection.SOUTH);

        space.updatePowerStatement(UnitFixtures.CONSUMER);

        float shareA = generatorA.statements().getOrDefault(UnitFixtures.CONSUMER, 0f);
        float shareB = generatorB.statements().getOrDefault(UnitFixtures.CONSUMER, 0f);
        float request = consumer.getAmperage() * consumer.getVoltage();

        assertTrue(shareA > 0f, "генератор A должен получить долю: " + shareA);
        assertTrue(shareB > 0f, "генератор B должен получить долю: " + shareB);
        assertEquals(request, shareA + shareB, 1f,
                "сумма долей должна равняться запросу " + request);
    }

    @Test
    @DisplayName("U-C08: удаление кабеля не оставляет связей, joint и заявок")
    void uC08_removeCable_leavesNoDanglingState() {
        FakeGenerator generator = new FakeGenerator(UnitFixtures.GENERATOR_A, 220f, 10f);
        FakeConsumer consumer = new FakeConsumer(UnitFixtures.CONSUMER, 220f, 5f);

        FakeCableAgent cableA = new FakeCableAgent(UnitFixtures.CABLE_A, 0f);
        FakeCableAgent cableB = new FakeCableAgent(UnitFixtures.CABLE_B, 0f);
        FakeCableAgent replacement = new FakeCableAgent(UnitFixtures.CABLE_E, 0f);

        ElectricalNetSpace space = spaceWith(generator, consumer, cableA, cableB);
        space.addAgent(UnitFixtures.CABLE_E, replacement);

        space.connectAgent2Node(UnitFixtures.CABLE_A, UnitFixtures.GENERATOR_A, ConnectDirection.NORTH);
        space.connectAgent2Agent(UnitFixtures.CABLE_A, UnitFixtures.CABLE_B, ConnectDirection.EAST);
        space.connectAgent2Node(UnitFixtures.CABLE_B, UnitFixtures.CONSUMER, ConnectDirection.SOUTH);

        assertTrue(generator.statements().containsKey(UnitFixtures.CONSUMER),
                "предусловие: потребитель зарегистрирован у генератора");

        space.removeAgent(UnitFixtures.CABLE_B);

        assertFalse(cableA.links().contains(UnitFixtures.CABLE_B),
                "у оставшегося кабеля не должно быть связи с удалённым");
        assertFalse(generator.statements().containsKey(UnitFixtures.CONSUMER),
                "заявка удалённого потребителя должна быть убрана");

        space.connectAgent2Node(UnitFixtures.CABLE_E, UnitFixtures.CONSUMER, ConnectDirection.NORTH);

        assertTrue(replacement.nodes().contains(UnitFixtures.CONSUMER),
                "joint удалённого кабеля не должен блокировать новый кабель");
    }

    @Test
    @DisplayName("U-C14: крайние значения не дают NaN, бесконечности и минуса")
    void uC14_extremeValues_staySafe() {
        // Нулевая мощность генератора: делить на ноль нельзя.
        FakeGenerator generator = new FakeGenerator(UnitFixtures.GENERATOR_A, 220f, 0f);
        FakeConsumer consumer = new FakeConsumer(UnitFixtures.CONSUMER, 220f, 10f);
        FakeCableAgent cable = new FakeCableAgent(UnitFixtures.CABLE_A, 0f);

        ElectricalNetSpace space = spaceWith(generator, consumer, cable);
        space.connectAgent2Node(UnitFixtures.CABLE_A, UnitFixtures.GENERATOR_A, ConnectDirection.NORTH);
        space.connectAgent2Node(UnitFixtures.CABLE_A, UnitFixtures.CONSUMER, ConnectDirection.SOUTH);

        space.updatePowerStatement(UnitFixtures.CONSUMER);

        float voltage = space.getCableVoltage(UnitFixtures.CABLE_A);
        assertFalse(Float.isNaN(voltage), "напряжение не должно быть NaN");
        assertFalse(Float.isInfinite(voltage), "напряжение не должно быть бесконечным");
        assertTrue(voltage > 0f, "напряжение должно быть реальным, а не заглушкой 0f: " + voltage);
        assertTrue(voltage >= 0f, "напряжение не должно быть отрицательным: " + voltage);

        for (var entry : generator.statements().entrySet()) {
            float power = entry.getValue();
            assertFalse(Float.isNaN(power),
                    "мощность для " + entry.getKey() + " не должна быть NaN");
            assertFalse(Float.isInfinite(power),
                    "мощность для " + entry.getKey() + " не должна быть бесконечной");
            assertTrue(power >= 0f,
                    "мощность для " + entry.getKey() + " не должна быть отрицательной: " + power);
        }
    }
}

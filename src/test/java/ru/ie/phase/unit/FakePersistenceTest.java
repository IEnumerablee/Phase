package ru.ie.phase.unit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.ie.phase.foundation.net.ConnectDirection;
import ru.ie.phase.foundation.net.LinkType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L1.5: фейковое сохранение электрического элемента.
 *
 * <p>Это component-проверка контракта {@code C-12} на фейках:
 * сохранённые ID и параметры должны пережить «reload».
 * Реальный NBT, ключи и миграцию проверяет {@code S-C12} (L3);
 * этот тест его не заменяет и не тянет Minecraft в L1.5.
 */
class FakePersistenceTest {

    private static final float EPS = 1e-4f;

    @Test
    @DisplayName("K-C12: фейковое сохранение — ID и параметры равны")
    void kC12_saveRestore_keepsIdAndParameters() {
        FakeCableAgent cable = new FakeCableAgent(UnitFixtures.CABLE_A, 2.5f);
        FakeConsumer consumer = new FakeConsumer(UnitFixtures.CONSUMER, 220f, 7f);

        // Наполняем состояние, которое не должно попасть в снимок:
        // lossmap и связи пересчитываются заново, напряжение — параметр блока.
        cable.lossmap().put(UnitFixtures.GENERATOR_A, 2.5f);
        cable.createLink(UnitFixtures.CONSUMER, ConnectDirection.NORTH, LinkType.NODE);
        consumer.updateVoltage(210f);

        FakePersistence persistence = new FakePersistence();
        PersistedSnapshot snapshot = persistence.save(cable, consumer);

        // Снимок хранит именно ID и сохраняемые параметры, без ссылок на граф.
        assertEquals(cable.getId(), snapshot.cable().id(), "ID кабеля в снимке");
        assertEquals(cable.loss(), snapshot.cable().loss(), EPS, "loss кабеля в снимке");
        assertEquals(consumer.getId(), snapshot.consumer().id(), "ID потребителя в снимке");
        assertEquals(consumer.getAmperage(), snapshot.consumer().amperage(), EPS,
                "amperage потребителя в снимке");

        FakePersistence.Restored restored = persistence.restore(snapshot, 220f);

        // После «reload» ID и параметры равны исходным.
        assertEquals(cable.getId(), restored.cable().getId(), "ID кабеля после reload");
        assertEquals(cable.loss(), restored.cable().loss(), EPS, "loss кабеля после reload");
        assertEquals(consumer.getId(), restored.consumer().getId(), "ID потребителя после reload");
        assertEquals(consumer.getAmperage(), restored.consumer().getAmperage(), EPS,
                "amperage потребителя после reload");

        // Восстановимое состояние не сохраняется: граф и lossmap пересоберутся.
        assertTrue(restored.cable().lossmap().isEmpty(),
                "lossmap не сохраняется — он пересчитывается (S-C13)");
        assertTrue(restored.cable().nodes().isEmpty(),
                "связи с узлами не сохраняются — граф пересобирается");
        assertTrue(restored.cable().links().isEmpty(),
                "связи с кабелями не сохраняются — граф пересобирается");

        // voltage приходит из параметра блока (D-025), фактическое — из сети.
        assertEquals(220f, restored.consumer().getVoltage(), EPS,
                "voltage восстанавливается из параметра блока");
        assertEquals(0f, restored.consumer().realVoltage(), EPS,
                "фактическое напряжение не сохраняется и ждёт пересчёта");

        // Снимок не мутирует исходные элементы и наоборот.
        assertFalse(cable.lossmap().isEmpty(), "исходный кабель не должен очищаться");
        assertTrue(cable.nodes().contains(UnitFixtures.CONSUMER),
                "исходные связи не должны теряться при сохранении");
    }
}

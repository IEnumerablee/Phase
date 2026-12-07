package ru.ie.phase.unit;

import java.util.Objects;

/**
 * L1.5: фейковое сохранение и восстановление без Minecraft.
 *
 * <p>Сохраняет только минимальный набор {@link PersistedSnapshot}:
 * ID, {@code loss} кабеля и {@code amperage} потребителя.
 * Это проверка контракта {@code K-C12}, а не NBT.
 * Реальный NBT/reload проверяет {@code S-C12} (L3), поэтому здесь
 * намеренно нет ни одного импорта Minecraft.
 */
public final class FakePersistence {

    /**
     * Снимает минимальный снимок с пары «кабель + потребитель».
     * Связи и {@code lossmap} в снимок не попадают.
     */
    public PersistedSnapshot save(FakeCableAgent cable, FakeConsumer consumer) {
        Objects.requireNonNull(cable, "cable");
        Objects.requireNonNull(consumer, "consumer");

        return new PersistedSnapshot(
                new PersistedSnapshot.Cable(cable.getId(), cable.loss()),
                new PersistedSnapshot.Consumer(consumer.getId(), consumer.getAmperage()));
    }

    /**
     * Восстанавливает элементы из снимка.
     *
     * <p>{@code nominalVoltage} не сохраняется: по {@code PERSISTENCE.md}
     * это параметр блока, а не состояние сети. Поэтому он передаётся
     * снаружи, как это сделал бы {@code onLoad}.
     */
    public Restored restore(PersistedSnapshot snapshot, float nominalVoltage) {
        Objects.requireNonNull(snapshot, "snapshot");

        FakeCableAgent cable = new FakeCableAgent(
                snapshot.cable().id(), snapshot.cable().loss());
        FakeConsumer consumer = new FakeConsumer(
                snapshot.consumer().id(), nominalVoltage, snapshot.consumer().amperage());

        return new Restored(cable, consumer);
    }

    /** Результат восстановления: свежие элементы с сохранёнными ID и параметрами. */
    public record Restored(FakeCableAgent cable, FakeConsumer consumer) {
    }
}

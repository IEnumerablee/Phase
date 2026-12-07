package ru.ie.phase.unit;

import java.util.UUID;

/**
 * L1.5: минимальный снимок сохранения электрического элемента.
 *
 * <p>Это <b>фейковое</b> сохранение для unit-теста {@code K-C12}.
 * Оно не пишет NBT и не знает Minecraft. Реальную сериализацию
 * (ключи, типы, миграцию, повреждённые данные) проверяет {@code S-C12}.
 *
 * <p>Поля повторяют минимальный набор из {@code PERSISTENCE.md}:
 * {@code netid} и {@code loss} у кабеля, {@code netid} и {@code amperage}
 * у потребителя. Связи, {@code lossmap}, фактическое напряжение и заявки
 * не сохраняются: они восстанавливаются из мира.
 */
public record PersistedSnapshot(Cable cable, Consumer consumer) {

    /** Сохраняемая часть кабеля: ID и потеря. */
    public record Cable(UUID id, float loss) {
    }

    /** Сохраняемая часть потребителя: ID и ток. */
    public record Consumer(UUID id, float amperage) {
    }
}

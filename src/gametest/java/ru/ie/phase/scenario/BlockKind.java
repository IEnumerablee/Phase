package ru.ie.phase.scenario;

/**
 * Логический вид блока сценария.
 * Адаптер переводит его в конкретный блок Minecraft.
 */
public enum BlockKind {
    GENERATOR,
    CONSUMER,
    COPPER_CABLE,
    IRON_CABLE,
    GOLD_CABLE;

    public boolean isCable() {
        return this == COPPER_CABLE || this == IRON_CABLE || this == GOLD_CABLE;
    }
}

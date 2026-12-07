package ru.ie.phase.scenario;

/**
 * Позиция внутри тестовой структуры.
 * Координаты относительны: (0,0,0) — угол структуры.
 * Не зависит от Minecraft.
 */
public record ScenarioPos(int x, int y, int z) {

    public static ScenarioPos pos(int x, int y, int z) {
        return new ScenarioPos(x, y, z);
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ", " + z + ")";
    }
}

package ru.ie.phase.scenario;

import java.util.Optional;

/**
 * Мир, в котором исполняется сценарий.
 * Единственная точка, через которую DSL общается с платформой.
 */
public interface TestWorld {

    void place(ScenarioPos pos, BlockKind kind);

    void remove(ScenarioPos pos);

    boolean hasBlock(ScenarioPos pos, BlockKind kind);

    /**
     * Идентификатор сетевого элемента в позиции, если он есть.
     */
    Optional<String> networkId(ScenarioPos pos);

    /**
     * Снимок кабеля и его сети. Позиция должна содержать кабель.
     */
    NetworkSnapshot network(ScenarioPos pos);

    /**
     * Напряжение в позиции: фактическое для генератора и кабеля,
     * номинальное для потребителя.
     */
    Optional<Float> voltage(ScenarioPos pos);

    /**
     * Отложить продолжение сценария на заданное число тиков.
     */
    void afterTicks(int ticks, Runnable continuation);

    void succeed();

    void fail(String message);

    /**
     * Текстовое описание мира для артефактов.
     */
    String describe();
}

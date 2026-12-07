package ru.ie.phase.scenario;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Мир, в котором исполняется сценарий.
 * Единственная точка, через которую DSL общается с платформой.
 *
 * <p>Кроме обычных шагов здесь есть операции внедрения неисправностей:
 * они нужны adversarial-сценариям, которые физически нельзя собрать
 * из блоков (кабель к самому себе, цикл из трёх кабелей, NaN-нагрузка).</p>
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
     * Фактическое напряжение потребителя (не номинальное).
     */
    Optional<Float> actualVoltage(ScenarioPos pos);

    Optional<Float> amperage(ScenarioPos pos);

    Optional<Float> nominalVoltage(ScenarioPos pos);

    Optional<Float> cableLoss(ScenarioPos pos);

    /**
     * Сырые связи кабеля-агента. Дубликаты сохраняются.
     */
    List<String> agentLinks(ScenarioPos pos);

    /**
     * Сырые связи кабеля с узлами. Дубликаты сохраняются.
     */
    List<String> nodeLinks(ScenarioPos pos);

    boolean hasSelfLink(ScenarioPos pos);

    boolean hasDuplicateLinks(ScenarioPos pos);

    /**
     * Заявка потребителя, сохранённая генератором.
     */
    Optional<Float> storedPower(ScenarioPos generator, ScenarioPos consumer);

    int pendingConsumerCount(ScenarioPos generator);

    /**
     * Потеря кабеля до генератора с указанным id.
     */
    Optional<Float> loss(ScenarioPos cable, String generatorId);

    /**
     * Все числовые значения состояния элемента с именами.
     * Нужно для проверки «нет NaN/бесконечности».
     */
    Map<String, Float> finiteValues(ScenarioPos pos);

    /**
     * Есть ли id в пространстве сети.
     */
    boolean spaceContains(String id);

    /**
     * Соединить два реальных порта через адаптер мира.
     */
    void connect(ScenarioPos from, ScenarioPos to);

    /**
     * Попытка соединить кабель с самим собой через адаптер мира.
     */
    void connectSelf(ScenarioPos cable);

    /**
     * Записать ампераж в сущность (внедрение неисправности).
     */
    void injectAmperage(ScenarioPos pos, float value);

    /**
     * Принудительно записать заявку потребителя в генератор.
     */
    void forceConsumerPower(ScenarioPos generator, ScenarioPos consumer, float power);

    /**
     * Пересчитать заявку и напряжение потребителя.
     */
    void recalculate(ScenarioPos consumer);

    /**
     * Симулировать перезагрузку: save/load каждой сущности,
     * очистка реестра пространств и повторный onLoad.
     *
     * @param positions позиции в порядке размещения
     * @param reverse   обратный порядок onLoad (порядок загрузки чанков
     *                  не гарантирован)
     */
    void reload(List<ScenarioPos> positions, boolean reverse);

    /**
     * Симулировать выгрузку чанков: onChunkUnloaded + setRemoved.
     */
    void unloadChunks(List<ScenarioPos> positions);

    /**
     * Повторно вызвать onLoad у сущности (проверка идемпотентности).
     */
    void repeatOnLoad(ScenarioPos pos);

    /**
     * WARN/ERROR, перехваченные во время последних операций с NBT.
     */
    List<String> warnings();

    /**
     * Сохранить NBT, испортить поля в памяти и загрузить обратно.
     */
    void roundTripNbt(ScenarioPos pos);

    /**
     * Загрузить сущность из повреждённого NBT.
     */
    void corruptNbt(ScenarioPos pos);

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

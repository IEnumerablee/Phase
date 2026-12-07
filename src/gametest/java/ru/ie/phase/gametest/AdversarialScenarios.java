package ru.ie.phase.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import ru.ie.phase.Phase;
import ru.ie.phase.scenario.BlockKind;
import ru.ie.phase.scenario.Scenario;
import ru.ie.phase.scenario.ScenarioBuilder;
import ru.ie.phase.scenario.ScenarioPos;
import ru.ie.phase.scenario.ScenarioRunner;

import java.util.ArrayList;
import java.util.List;

/**
 * L3 adversarial-сценарии {@code S-01..S-13}, {@code S-C12}, {@code S-C13}.
 *
 * <p>Каждый сценарий проверяет конкретное безопасное состояние после
 * поломки, а не только «не упало». Сценарии, которые физически нельзя
 * собрать из блоков (кабель к самому себе, цикл из трёх кабелей,
 * NaN-нагрузка), получают команду через адаптер мира — тот же путь,
 * которым ходят соседние блоки.</p>
 */
@GameTestHolder(Phase.MODID)
@PrefixGameTestTemplate(false)
public final class AdversarialScenarios {

    private static final int TIMEOUT = 600;

    private AdversarialScenarios() {
    }

    // ---------------------------------------------------------------- S-01

    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void s01CableToItself(GameTestHelper helper) {
        Scenario scenario = Scenario.named("S-01_cable_to_itself")
                .tag("adversarial")
                .tag("electrical")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cable", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(2, 0, 0))
                .settle(2)
                .connectSelf("cable")
                .settle(1)
                .expectNoSelfLink("cable")
                .expectAgentLinkCount("cable", 0)
                .expectNodeLinkCount("cable", 2)
                .expectNoDanglingLinks()
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    // ---------------------------------------------------------------- S-02

    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void s02DoubleConnect(GameTestHelper helper) {
        Scenario scenario = Scenario.named("S-02_double_connect")
                .tag("adversarial")
                .tag("electrical")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cableA", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("cableB", BlockKind.COPPER_CABLE, ScenarioPos.pos(2, 0, 0))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(3, 0, 0))
                .settle(2)
                .connect("cableA", "generator")
                .connect("cableA", "generator")
                .connect("cableA", "cableB")
                .connect("cableA", "cableB")
                .settle(1)
                .expectAgentLinkCount("cableA", 1)
                .expectAgentLinkCount("cableB", 1)
                .expectNodeLinkCount("cableA", 1)
                .expectNodeLinkCount("cableB", 1)
                .expectNoDuplicateLinks("cableA")
                .expectNoDuplicateLinks("cableB")
                .expectNoDanglingLinks()
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    // ---------------------------------------------------------------- S-03

    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void s03ThreeCableCycle(GameTestHelper helper) {
        Scenario scenario = Scenario.named("S-03_three_cable_cycle")
                .tag("adversarial")
                .tag("electrical")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cable1", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("cable2", BlockKind.COPPER_CABLE, ScenarioPos.pos(2, 0, 0))
                .place("cable3", BlockKind.COPPER_CABLE, ScenarioPos.pos(3, 0, 0))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(4, 0, 0))
                .settle(2)
                .connect("cable1", "cable3")
                .settle(2)
                .expectAgentLinkCount("cable1", 2)
                .expectAgentLinkCount("cable2", 2)
                .expectAgentLinkCount("cable3", 2)
                .expectNoDuplicateLinks("cable1")
                .expectNoDuplicateLinks("cable2")
                .expectNoDuplicateLinks("cable3")
                .expectNodeLinkCount("cable1", 1)
                .expectNodeLinkCount("cable3", 1)
                // Кратчайший путь через цикл, а не бесконечный обход.
                .expectLossEquals("cable2", "generator", 0.1f, 0.001f)
                .expectLossEquals("cable3", "generator", 0.1f, 0.001f)
                .expectLossmapNotEmpty("cable2")
                .expectVoltageAbove("cable3", 1f)
                .expectNoNaN("cable1")
                .expectNoNaN("cable2")
                .expectNoNaN("cable3")
                .expectNoDanglingLinks()
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    // ---------------------------------------------------------------- S-04

    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void s04RemoveDuringUpdate(GameTestHelper helper) {
        Scenario scenario = Scenario.named("S-04_remove_during_update")
                .tag("adversarial")
                .tag("electrical")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cableA", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("cableB", BlockKind.COPPER_CABLE, ScenarioPos.pos(2, 0, 0))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(3, 0, 0))
                // Удаляем до первого settle: блок исчезает в том же тике, что и обновление.
                .remove("cableA")
                .settle(3)
                .expectBlockAbsent("cableA")
                .expectBlockPresent("cableB")
                .expectBlockPresent("consumer")
                .expectAgentLinkCount("cableB", 0)
                .expectNodeLinkCount("cableB", 1)
                .expectLossmapEmpty("cableB")
                .expectNoDanglingLinks()
                .expectFinite("cableB")
                .expectFinite("consumer")
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    // ---------------------------------------------------------------- S-05

    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void s05ZeroAndNegativeLoad(GameTestHelper helper) {
        ScenarioBuilder builder = Scenario.named("S-05_zero_and_negative_load")
                .tag("adversarial")
                .tag("electrical")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cable", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(2, 0, 0))
                .settle(2);

        // 0 A: заявка должна быть снята, напряжение не уходит в минус.
        builder.injectAmperage("consumer", 0f)
                .recalculate("consumer")
                .settle(1)
                .checkPendingConsumerCount("generator", 0)
                .checkFinite("generator")
                .checkFinite("cable")
                .checkFinite("consumer")
                .checkVoltageAtLeast("generator", 0f)
                .checkVoltageAtLeast("cable", 0f)
                .checkActualVoltageAtLeast("consumer", 0f)
                // -5 A: тот же безопасный результат.
                .injectAmperage("consumer", -5f)
                .recalculate("consumer")
                .settle(1)
                .checkPendingConsumerCount("generator", 0)
                .checkFinite("generator")
                .checkFinite("cable")
                .checkFinite("consumer")
                .checkVoltageAtLeast("generator", 0f)
                .checkVoltageAtLeast("cable", 0f)
                .checkActualVoltageAtLeast("consumer", 0f)
                // NaN: расчётные значения конечны, заявки нет.
                .injectAmperage("consumer", Float.NaN)
                .recalculate("consumer")
                .settle(1)
                .checkPendingConsumerCount("generator", 0)
                .checkFinite("generator")
                .checkFinite("cable")
                .checkFiniteExcept("consumer", "amperage")
                .checkVoltageAtLeast("generator", 0f)
                .checkVoltageAtLeast("cable", 0f)
                .checkActualVoltageAtLeast("consumer", 0f)
                // Infinity: расчётные значения конечны, заявки нет.
                .injectAmperage("consumer", Float.POSITIVE_INFINITY)
                .recalculate("consumer")
                .settle(1)
                .checkPendingConsumerCount("generator", 0)
                .checkFinite("generator")
                .checkFinite("cable")
                .checkFiniteExcept("consumer", "amperage")
                .checkVoltageAtLeast("generator", 0f)
                .checkVoltageAtLeast("cable", 0f)
                .checkActualVoltageAtLeast("consumer", 0f)
                // Возврат корректной нагрузки: заявка снова появляется.
                .injectAmperage("consumer", 5f)
                .recalculate("consumer")
                .settle(1)
                .expectPendingConsumerCount("generator", 1)
                .expectStoredPower("generator", "consumer", 1099.75f, 0.5f)
                .expectFinite("generator")
                .expectFinite("cable")
                .expectFinite("consumer")
                .expectVoltageAtLeast("generator", 0f)
                .expectVoltageAtLeast("cable", 0f)
                .expectActualVoltageAtLeast("consumer", 0f)
                .expectNoNaN("cable");

        ScenarioRunner.run(builder.build(), new McTestWorld(helper));
    }

    // ---------------------------------------------------------------- S-06

    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void s06NaNLoadStaysSafe(GameTestHelper helper) {
        Scenario scenario = Scenario.named("S-06_nan_load")
                .tag("adversarial")
                .tag("electrical")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cable", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(2, 0, 0))
                .settle(2)
                .injectAmperage("consumer", Float.NaN)
                .recalculate("consumer")
                .settle(1)
                .expectFinite("generator")
                .expectFinite("cable")
                // Входное поле amperage теста намеренно NaN; проверяем,
                // что NaN не попал в расчётные значения потребителя.
                .expectFiniteExcept("consumer", "amperage")
                .expectNoNaN("cable")
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void s06ZeroAmperageDoesNotProduceInfinity(GameTestHelper helper) {
        Scenario scenario = Scenario.named("S-06_zero_amperage_infinity")
                .tag("adversarial")
                .tag("electrical")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cable", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(2, 0, 0))
                .settle(2)
                .injectAmperage("generator", 0f)
                // Заявка у генератора нулевой мощности: drop не должен
                // дать бесконечность (D6).
                .forceConsumerPower("generator", "consumer", 1f)
                .settle(1)
                .checkPendingConsumerCount("generator", 1)
                .checkFinite("generator")
                .checkFinite("cable")
                .checkFinite("consumer")
                .checkNoNaN("cable")
                // Recalculate обязан снять заявку, а не оставить нулевую.
                .recalculate("consumer")
                .settle(1)
                .expectPendingConsumerCount("generator", 0)
                .expectFinite("generator")
                .expectFinite("cable")
                .expectFinite("consumer")
                .expectNoNaN("cable")
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    // ---------------------------------------------------------------- S-07

    @GameTest(template = "empty_network_wide", timeoutTicks = 1200, batch = "phase_adversarial")
    public static void s07ChainOf100Cables(GameTestHelper helper) {
        List<ScenarioPos> chain = serpentine(100);

        ScenarioBuilder builder = Scenario.named("S-07_chain_100")
                .tag("adversarial")
                .tag("electrical")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0));

        for (int i = 0; i < chain.size(); i++) {
            builder.place("cable" + i, BlockKind.COPPER_CABLE, chain.get(i));
        }

        ScenarioPos last = chain.get(chain.size() - 1);
        ScenarioPos consumer = ScenarioPos.pos(last.x() - 1, 0, last.z());

        Scenario scenario = builder
                .place("consumer", BlockKind.CONSUMER, consumer)
                .settle(4)
                .expectAgentLinkCount("cable0", 1)
                .expectAgentLinkCount("cable50", 2)
                .expectAgentLinkCount("cable99", 1)
                .expectNoDuplicateLinks("cable50")
                // Формула C-04/Q-14: потеря растёт на loss каждого кабеля.
                .expectLossEquals("cable0", "generator", 0.05f, 0.001f)
                .expectLossEquals("cable50", "generator", 2.55f, 0.001f)
                .expectLossEquals("cable99", "generator", 5.0f, 0.001f)
                .expectFinite("cable99")
                .expectVoltageAbove("cable99", 1f)
                .expectNoNaN("cable99")
                .expectNoDanglingLinks()
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    // ---------------------------------------------------------------- S-08

    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void s08ReloadInTheMiddle(GameTestHelper helper) {
        Scenario scenario = Scenario.named("S-08_reload_in_the_middle")
                .tag("adversarial")
                .tag("electrical")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cableA", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .settle(2)
                .reload()
                .place("cableB", BlockKind.COPPER_CABLE, ScenarioPos.pos(2, 0, 0))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(3, 0, 0))
                .settle(3)
                .expectNodesContain("cableA", "generator")
                .expectNodesContain("cableB", "consumer")
                .expectLossEquals("cableB", "generator", 0.1f, 0.001f)
                .expectLossmapNotEmpty("cableA")
                .expectVoltageAbove("cableB", 1f)
                .expectFinite("cableA")
                .expectFinite("cableB")
                .expectNoNaN("cableB")
                .expectNoDanglingLinks()
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    // ---------------------------------------------------------------- S-09

    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void s09ChunkUnloadLeavesNoPhantoms(GameTestHelper helper) {
        Scenario scenario = Scenario.named("S-09_chunk_unload")
                .tag("adversarial")
                .tag("electrical")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cable", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(2, 0, 0))
                .settle(2)
                .captureIds()
                .unloadChunks()
                .settle(1)
                .expectCapturedIdsAbsentFromSpace()
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    // ---------------------------------------------------------------- S-10

    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void s10CorruptedNbt(GameTestHelper helper) {
        Scenario scenario = Scenario.named("S-10_corrupted_nbt")
                .tag("adversarial")
                .tag("electrical")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cable", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(2, 0, 0))
                // Изолированный генератор — только для WARN про битый netid.
                .place("probe", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 4))
                .settle(2)
                .captureIds()
                .corruptNbt("cable")
                .corruptNbt("consumer")
                .corruptNbt("probe")
                .settle(1)
                // Проверяются WARN-фрагменты, а не полный формат строк.
                // Блок не исчез, id сохранён.
                .expectBlockPresent("cable")
                .expectBlockPresent("consumer")
                .expectBlockPresent("probe")
                .expectIdEqualsCaptured("cable")
                .expectIdEqualsCaptured("consumer")
                // Сеть этого кабеля отключена: старые связи не доверяются.
                .expectAgentLinkCount("cable", 0)
                .expectNodeLinkCount("cable", 0)
                .expectLossmapEmpty("cable")
                // Битый тип поля не роняет загрузку, параметр остаётся дефолтным.
                .expectAmperage("consumer", 5f, 0.001f)
                .expectFinite("cable")
                .expectFinite("consumer")
                // WARN-фрагменты: netid (probe), loss+legacy (cable),
                // amperage (consumer).
                .expectWarningsContain("netid", "loss", "amperage", "legacy")
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    // ---------------------------------------------------------------- S-11

    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void s11PartialNetwork(GameTestHelper helper) {
        Scenario scenario = Scenario.named("S-11_partial_network")
                .tag("adversarial")
                .tag("electrical")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cableA", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("cableB", BlockKind.COPPER_CABLE, ScenarioPos.pos(2, 0, 0))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(3, 0, 0))
                .settle(2)
                .remove("cableA")
                .settle(2)
                .expectBlockAbsent("cableA")
                .expectBlockPresent("cableB")
                .expectAgentLinkCount("cableB", 0)
                .expectNodeLinkCount("cableB", 1)
                .expectLossmapEmpty("cableB")
                .expectNoDanglingLinks()
                .expectFinite("cableB")
                .expectNoNaN("cableB")
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    // ---------------------------------------------------------------- S-12

    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void s12TwoGeneratorsOneRemoved(GameTestHelper helper) {
        Scenario scenario = Scenario.named("S-12_two_generators_one_removed")
                .tag("adversarial")
                .tag("electrical")
                .place("genA", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cable", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("genB", BlockKind.GENERATOR, ScenarioPos.pos(1, 0, 1))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(2, 0, 0))
                .settle(3)
                .captureIds()
                .remove("genA")
                .settle(2)
                .expectBlockAbsent("genA")
                // D1: заявки удалённого генератора должны быть очищены.
                .expectPendingConsumerCount("genA", 0)
                // Второй генератор продолжает кормить потребителя.
                .expectPendingConsumerCount("genB", 1)
                .expectStoredPowerAtLeast("genB", "consumer", 1f)
                .expectLossmapLacks("cable", "genA")
                .expectNoDanglingLinks()
                .expectFinite("cable")
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    // ---------------------------------------------------------------- S-13

    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void s13Overload(GameTestHelper helper) {
        Scenario scenario = Scenario.named("S-13_overload")
                .tag("adversarial")
                .tag("electrical")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cable", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(2, 0, 0))
                .settle(2)
                // Умеренная перегрузка: drop положителен, но ниже номинала.
                .injectAmperage("consumer", 12f)
                .recalculate("consumer")
                .settle(2)
                .checkDropAbove("generator", 0f)
                .checkDropAtMostNominal("generator")
                .checkVoltageAtLeast("generator", 0f)
                .checkActualVoltageBelow("consumer", 220f)
                .checkFinite("generator")
                .checkFinite("cable")
                .checkFinite("consumer")
                .checkNoNaN("cable")
                // Граница: drop упирается в номинал, напряжение ровно 0.
                .injectAmperage("consumer", 100f)
                .recalculate("consumer")
                .settle(2)
                .expectDropAbove("generator", 0f)
                .expectDropAtMostNominal("generator")
                .expectDropEquals("generator", 220f, 0.001f)
                .expectVoltageAtLeast("generator", 0f)
                .expectVoltageEquals("generator", 0f, 0.001f)
                .expectActualVoltageBelow("consumer", 220f)
                .expectFinite("generator")
                .expectFinite("cable")
                .expectFinite("consumer")
                .expectNoNaN("cable")
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    // ---------------------------------------------------------------- D9

    /**
     * D9: кабель прошёл onLoad/rebuild раньше генератора. Узел ещё не
     * зарегистрирован в пространстве, но joint уже создан; собственный
     * onLoad генератора обязан довести remapLosses.
     *
     * <p>Обратный порядок получается через reloadOutOfOrder: сценарий
     * размещён как generator, cable, consumer, а onLoad идёт в обратном
     * порядке — consumer, cable, generator.</p>
     */
    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void d9ReverseLoadRemapsLosses(GameTestHelper helper) {
        Scenario scenario = Scenario.named("D9_reverse_load_remaps_losses")
                .tag("adversarial")
                .tag("electrical")
                .tag("d9")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cable", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(2, 0, 0))
                .settle(2)
                // cable.onLoad раньше generator.onLoad
                .reloadOutOfOrder()
                .settle(3)
                // Расчёт должен быть завершён генератором.
                .expectLossmapSize("cable", 1)
                .expectLossEquals("cable", "generator", 0.05f, 0.001f)
                .expectVoltageAbove("cable", 1f)
                // Запрос потребителя: 5 A * (220 - 0.05) = 1099.75 W.
                .expectStoredPower("generator", "consumer", 1099.75f, 0.5f)
                .expectFinite("generator")
                .expectFinite("cable")
                .expectFinite("consumer")
                .expectNoNaN("cable")
                // Идемпотентность: повторный onLoad/connect ничего не плодит.
                .captureTopology()
                .repeatOnLoad("generator")
                .repeatOnLoad("cable")
                .connect("cable", "generator")
                .connect("cable", "consumer")
                .settle(2)
                .expectTopologyUnchanged()
                .expectAgentLinkCount("cable", 0)
                .expectNodeLinkCount("cable", 2)
                .expectLossmapSize("cable", 1)
                .expectLossEquals("cable", "generator", 0.05f, 0.001f)
                .expectVoltageAbove("cable", 1f)
                .expectStoredPower("generator", "consumer", 1099.75f, 0.5f)
                .expectFinite("generator")
                .expectFinite("cable")
                .expectFinite("consumer")
                .expectNoNaN("cable")
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    // -------------------------------------------------------------- S-C12

    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void sC12RealNbtRoundTrip(GameTestHelper helper) {
        Scenario scenario = Scenario.named("S-C12_real_nbt")
                .tag("adversarial")
                .tag("electrical")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cable", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(2, 0, 0))
                .settle(2)
                .captureIds()
                // save -> порча полей в памяти -> load
                .roundTripNbt("generator")
                .roundTripNbt("cable")
                .roundTripNbt("consumer")
                .settle(1)
                .expectIdEqualsCaptured("generator")
                .expectIdEqualsCaptured("cable")
                .expectIdEqualsCaptured("consumer")
                .expectAmperage("generator", 10f, 0.001f)
                .expectAmperage("consumer", 5f, 0.001f)
                .expectNominalVoltage("generator", 220f, 0.001f)
                .expectCableLoss("cable", 0.05f, 0.0001f)
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    // -------------------------------------------------------------- S-C13

    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void sC13TopologyAfterReload(GameTestHelper helper) {
        Scenario scenario = Scenario.named("S-C13_topology_reload")
                .tag("adversarial")
                .tag("electrical")
                // Валидная однопортовая топология: у каждого узла ровно один
                // кабель, ветвление и цикл — только между кабелями.
                // D4 (второй кабель у узла) здесь намеренно не используется.
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cableA", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("cableB", BlockKind.COPPER_CABLE, ScenarioPos.pos(2, 0, 0))
                .place("cableC", BlockKind.COPPER_CABLE, ScenarioPos.pos(2, 0, 1))
                .place("cableD", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 1))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(1, 0, 2))
                .settle(3)
                .captureIds()
                .captureTopology()
                // Порядок загрузки чанков не гарантирован.
                .reloadOutOfOrder()
                .settle(3)
                .expectTopologyUnchanged()
                .expectIdEqualsCaptured("generator")
                .expectIdEqualsCaptured("cableA")
                .expectIdEqualsCaptured("cableB")
                .expectIdEqualsCaptured("cableC")
                .expectIdEqualsCaptured("cableD")
                .expectIdEqualsCaptured("consumer")
                // Оракул S-C13 — именно топология: набор id/nodes/links.
                // Расчёт после обратного onLoad проверяется отдельным
                // D9-тестом (d9ReverseLoadRemapsLosses).
                .expectAgentLinkCount("cableA", 2)
                .expectAgentLinkCount("cableD", 2)
                .expectNodeLinkCount("cableA", 1)
                .expectNodeLinkCount("cableD", 1)
                .expectNoDanglingLinks()
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    /**
     * Отдельная регрессия D4: модель однопортовая, второй кабель у узла
     * игнорируется (с DEBUG-логом), мультипорт не требуется.
     * Это не S-C13: S-C13 обязан оставаться на валидной топологии.
     */
    @GameTest(template = "empty_network", timeoutTicks = TIMEOUT, batch = "phase_adversarial")
    public static void d4SecondCableIsIgnored(GameTestHelper helper) {
        Scenario scenario = Scenario.named("D4_second_cable_ignored")
                .tag("adversarial")
                .tag("electrical")
                .tag("d4")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(0, 0, 0))
                .place("cableA", BlockKind.COPPER_CABLE, ScenarioPos.pos(1, 0, 0))
                .place("cableB", BlockKind.COPPER_CABLE, ScenarioPos.pos(0, 0, 1))
                .settle(2)
                // Ровно один из двух кабелей владеет генератором.
                .expectSingleJoint("generator", "cableA", "cableB")
                .expectNoDanglingLinks()
                .expectFinite("cableA")
                .expectFinite("cableB")
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }

    // ------------------------------------------------------------------

    /**
     * Змейка из {@code count} кабелей внутри структуры 18×3×12.
     * Ряды идут через один по Z, поэтому лишних соседств нет.
     */
    private static List<ScenarioPos> serpentine(int count) {
        List<ScenarioPos> cells = new ArrayList<>();
        int x = 1;
        int z = 0;
        boolean east = true;

        while (cells.size() < count) {
            for (int i = 0; i < 16 && cells.size() < count; i++) {
                cells.add(ScenarioPos.pos(x, 0, z));
                if (cells.size() == count) break;
                x += east ? 1 : -1;
            }
            if (cells.size() >= count) break;

            x -= east ? 1 : -1;
            cells.add(ScenarioPos.pos(x, 0, z + 1));
            z += 2;
            east = !east;
        }

        return cells;
    }
}

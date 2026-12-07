package ru.ie.phase.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import ru.ie.phase.Phase;
import ru.ie.phase.scenario.BlockKind;
import ru.ie.phase.scenario.Scenario;
import ru.ie.phase.scenario.ScenarioPos;
import ru.ie.phase.scenario.ScenarioRunner;

/**
 * L3 smoke: реальные блоки в мире, полный путь сеть → сущность → ядро.
 *
 * <p>Проверяет не «не упало», а конкретное состояние: кабель видит
 * генератор и потребитель, lossmap рассчитан, напряжение положительно.</p>
 */
@GameTestHolder(Phase.MODID)
@PrefixGameTestTemplate(false)
public final class ElectricalNetworkSmokeTest {

    private ElectricalNetworkSmokeTest() {
    }

    @GameTest(template = "empty_network", timeoutTicks = 400, batch = "phase_smoke")
    public static void electricalNetworkConnects(GameTestHelper helper) {
        Scenario scenario = Scenario.named("electrical_network_smoke")
                .tag("smoke")
                .tag("electrical")
                .place("generator", BlockKind.GENERATOR, ScenarioPos.pos(1, 0, 1))
                .place("cable", BlockKind.COPPER_CABLE, ScenarioPos.pos(2, 0, 1))
                .place("consumer", BlockKind.CONSUMER, ScenarioPos.pos(3, 0, 1))
                .settle(2)
                .expectNodesContain("cable", "generator", "consumer")
                .expectNodeCount("cable", 2)
                .expectLossmapNotEmpty("cable")
                .expectVoltageAbove("cable", 1f)
                .expectElementVoltageAbove("generator", 1f)
                .expectNoNaN("cable")
                .build();

        ScenarioRunner.run(scenario, new McTestWorld(helper));
    }
}

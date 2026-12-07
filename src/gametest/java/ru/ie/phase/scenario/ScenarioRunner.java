package ru.ie.phase.scenario;

import java.util.ArrayList;
import java.util.List;

/**
 * Исполняет сценарий в {@link TestWorld}.
 *
 * <p>Шаги до первого {@link ScenarioStep.Settle} выполняются сразу.
 * Пауза передаётся миру как {@link TestWorld#afterTicks}, после чего
 * исполнение продолжается с того же места. Ошибка сохраняет артефакты
 * и переводит мир в состояние падения.</p>
 */
public final class ScenarioRunner {

    private ScenarioRunner() {
    }

    public static ScenarioResult run(Scenario scenario, TestWorld world) {
        ScenarioContext context = new ScenarioContext(world, scenario.positions(), scenario.kinds());
        ScenarioResult result = new ScenarioResult(scenario.name());
        execute(scenario, context, result, 0);
        return result;
    }

    private static void execute(Scenario scenario, ScenarioContext context, ScenarioResult result, int index) {
        try {
            List<ScenarioStep> steps = scenario.steps();

            for (int i = index; i < steps.size(); i++) {
                ScenarioStep step = steps.get(i);

                if (step instanceof ScenarioStep.Settle settle) {
                    int next = i + 1;
                    context.world().afterTicks(settle.ticks(), () -> execute(scenario, context, result, next));
                    return;
                }

                step.apply(context);
            }

            List<String> failures = new ArrayList<>();
            for (ScenarioExpectation expectation : scenario.expectations()) {
                try {
                    expectation.verify(context);
                } catch (RuntimeException error) {
                    failures.add(error.getMessage() == null ? error.toString() : error.getMessage());
                }
            }

            if (!failures.isEmpty()) {
                throw new ScenarioAssertionException(String.join("\n", failures));
            }

            ArtifactCollector.clear(scenario.name());
            result.passed();
            context.world().succeed();
        } catch (RuntimeException error) {
            String message = error.getMessage() == null ? error.toString() : error.getMessage();
            result.addFailure(message);
            result.failed(ArtifactCollector.write(scenario, context, result));
            context.world().fail("сценарий '" + scenario.name() + "' упал: " + message);
        }
    }
}

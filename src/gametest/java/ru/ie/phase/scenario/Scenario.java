package ru.ie.phase.scenario;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Описание одного сценария: шаги, проверки и именованные позиции.
 * Не зависит от Minecraft.
 */
public final class Scenario {

    private final String name;
    private final List<String> tags;
    private final Map<String, ScenarioPos> positions;
    private final Map<String, BlockKind> kinds;
    private final List<ScenarioStep> steps;
    private final List<ScenarioExpectation> expectations;

    Scenario(String name,
             List<String> tags,
             Map<String, ScenarioPos> positions,
             Map<String, BlockKind> kinds,
             List<ScenarioStep> steps,
             List<ScenarioExpectation> expectations) {
        this.name = name;
        this.tags = List.copyOf(tags);
        this.positions = Collections.unmodifiableMap(new LinkedHashMap<>(positions));
        this.kinds = Collections.unmodifiableMap(new LinkedHashMap<>(kinds));
        this.steps = List.copyOf(steps);
        this.expectations = List.copyOf(expectations);
    }

    public static ScenarioBuilder named(String name) {
        return new ScenarioBuilder(name);
    }

    public String name() {
        return name;
    }

    public List<String> tags() {
        return tags;
    }

    public Map<String, ScenarioPos> positions() {
        return positions;
    }

    public Map<String, BlockKind> kinds() {
        return kinds;
    }

    public List<ScenarioStep> steps() {
        return steps;
    }

    public List<ScenarioExpectation> expectations() {
        return expectations;
    }

    public String describeSteps() {
        StringBuilder out = new StringBuilder();
        for (ScenarioStep step : steps) {
            out.append("- ").append(step.describe()).append('\n');
        }
        for (ScenarioExpectation expectation : expectations) {
            out.append("- expect ").append(expectation.describe()).append('\n');
        }
        return out.toString();
    }
}

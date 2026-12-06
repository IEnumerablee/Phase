package ru.ie.phase.scenario;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Пошаговая сборка {@link Scenario}.
 */
public final class ScenarioBuilder {

    private final String name;
    private final List<String> tags = new ArrayList<>();
    private final Map<String, ScenarioPos> positions = new LinkedHashMap<>();
    private final Map<String, BlockKind> kinds = new LinkedHashMap<>();
    private final List<ScenarioStep> steps = new ArrayList<>();
    private final List<ScenarioExpectation> expectations = new ArrayList<>();

    ScenarioBuilder(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("у сценария должно быть имя");
        }
        this.name = name;
    }

    public ScenarioBuilder tag(String tag) {
        tags.add(tag);
        return this;
    }

    public ScenarioBuilder place(BlockKind kind, ScenarioPos pos) {
        return place(kind.name().toLowerCase() + "_" + positions.size(), kind, pos);
    }

    public ScenarioBuilder place(String name, BlockKind kind, ScenarioPos pos) {
        if (positions.containsKey(name)) {
            throw new IllegalArgumentException("позиция уже занята: " + name);
        }
        positions.put(name, pos);
        kinds.put(name, kind);
        steps.add(new ScenarioStep.Place(pos, kind));
        return this;
    }

    public ScenarioBuilder remove(String name) {
        ScenarioPos pos = requirePosition(name);
        steps.add(new ScenarioStep.Remove(pos));
        return this;
    }

    public ScenarioBuilder settle(int ticks) {
        steps.add(new ScenarioStep.Settle(ticks));
        return this;
    }

    public ScenarioBuilder expectNodeCount(String cable, int expected) {
        expectations.add(ScenarioExpectation.nodeCount(requireCable(cable), expected));
        return this;
    }

    public ScenarioBuilder expectNodesContain(String cable, String... nodes) {
        expectations.add(ScenarioExpectation.nodesContain(requireCable(cable), nodes));
        return this;
    }

    public ScenarioBuilder expectLossmapNotEmpty(String cable) {
        expectations.add(ScenarioExpectation.lossmapNotEmpty(requireCable(cable)));
        return this;
    }

    public ScenarioBuilder expectVoltageAbove(String cable, float minimum) {
        expectations.add(ScenarioExpectation.voltageAbove(requireCable(cable), minimum));
        return this;
    }

    public ScenarioBuilder expectElementVoltageAbove(String name, float minimum) {
        requirePosition(name);
        expectations.add(ScenarioExpectation.elementVoltageAbove(name, minimum));
        return this;
    }

    public ScenarioBuilder expectNoNaN(String cable) {
        expectations.add(ScenarioExpectation.noNaN(requireCable(cable)));
        return this;
    }

    public Scenario build() {
        if (steps.isEmpty()) {
            throw new IllegalStateException("сценарий без шагов: " + name);
        }
        if (expectations.isEmpty()) {
            throw new IllegalStateException("сценарий без проверок: " + name);
        }
        return new Scenario(name, tags, positions, kinds, steps, expectations);
    }

    private ScenarioPos requirePosition(String name) {
        ScenarioPos pos = positions.get(name);
        if (pos == null) {
            throw new IllegalArgumentException("неизвестная позиция: " + name);
        }
        return pos;
    }

    private String requireCable(String name) {
        requirePosition(name);
        BlockKind kind = kinds.get(name);
        if (kind == null || !kind.isCable()) {
            throw new IllegalArgumentException("позиция не является кабелем: " + name);
        }
        return name;
    }
}

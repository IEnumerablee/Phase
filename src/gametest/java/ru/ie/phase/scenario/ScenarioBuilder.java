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

    public ScenarioBuilder connect(String from, String to) {
        ScenarioPos a = requirePosition(from);
        ScenarioPos b = requirePosition(to);
        steps.add(new ScenarioStep.Connect(a, b));
        return this;
    }

    public ScenarioBuilder connectSelf(String cable) {
        steps.add(new ScenarioStep.ConnectSelf(requirePosition(cable)));
        return this;
    }

    public ScenarioBuilder injectAmperage(String name, float value) {
        steps.add(new ScenarioStep.InjectAmperage(requirePosition(name), value));
        return this;
    }

    public ScenarioBuilder forceConsumerPower(String generator, String consumer, float power) {
        ScenarioPos generatorPos = requirePosition(generator);
        ScenarioPos consumerPos = requirePosition(consumer);
        steps.add(new ScenarioStep.ForceConsumerPower(generatorPos, consumerPos, power));
        return this;
    }

    public ScenarioBuilder recalculate(String consumer) {
        steps.add(new ScenarioStep.Recalculate(requirePosition(consumer)));
        return this;
    }

    public ScenarioBuilder reload() {
        steps.add(new ScenarioStep.Reload(false));
        return this;
    }

    public ScenarioBuilder reloadOutOfOrder() {
        steps.add(new ScenarioStep.Reload(true));
        return this;
    }

    public ScenarioBuilder unloadChunks() {
        steps.add(new ScenarioStep.UnloadChunks());
        return this;
    }

    public ScenarioBuilder repeatOnLoad(String name) {
        steps.add(new ScenarioStep.RepeatOnLoad(requirePosition(name)));
        return this;
    }

    public ScenarioBuilder roundTripNbt(String name) {
        steps.add(new ScenarioStep.RoundTripNbt(requirePosition(name)));
        return this;
    }

    public ScenarioBuilder corruptNbt(String name) {
        steps.add(new ScenarioStep.CorruptNbt(requirePosition(name)));
        return this;
    }

    public ScenarioBuilder captureIds() {
        steps.add(new ScenarioStep.CaptureIds());
        return this;
    }

    public ScenarioBuilder captureTopology() {
        steps.add(new ScenarioStep.CaptureTopology());
        return this;
    }

    /**
     * Немедленная проверка в середине сценария (не в конце).
     */
    public ScenarioBuilder check(ScenarioExpectation expectation) {
        steps.add(new ScenarioStep.Check(expectation));
        return this;
    }

    public ScenarioBuilder checkPendingConsumerCount(String generator, int expected) {
        requirePosition(generator);
        return check(ScenarioExpectation.pendingConsumerCount(generator, expected));
    }

    public ScenarioBuilder checkFinite(String name) {
        requirePosition(name);
        return check(ScenarioExpectation.finite(name));
    }

    public ScenarioBuilder checkFiniteExcept(String name, String... excluded) {
        requirePosition(name);
        return check(ScenarioExpectation.finiteExcept(name, excluded));
    }

    public ScenarioBuilder checkVoltageAtLeast(String name, float minimum) {
        requirePosition(name);
        return check(ScenarioExpectation.voltageAtLeast(name, minimum));
    }

    public ScenarioBuilder checkActualVoltageAtLeast(String name, float minimum) {
        requirePosition(name);
        return check(ScenarioExpectation.actualVoltageAtLeast(name, minimum));
    }

    public ScenarioBuilder checkActualVoltageBelow(String name, float maximum) {
        requirePosition(name);
        return check(ScenarioExpectation.actualVoltageBelow(name, maximum));
    }

    public ScenarioBuilder checkDropAbove(String generator, float minimum) {
        requirePosition(generator);
        return check(ScenarioExpectation.dropAbove(generator, minimum));
    }

    public ScenarioBuilder checkDropAtMostNominal(String generator) {
        requirePosition(generator);
        return check(ScenarioExpectation.dropAtMostNominal(generator));
    }

    public ScenarioBuilder checkNoNaN(String cable) {
        return check(ScenarioExpectation.noNaN(requireCable(cable)));
    }

    public ScenarioBuilder expectNodeCount(String cable, int expected) {
        expectations.add(ScenarioExpectation.nodeCount(requireCable(cable), expected));
        return this;
    }

    public ScenarioBuilder expectNodeLinkCount(String cable, int expected) {
        expectations.add(ScenarioExpectation.nodeLinkCount(requireCable(cable), expected));
        return this;
    }

    public ScenarioBuilder expectAgentLinkCount(String cable, int expected) {
        expectations.add(ScenarioExpectation.agentLinkCount(requireCable(cable), expected));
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

    public ScenarioBuilder expectLossmapEmpty(String cable) {
        expectations.add(ScenarioExpectation.lossmapEmpty(requireCable(cable)));
        return this;
    }

    public ScenarioBuilder expectLossmapSize(String cable, int expected) {
        expectations.add(ScenarioExpectation.lossmapSize(requireCable(cable), expected));
        return this;
    }

    public ScenarioBuilder expectLossmapLacks(String cable, String generator) {
        requirePosition(generator);
        expectations.add(ScenarioExpectation.lossmapLacks(requireCable(cable), generator));
        return this;
    }

    public ScenarioBuilder expectLossEquals(String cable, String generator,
                                            float value, float tolerance) {
        requirePosition(generator);
        expectations.add(ScenarioExpectation.lossEquals(requireCable(cable), generator, value, tolerance));
        return this;
    }

    public ScenarioBuilder expectVoltageAbove(String cable, float minimum) {
        expectations.add(ScenarioExpectation.voltageAbove(requireCable(cable), minimum));
        return this;
    }

    public ScenarioBuilder expectVoltageAtLeast(String name, float minimum) {
        requirePosition(name);
        expectations.add(ScenarioExpectation.voltageAtLeast(name, minimum));
        return this;
    }

    public ScenarioBuilder expectElementVoltageAbove(String name, float minimum) {
        requirePosition(name);
        expectations.add(ScenarioExpectation.elementVoltageAbove(name, minimum));
        return this;
    }

    public ScenarioBuilder expectActualVoltageAtLeast(String name, float minimum) {
        requirePosition(name);
        expectations.add(ScenarioExpectation.actualVoltageAtLeast(name, minimum));
        return this;
    }

    public ScenarioBuilder expectActualVoltageBelow(String name, float maximum) {
        requirePosition(name);
        expectations.add(ScenarioExpectation.actualVoltageBelow(name, maximum));
        return this;
    }

    public ScenarioBuilder expectDropAbove(String generator, float minimum) {
        requirePosition(generator);
        expectations.add(ScenarioExpectation.dropAbove(generator, minimum));
        return this;
    }

    public ScenarioBuilder expectDropAtMostNominal(String generator) {
        requirePosition(generator);
        expectations.add(ScenarioExpectation.dropAtMostNominal(generator));
        return this;
    }

    public ScenarioBuilder expectDropEquals(String generator, float value, float tolerance) {
        requirePosition(generator);
        expectations.add(ScenarioExpectation.dropEquals(generator, value, tolerance));
        return this;
    }

    public ScenarioBuilder expectVoltageEquals(String name, float value, float tolerance) {
        requirePosition(name);
        expectations.add(ScenarioExpectation.voltageEquals(name, value, tolerance));
        return this;
    }

    public ScenarioBuilder expectNoNaN(String cable) {
        expectations.add(ScenarioExpectation.noNaN(requireCable(cable)));
        return this;
    }

    public ScenarioBuilder expectFinite(String name) {
        requirePosition(name);
        expectations.add(ScenarioExpectation.finite(name));
        return this;
    }

    public ScenarioBuilder expectFiniteExcept(String name, String... excluded) {
        requirePosition(name);
        expectations.add(ScenarioExpectation.finiteExcept(name, excluded));
        return this;
    }

    public ScenarioBuilder expectSingleJoint(String node, String... cables) {
        requirePosition(node);
        for (String cable : cables) requireCable(cable);
        expectations.add(ScenarioExpectation.singleJoint(node, cables));
        return this;
    }

    public ScenarioBuilder expectNoSelfLink(String cable) {
        expectations.add(ScenarioExpectation.noSelfLink(requireCable(cable)));
        return this;
    }

    public ScenarioBuilder expectNoDuplicateLinks(String cable) {
        expectations.add(ScenarioExpectation.noDuplicateLinks(requireCable(cable)));
        return this;
    }

    public ScenarioBuilder expectNoDanglingLinks() {
        expectations.add(ScenarioExpectation.noDanglingLinks());
        return this;
    }

    public ScenarioBuilder expectPendingConsumerCount(String generator, int expected) {
        requirePosition(generator);
        expectations.add(ScenarioExpectation.pendingConsumerCount(generator, expected));
        return this;
    }

    public ScenarioBuilder expectStoredPowerAtLeast(String generator, String consumer, float minimum) {
        requirePosition(generator);
        requirePosition(consumer);
        expectations.add(ScenarioExpectation.storedPowerAtLeast(generator, consumer, minimum));
        return this;
    }

    public ScenarioBuilder expectStoredPower(String generator, String consumer,
                                             float value, float tolerance) {
        requirePosition(generator);
        requirePosition(consumer);
        expectations.add(ScenarioExpectation.storedPower(generator, consumer, value, tolerance));
        return this;
    }

    public ScenarioBuilder expectWarningsContain(String... fragments) {
        expectations.add(ScenarioExpectation.warningsContain(fragments));
        return this;
    }

    public ScenarioBuilder expectIdEqualsCaptured(String name) {
        requirePosition(name);
        expectations.add(ScenarioExpectation.idEqualsCaptured(name));
        return this;
    }

    public ScenarioBuilder expectIdDiffersFromCaptured(String name) {
        requirePosition(name);
        expectations.add(ScenarioExpectation.idDiffersFromCaptured(name));
        return this;
    }

    public ScenarioBuilder expectAmperage(String name, float value, float tolerance) {
        requirePosition(name);
        expectations.add(ScenarioExpectation.amperage(name, value, tolerance));
        return this;
    }

    public ScenarioBuilder expectNominalVoltage(String name, float value, float tolerance) {
        requirePosition(name);
        expectations.add(ScenarioExpectation.nominalVoltage(name, value, tolerance));
        return this;
    }

    public ScenarioBuilder expectCableLoss(String cable, float value, float tolerance) {
        expectations.add(ScenarioExpectation.cableLoss(requireCable(cable), value, tolerance));
        return this;
    }

    public ScenarioBuilder expectTopologyUnchanged() {
        expectations.add(ScenarioExpectation.topologyUnchanged());
        return this;
    }

    public ScenarioBuilder expectCapturedIdsAbsentFromSpace() {
        expectations.add(ScenarioExpectation.capturedIdsAbsentFromSpace());
        return this;
    }

    public ScenarioBuilder expectBlockPresent(String name) {
        requirePosition(name);
        expectations.add(ScenarioExpectation.blockPresent(name));
        return this;
    }

    public ScenarioBuilder expectBlockAbsent(String name) {
        requirePosition(name);
        expectations.add(ScenarioExpectation.blockAbsent(name));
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

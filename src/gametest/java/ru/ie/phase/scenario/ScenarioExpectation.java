package ru.ie.phase.scenario;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Проверка состояния после шагов.
 * Оракул: ожидаемое значение или запрещённое состояние.
 */
public interface ScenarioExpectation {

    void verify(ScenarioContext context);

    String describe();

    static ScenarioExpectation nodeCount(String cable, int expected) {
        return new NodeCount(cable, expected);
    }

    static ScenarioExpectation nodesContain(String cable, String... nodeNames) {
        return new NodesContain(cable, List.of(nodeNames));
    }

    static ScenarioExpectation lossmapNotEmpty(String cable) {
        return new LossmapNotEmpty(cable);
    }

    static ScenarioExpectation voltageAbove(String cable, float minimum) {
        return new VoltageAbove(cable, minimum);
    }

    static ScenarioExpectation elementVoltageAbove(String name, float minimum) {
        return new ElementVoltageAbove(name, minimum);
    }

    static ScenarioExpectation noNaN(String cable) {
        return new NoNaN(cable);
    }

    record NodeCount(String cable, int expected) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            NetworkSnapshot snapshot = context.network(cable);
            if (snapshot.nodeCount() != expected) {
                throw new ScenarioAssertionException(
                        "кабель '%s': ожидалось узлов %d, получено %d\n%s"
                                .formatted(cable, expected, snapshot.nodeCount(), snapshot.toText()));
            }
        }

        @Override
        public String describe() {
            return "cable " + cable + " has " + expected + " nodes";
        }
    }

    record NodesContain(String cable, List<String> nodeNames) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            NetworkSnapshot snapshot = context.network(cable);
            Set<String> expectedIds = new LinkedHashSet<>();
            for (String name : nodeNames) {
                Optional<String> id = context.world().networkId(context.pos(name));
                if (id.isEmpty()) {
                    throw new ScenarioAssertionException(
                            "узел '%s' в %s не имеет сетевого id\n%s"
                                    .formatted(name, context.pos(name), snapshot.toText()));
                }
                expectedIds.add(id.get());
            }

            Set<String> missing = new LinkedHashSet<>(expectedIds);
            missing.removeAll(snapshot.nodeIds());
            if (!missing.isEmpty()) {
                throw new ScenarioAssertionException(
                        "кабель '%s' не видит узлы %s (ожидались id %s)\n%s"
                                .formatted(cable, missing, expectedIds, snapshot.toText()));
            }
        }

        @Override
        public String describe() {
            return "cable " + cable + " is linked to " + nodeNames;
        }
    }

    record LossmapNotEmpty(String cable) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            NetworkSnapshot snapshot = context.network(cable);
            if (!snapshot.hasLossmap()) {
                throw new ScenarioAssertionException(
                        "кабель '%s': lossmap пуст, сеть не рассчитана\n%s"
                                .formatted(cable, snapshot.toText()));
            }
        }

        @Override
        public String describe() {
            return "cable " + cable + " has non-empty lossmap";
        }
    }

    record VoltageAbove(String cable, float minimum) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            NetworkSnapshot snapshot = context.network(cable);
            if (!(snapshot.cableVoltage() > minimum)) {
                throw new ScenarioAssertionException(
                        "кабель '%s': напряжение должно быть > %s, получено %s\n%s"
                                .formatted(cable, minimum, snapshot.cableVoltage(), snapshot.toText()));
            }
        }

        @Override
        public String describe() {
            return "cable " + cable + " voltage > " + minimum;
        }
    }

    record ElementVoltageAbove(String name, float minimum) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Optional<Float> voltage = context.world().voltage(context.pos(name));
            if (voltage.isEmpty()) {
                throw new ScenarioAssertionException(
                        "элемент '%s' в %s не имеет напряжения".formatted(name, context.pos(name)));
            }
            if (!(voltage.get() > minimum)) {
                throw new ScenarioAssertionException(
                        "элемент '%s': напряжение должно быть > %s, получено %s"
                                .formatted(name, minimum, voltage.get()));
            }
        }

        @Override
        public String describe() {
            return "element " + name + " voltage > " + minimum;
        }
    }

    record NoNaN(String cable) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            NetworkSnapshot snapshot = context.network(cable);
            if (snapshot.hasNaN()) {
                throw new ScenarioAssertionException(
                        "кабель '%s': NaN или бесконечность в снимке сети\n%s"
                                .formatted(cable, snapshot.toText()));
            }
        }

        @Override
        public String describe() {
            return "cable " + cable + " has no NaN/Infinity";
        }
    }
}

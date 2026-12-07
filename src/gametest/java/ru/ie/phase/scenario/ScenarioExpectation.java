package ru.ie.phase.scenario;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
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

    static ScenarioExpectation nodeLinkCount(String cable, int expected) {
        return new NodeLinkCount(cable, expected);
    }

    static ScenarioExpectation agentLinkCount(String cable, int expected) {
        return new AgentLinkCount(cable, expected);
    }

    static ScenarioExpectation nodesContain(String cable, String... nodeNames) {
        return new NodesContain(cable, List.of(nodeNames));
    }

    static ScenarioExpectation lossmapNotEmpty(String cable) {
        return new LossmapNotEmpty(cable);
    }

    static ScenarioExpectation lossmapEmpty(String cable) {
        return new LossmapEmpty(cable);
    }

    static ScenarioExpectation lossmapSize(String cable, int expected) {
        return new LossmapSize(cable, expected);
    }

    static ScenarioExpectation lossmapLacks(String cable, String generator) {
        return new LossmapLacks(cable, generator);
    }

    static ScenarioExpectation lossEquals(String cable, String generator,
                                          float value, float tolerance) {
        return new LossEquals(cable, generator, value, tolerance);
    }

    static ScenarioExpectation voltageAbove(String cable, float minimum) {
        return new VoltageAbove(cable, minimum);
    }

    static ScenarioExpectation voltageAtLeast(String name, float minimum) {
        return new VoltageAtLeast(name, minimum);
    }

    static ScenarioExpectation elementVoltageAbove(String name, float minimum) {
        return new ElementVoltageAbove(name, minimum);
    }

    static ScenarioExpectation actualVoltageAtLeast(String name, float minimum) {
        return new ActualVoltageAtLeast(name, minimum);
    }

    static ScenarioExpectation actualVoltageBelow(String name, float maximum) {
        return new ActualVoltageBelow(name, maximum);
    }

    static ScenarioExpectation dropAbove(String generator, float minimum) {
        return new DropAbove(generator, minimum);
    }

    static ScenarioExpectation dropAtMostNominal(String generator) {
        return new DropAtMostNominal(generator);
    }

    static ScenarioExpectation dropEquals(String generator, float value, float tolerance) {
        return new DropEquals(generator, value, tolerance);
    }

    static ScenarioExpectation voltageEquals(String name, float value, float tolerance) {
        return new VoltageEquals(name, value, tolerance);
    }

    static ScenarioExpectation noNaN(String cable) {
        return new NoNaN(cable);
    }

    static ScenarioExpectation finite(String name) {
        return new Finite(name);
    }

    static ScenarioExpectation finiteExcept(String name, String... excluded) {
        return new FiniteExcept(name, Set.of(excluded));
    }

    static ScenarioExpectation singleJoint(String node, String... cables) {
        return new SingleJoint(node, List.of(cables));
    }

    static ScenarioExpectation noSelfLink(String cable) {
        return new NoSelfLink(cable);
    }

    static ScenarioExpectation noDuplicateLinks(String cable) {
        return new NoDuplicateLinks(cable);
    }

    static ScenarioExpectation noDanglingLinks() {
        return new NoDanglingLinks();
    }

    static ScenarioExpectation pendingConsumerCount(String generator, int expected) {
        return new PendingConsumerCount(generator, expected);
    }

    static ScenarioExpectation storedPowerAtLeast(String generator, String consumer, float minimum) {
        return new StoredPowerAtLeast(generator, consumer, minimum);
    }

    static ScenarioExpectation storedPower(String generator, String consumer,
                                           float value, float tolerance) {
        return new StoredPower(generator, consumer, value, tolerance);
    }

    static ScenarioExpectation warningsContain(String... fragments) {
        return new WarningsContain(List.of(fragments));
    }

    static ScenarioExpectation idEqualsCaptured(String name) {
        return new IdEqualsCaptured(name);
    }

    static ScenarioExpectation idDiffersFromCaptured(String name) {
        return new IdDiffersFromCaptured(name);
    }

    static ScenarioExpectation amperage(String name, float value, float tolerance) {
        return new Amperage(name, value, tolerance);
    }

    static ScenarioExpectation nominalVoltage(String name, float value, float tolerance) {
        return new NominalVoltage(name, value, tolerance);
    }

    static ScenarioExpectation cableLoss(String cable, float value, float tolerance) {
        return new CableLoss(cable, value, tolerance);
    }

    static ScenarioExpectation topologyUnchanged() {
        return new TopologyUnchanged();
    }

    static ScenarioExpectation capturedIdsAbsentFromSpace() {
        return new CapturedIdsAbsentFromSpace();
    }

    static ScenarioExpectation blockPresent(String name) {
        return new BlockPresent(name);
    }

    static ScenarioExpectation blockAbsent(String name) {
        return new BlockAbsent(name);
    }

    // ------------------------------------------------------------------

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

    record NodeLinkCount(String cable, int expected) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            int actual = context.world().nodeLinks(context.pos(cable)).size();
            if (actual != expected) {
                throw new ScenarioAssertionException(
                        "кабель '%s': ожидалось узловых связей %d, получено %d %s"
                                .formatted(cable, expected, actual,
                                        context.world().nodeLinks(context.pos(cable))));
            }
        }

        @Override
        public String describe() {
            return "cable " + cable + " has " + expected + " raw node links";
        }
    }

    record AgentLinkCount(String cable, int expected) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            int actual = context.world().agentLinks(context.pos(cable)).size();
            if (actual != expected) {
                throw new ScenarioAssertionException(
                        "кабель '%s': ожидалось связей с кабелями %d, получено %d %s"
                                .formatted(cable, expected, actual,
                                        context.world().agentLinks(context.pos(cable))));
            }
        }

        @Override
        public String describe() {
            return "cable " + cable + " has " + expected + " raw agent links";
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

    record LossmapEmpty(String cable) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            NetworkSnapshot snapshot = context.network(cable);
            if (snapshot.hasLossmap()) {
                throw new ScenarioAssertionException(
                        "кабель '%s': lossmap должен быть пуст\n%s"
                                .formatted(cable, snapshot.toText()));
            }
        }

        @Override
        public String describe() {
            return "cable " + cable + " has empty lossmap";
        }
    }

    record LossmapSize(String cable, int expected) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            NetworkSnapshot snapshot = context.network(cable);
            if (snapshot.lossmap().size() != expected) {
                throw new ScenarioAssertionException(
                        "кабель '%s': ожидалось записей lossmap %d, получено %d\n%s"
                                .formatted(cable, expected, snapshot.lossmap().size(),
                                        snapshot.toText()));
            }
        }

        @Override
        public String describe() {
            return "cable " + cable + " lossmap size = " + expected;
        }
    }

    record LossmapLacks(String cable, String generator) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Optional<String> id = context.resolveId(generator);
            if (id.isEmpty()) {
                throw new ScenarioAssertionException(
                        "генератор '%s' не имеет id (ни текущего, ни запомненного)".formatted(generator));
            }
            NetworkSnapshot snapshot = context.network(cable);
            if (snapshot.lossmap().containsKey(id.get())) {
                throw new ScenarioAssertionException(
                        "кабель '%s' всё ещё содержит потерю до удалённого генератора '%s'\n%s"
                                .formatted(cable, generator, snapshot.toText()));
            }
        }

        @Override
        public String describe() {
            return "cable " + cable + " lossmap has no generator " + generator;
        }
    }

    record LossEquals(String cable, String generator, float value, float tolerance)
            implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Optional<String> id = context.resolveId(generator);
            if (id.isEmpty()) {
                throw new ScenarioAssertionException("генератор '%s' не имеет id".formatted(generator));
            }
            Optional<Float> loss = context.world().loss(context.pos(cable), id.get());
            if (loss.isEmpty()) {
                throw new ScenarioAssertionException(
                        "кабель '%s': нет потери до генератора '%s'\n%s"
                                .formatted(cable, generator, context.network(cable).toText()));
            }
            if (Math.abs(loss.get() - value) > tolerance) {
                throw new ScenarioAssertionException(
                        "кабель '%s': потеря до '%s' ожидалась %s ± %s, получена %s"
                                .formatted(cable, generator, value, tolerance, loss.get()));
            }
        }

        @Override
        public String describe() {
            return "cable " + cable + " loss to " + generator + " = " + value
                    + " ± " + tolerance;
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

    record VoltageAtLeast(String name, float minimum) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Optional<Float> voltage = context.world().voltage(context.pos(name));
            if (voltage.isEmpty()) {
                throw new ScenarioAssertionException(
                        "элемент '%s' в %s не имеет напряжения".formatted(name, context.pos(name)));
            }
            if (!(voltage.get() >= minimum)) {
                throw new ScenarioAssertionException(
                        "элемент '%s': напряжение должно быть >= %s, получено %s"
                                .formatted(name, minimum, voltage.get()));
            }
        }

        @Override
        public String describe() {
            return "element " + name + " voltage >= " + minimum;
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

    record ActualVoltageAtLeast(String name, float minimum) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Optional<Float> voltage = context.world().actualVoltage(context.pos(name));
            if (voltage.isEmpty()) {
                throw new ScenarioAssertionException(
                        "элемент '%s' в %s не имеет фактического напряжения"
                                .formatted(name, context.pos(name)));
            }
            if (!(voltage.get() >= minimum)) {
                throw new ScenarioAssertionException(
                        "элемент '%s': фактическое напряжение должно быть >= %s, получено %s"
                                .formatted(name, minimum, voltage.get()));
            }
        }

        @Override
        public String describe() {
            return "element " + name + " actual voltage >= " + minimum;
        }
    }

    record ActualVoltageBelow(String name, float maximum) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Optional<Float> voltage = context.world().actualVoltage(context.pos(name));
            if (voltage.isEmpty()) {
                throw new ScenarioAssertionException(
                        "элемент '%s' в %s не имеет фактического напряжения"
                                .formatted(name, context.pos(name)));
            }
            if (!(voltage.get() < maximum)) {
                throw new ScenarioAssertionException(
                        "элемент '%s': фактическое напряжение должно быть < %s, получено %s"
                                .formatted(name, maximum, voltage.get()));
            }
        }

        @Override
        public String describe() {
            return "element " + name + " actual voltage < " + maximum;
        }
    }

    record DropAbove(String generator, float minimum) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Float drop = context.world().finiteValues(context.pos(generator)).get("drop");
            if (drop == null) {
                throw new ScenarioAssertionException(
                        "генератор '%s' не отдаёт drop".formatted(generator));
            }
            if (!(drop > minimum)) {
                throw new ScenarioAssertionException(
                        "генератор '%s': drop должен быть > %s, получен %s"
                                .formatted(generator, minimum, drop));
            }
        }

        @Override
        public String describe() {
            return "generator " + generator + " drop > " + minimum;
        }
    }

    record DropAtMostNominal(String generator) implements ScenarioExpectation {

        private static final float TOLERANCE = 0.001f;

        @Override
        public void verify(ScenarioContext context) {
            Float drop = context.world().finiteValues(context.pos(generator)).get("drop");
            Optional<Float> nominal = context.world().nominalVoltage(context.pos(generator));

            if (drop == null || nominal.isEmpty()) {
                throw new ScenarioAssertionException(
                        "генератор '%s' не отдаёт drop/nominalVoltage".formatted(generator));
            }
            if (!Float.isFinite(drop) || drop < 0f || drop > nominal.get() + TOLERANCE) {
                throw new ScenarioAssertionException(
                        "генератор '%s': drop должен быть в [0, %s], получен %s"
                                .formatted(generator, nominal.get(), drop));
            }
        }

        @Override
        public String describe() {
            return "generator " + generator + " has 0 <= drop <= nominalVoltage";
        }
    }

    record DropEquals(String generator, float value, float tolerance) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Float drop = context.world().finiteValues(context.pos(generator)).get("drop");
            if (drop == null) {
                throw new ScenarioAssertionException(
                        "генератор '%s' не отдаёт drop".formatted(generator));
            }
            if (!Float.isFinite(drop) || Math.abs(drop - value) > tolerance) {
                throw new ScenarioAssertionException(
                        "генератор '%s': drop ожидался %s ± %s, получен %s"
                                .formatted(generator, value, tolerance, drop));
            }
        }

        @Override
        public String describe() {
            return "generator " + generator + " drop = " + value + " ± " + tolerance;
        }
    }

    record VoltageEquals(String name, float value, float tolerance) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Optional<Float> voltage = context.world().voltage(context.pos(name));
            if (voltage.isEmpty()) {
                throw new ScenarioAssertionException(
                        "элемент '%s' не отдаёт напряжение".formatted(name));
            }
            float actual = voltage.get();
            if (!Float.isFinite(actual) || Math.abs(actual - value) > tolerance) {
                throw new ScenarioAssertionException(
                        "элемент '%s': напряжение ожидалось %s ± %s, получено %s"
                                .formatted(name, value, tolerance, actual));
            }
        }

        @Override
        public String describe() {
            return "element " + name + " voltage = " + value + " ± " + tolerance;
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

    record Finite(String name) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Map<String, Float> values = context.world().finiteValues(context.pos(name));
            List<String> bad = new ArrayList<>();
            values.forEach((key, value) -> {
                if (value == null || Float.isNaN(value) || Float.isInfinite(value)) {
                    bad.add(key + "=" + value);
                }
            });
            if (!bad.isEmpty()) {
                throw new ScenarioAssertionException(
                        "элемент '%s' содержит недопустимые значения: %s\nвсе значения: %s"
                                .formatted(name, bad, values));
            }
        }

        @Override
        public String describe() {
            return "element " + name + " has only finite values";
        }
    }

    /**
     * Проверка расчётного состояния элемента без полей, которые тест
     * намеренно испортил на входе (например, NaN-ампераж потребителя).
     * NaN на входе не должен заражать сеть, но само входное поле не
     * является вычисленным состоянием.
     */
    record FiniteExcept(String name, Set<String> excluded) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Map<String, Float> values = context.world().finiteValues(context.pos(name));
            List<String> bad = new ArrayList<>();
            values.forEach((key, value) -> {
                if (excluded.contains(key)) return;
                if (value == null || Float.isNaN(value) || Float.isInfinite(value)) {
                    bad.add(key + "=" + value);
                }
            });
            if (!bad.isEmpty()) {
                throw new ScenarioAssertionException(
                        "элемент '%s' содержит недопустимые расчётные значения: %s\nвсе значения: %s"
                                .formatted(name, bad, values));
            }
        }

        @Override
        public String describe() {
            return "element " + name + " has finite derived values except " + excluded;
        }
    }

    /**
     * Однопортовая модель: ровно один кабель из перечисленных владеет узлом.
     * Второй кабель должен быть проигнорирован (D4).
     */
    record SingleJoint(String node, List<String> cables) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Optional<String> nodeId = context.world().networkId(context.pos(node));
            if (nodeId.isEmpty()) {
                throw new ScenarioAssertionException(
                        "узел '%s' не имеет сетевого id".formatted(node));
            }

            List<String> owners = new ArrayList<>();
            for (String cable : cables) {
                if (context.world().nodeLinks(context.pos(cable)).contains(nodeId.get())) {
                    owners.add(cable);
                }
            }

            if (owners.size() != 1) {
                throw new ScenarioAssertionException(
                        "узел '%s' должен иметь ровно один кабель, владельцы: %s (id=%s)"
                                .formatted(node, owners, nodeId.get()));
            }
        }

        @Override
        public String describe() {
            return "node " + node + " is jointed to exactly one of " + cables;
        }
    }

    record NoSelfLink(String cable) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            if (context.world().hasSelfLink(context.pos(cable))) {
                throw new ScenarioAssertionException(
                        "кабель '%s' ссылается на самого себя: links=%s nodes=%s"
                                .formatted(cable,
                                        context.world().agentLinks(context.pos(cable)),
                                        context.world().nodeLinks(context.pos(cable))));
            }
        }

        @Override
        public String describe() {
            return "cable " + cable + " has no self link";
        }
    }

    record NoDuplicateLinks(String cable) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            if (context.world().hasDuplicateLinks(context.pos(cable))) {
                throw new ScenarioAssertionException(
                        "кабель '%s' содержит дубли связей: links=%s nodes=%s"
                                .formatted(cable,
                                        context.world().agentLinks(context.pos(cable)),
                                        context.world().nodeLinks(context.pos(cable))));
            }
        }

        @Override
        public String describe() {
            return "cable " + cable + " has no duplicate links";
        }
    }

    record NoDanglingLinks() implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Set<String> existing = new LinkedHashSet<>();
            for (String name : context.placedNames()) {
                context.world().networkId(context.pos(name)).ifPresent(existing::add);
            }

            List<String> dangling = new ArrayList<>();
            for (String cable : context.placedCableNames()) {
                NetworkSnapshot snapshot = context.network(cable);
                for (String id : snapshot.nodeIds()) {
                    if (!existing.contains(id)) dangling.add(cable + " node -> " + id);
                }
                for (String id : snapshot.linkIds()) {
                    if (!existing.contains(id)) dangling.add(cable + " link -> " + id);
                }
            }

            if (!dangling.isEmpty()) {
                throw new ScenarioAssertionException(
                        "висячие связи: " + dangling);
            }
        }

        @Override
        public String describe() {
            return "no dangling links to removed elements";
        }
    }

    record PendingConsumerCount(String generator, int expected) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            int actual = context.world().pendingConsumerCount(context.pos(generator));
            if (actual != expected) {
                throw new ScenarioAssertionException(
                        "генератор '%s': ожидалось заявок %d, осталось %d"
                                .formatted(generator, expected, actual));
            }
        }

        @Override
        public String describe() {
            return "generator " + generator + " has " + expected + " pending consumers";
        }
    }

    record StoredPowerAtLeast(String generator, String consumer, float minimum)
            implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Optional<Float> power = context.world().storedPower(
                    context.pos(generator), context.pos(consumer));
            if (power.isEmpty()) {
                throw new ScenarioAssertionException(
                        "генератор '%s' не хранит заявку потребителя '%s'"
                                .formatted(generator, consumer));
            }
            float value = power.get();
            if (Float.isNaN(value) || Float.isInfinite(value) || !(value >= minimum)) {
                throw new ScenarioAssertionException(
                        "генератор '%s': заявка потребителя '%s' должна быть >= %s, получена %s"
                                .formatted(generator, consumer, minimum, value));
            }
        }

        @Override
        public String describe() {
            return "generator " + generator + " stores consumer " + consumer
                    + " power >= " + minimum;
        }
    }

    record StoredPower(String generator, String consumer, float value, float tolerance)
            implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Optional<Float> power = context.world().storedPower(
                    context.pos(generator), context.pos(consumer));
            if (power.isEmpty()) {
                throw new ScenarioAssertionException(
                        "генератор '%s' не хранит заявку потребителя '%s'"
                                .formatted(generator, consumer));
            }
            float actual = power.get();
            if (Float.isNaN(actual) || Float.isInfinite(actual)
                    || Math.abs(actual - value) > tolerance) {
                throw new ScenarioAssertionException(
                        "генератор '%s': заявка потребителя '%s' ожидалась %s ± %s, получена %s"
                                .formatted(generator, consumer, value, tolerance, actual));
            }
        }

        @Override
        public String describe() {
            return "generator " + generator + " stores consumer " + consumer
                    + " power = " + value + " ± " + tolerance;
        }
    }

    record WarningsContain(List<String> fragments) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            List<String> warnings = context.world().warnings();
            List<String> missing = new ArrayList<>();
            for (String fragment : fragments) {
                boolean found = warnings.stream()
                        .anyMatch(message -> message.toLowerCase().contains(fragment.toLowerCase()));
                if (!found) missing.add(fragment);
            }
            if (!missing.isEmpty()) {
                throw new ScenarioAssertionException(
                        "в WARN-логе нет фрагментов %s; перехвачено: %s"
                                .formatted(missing, warnings));
            }
        }

        @Override
        public String describe() {
            return "warnings contain " + fragments;
        }
    }

    record IdEqualsCaptured(String name) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Optional<String> captured = context.capturedId(name);
            if (captured.isEmpty()) {
                throw new ScenarioAssertionException(
                        "для '%s' не записан исходный id".formatted(name));
            }
            Optional<String> current = context.world().networkId(context.pos(name));
            if (current.isEmpty() || !current.get().equals(captured.get())) {
                throw new ScenarioAssertionException(
                        "элемент '%s': id после reload ожидался %s, получен %s"
                                .formatted(name, captured.get(), current.orElse("<нет>")));
            }
        }

        @Override
        public String describe() {
            return "element " + name + " keeps captured id";
        }
    }

    record IdDiffersFromCaptured(String name) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Optional<String> captured = context.capturedId(name);
            if (captured.isEmpty()) {
                throw new ScenarioAssertionException(
                        "для '%s' не записан исходный id".formatted(name));
            }
            Optional<String> current = context.world().networkId(context.pos(name));
            if (current.isEmpty()) {
                throw new ScenarioAssertionException(
                        "элемент '%s' не имеет id после загрузки".formatted(name));
            }
            if (current.get().equals(captured.get())) {
                throw new ScenarioAssertionException(
                        "элемент '%s': id не изменился после повреждённого NBT (%s)"
                                .formatted(name, current.get()));
            }
        }

        @Override
        public String describe() {
            return "element " + name + " gets a new id after corrupted nbt";
        }
    }

    record Amperage(String name, float value, float tolerance) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Optional<Float> actual = context.world().amperage(context.pos(name));
            if (actual.isEmpty()) {
                throw new ScenarioAssertionException(
                        "элемент '%s' не отдаёт ампераж".formatted(name));
            }
            if (Math.abs(actual.get() - value) > tolerance) {
                throw new ScenarioAssertionException(
                        "элемент '%s': ампераж ожидался %s ± %s, получен %s"
                                .formatted(name, value, tolerance, actual.get()));
            }
        }

        @Override
        public String describe() {
            return "element " + name + " amperage = " + value + " ± " + tolerance;
        }
    }

    record NominalVoltage(String name, float value, float tolerance) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Optional<Float> actual = context.world().nominalVoltage(context.pos(name));
            if (actual.isEmpty()) {
                throw new ScenarioAssertionException(
                        "элемент '%s' не отдаёт номинальное напряжение".formatted(name));
            }
            if (Math.abs(actual.get() - value) > tolerance) {
                throw new ScenarioAssertionException(
                        "элемент '%s': номинальное напряжение ожидалось %s ± %s, получено %s"
                                .formatted(name, value, tolerance, actual.get()));
            }
        }

        @Override
        public String describe() {
            return "element " + name + " nominal voltage = " + value + " ± " + tolerance;
        }
    }

    record CableLoss(String cable, float value, float tolerance) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Optional<Float> actual = context.world().cableLoss(context.pos(cable));
            if (actual.isEmpty()) {
                throw new ScenarioAssertionException("кабель '%s' не отдаёт loss".formatted(cable));
            }
            if (Math.abs(actual.get() - value) > tolerance) {
                throw new ScenarioAssertionException(
                        "кабель '%s': loss ожидался %s ± %s, получен %s"
                                .formatted(cable, value, tolerance, actual.get()));
            }
        }

        @Override
        public String describe() {
            return "cable " + cable + " loss = " + value + " ± " + tolerance;
        }
    }

    record TopologyUnchanged() implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            Map<String, NetworkSnapshot> before = context.capturedTopology();
            if (before.isEmpty()) {
                throw new ScenarioAssertionException("топология до reload не записана");
            }

            List<String> differences = new ArrayList<>();
            for (Map.Entry<String, NetworkSnapshot> entry : before.entrySet()) {
                String cable = entry.getKey();
                NetworkSnapshot oldSnapshot = entry.getValue();
                NetworkSnapshot now = context.world().network(context.pos(cable));

                if (!oldSnapshot.cableId().equals(now.cableId())) {
                    differences.add(cable + " id: " + oldSnapshot.cableId() + " -> " + now.cableId());
                }
                if (!oldSnapshot.nodeIds().equals(now.nodeIds())) {
                    differences.add(cable + " nodes: " + oldSnapshot.nodeIds() + " -> " + now.nodeIds());
                }
                if (!oldSnapshot.linkIds().equals(now.linkIds())) {
                    differences.add(cable + " links: " + oldSnapshot.linkIds() + " -> " + now.linkIds());
                }
            }

            if (!differences.isEmpty()) {
                throw new ScenarioAssertionException(
                        "топология изменилась после reload: " + differences);
            }
        }

        @Override
        public String describe() {
            return "network topology survives reload";
        }
    }

    record CapturedIdsAbsentFromSpace() implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            List<String> stale = new ArrayList<>();
            for (String name : context.placedNames()) {
                Optional<String> id = context.capturedId(name);
                if (id.isEmpty()) continue;
                if (context.world().spaceContains(id.get())) {
                    stale.add(name + "=" + id.get());
                }
            }
            if (!stale.isEmpty()) {
                throw new ScenarioAssertionException(
                        "после выгрузки чанка пространство сети содержит фантомы: " + stale);
            }
        }

        @Override
        public String describe() {
            return "unloaded elements are absent from network space";
        }
    }

    record BlockPresent(String name) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            BlockKind kind = context.kind(name).orElseThrow();
            if (!context.world().hasBlock(context.pos(name), kind)) {
                throw new ScenarioAssertionException(
                        "блок '%s' (%s) отсутствует в %s"
                                .formatted(name, kind, context.pos(name)));
            }
        }

        @Override
        public String describe() {
            return "block " + name + " is present";
        }
    }

    record BlockAbsent(String name) implements ScenarioExpectation {

        @Override
        public void verify(ScenarioContext context) {
            BlockKind kind = context.kind(name).orElseThrow();
            if (context.world().hasBlock(context.pos(name), kind)) {
                throw new ScenarioAssertionException(
                        "блок '%s' (%s) всё ещё стоит в %s"
                                .formatted(name, kind, context.pos(name)));
            }
        }

        @Override
        public String describe() {
            return "block " + name + " is absent";
        }
    }
}

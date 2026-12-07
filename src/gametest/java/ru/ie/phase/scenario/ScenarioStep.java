package ru.ie.phase.scenario;

/**
 * Один шаг сценария.
 */
public interface ScenarioStep {

    void apply(ScenarioContext context);

    String describe();

    record Place(ScenarioPos pos, BlockKind kind) implements ScenarioStep {

        @Override
        public void apply(ScenarioContext context) {
            context.world().place(pos, kind);
            context.markPlaced(pos);
        }

        @Override
        public String describe() {
            return "place " + kind + " at " + pos;
        }
    }

    record Remove(ScenarioPos pos) implements ScenarioStep {

        @Override
        public void apply(ScenarioContext context) {
            context.world().remove(pos);
            context.markRemoved(pos);
        }

        @Override
        public String describe() {
            return "remove block at " + pos;
        }
    }

    /**
     * Пауза в тиках. Исполняется раннером через {@link TestWorld#afterTicks}.
     */
    record Settle(int ticks) implements ScenarioStep {

        public Settle {
            if (ticks < 0) throw new IllegalArgumentException("тики не могут быть отрицательными");
        }

        @Override
        public void apply(ScenarioContext context) {
            throw new IllegalStateException("Settle исполняется раннером, а не напрямую");
        }

        @Override
        public String describe() {
            return "settle " + ticks + " ticks";
        }
    }

    /**
     * Соединить два реальных порта через адаптер мира.
     * Направление вычисляется по позициям; для несоседних портов
     * используется свободное направление UP.
     */
    record Connect(ScenarioPos from, ScenarioPos to) implements ScenarioStep {

        @Override
        public void apply(ScenarioContext context) {
            context.world().connect(from, to);
            context.invalidate();
        }

        @Override
        public String describe() {
            return "connect " + from + " -> " + to;
        }
    }

    record ConnectSelf(ScenarioPos cable) implements ScenarioStep {

        @Override
        public void apply(ScenarioContext context) {
            context.world().connectSelf(cable);
            context.invalidate();
        }

        @Override
        public String describe() {
            return "connect " + cable + " to itself";
        }
    }

    record InjectAmperage(ScenarioPos pos, float value) implements ScenarioStep {

        @Override
        public void apply(ScenarioContext context) {
            context.world().injectAmperage(pos, value);
            context.invalidate();
        }

        @Override
        public String describe() {
            return "inject amperage " + value + " at " + pos;
        }
    }

    record ForceConsumerPower(ScenarioPos generator, ScenarioPos consumer, float power)
            implements ScenarioStep {

        @Override
        public void apply(ScenarioContext context) {
            context.world().forceConsumerPower(generator, consumer, power);
            context.invalidate();
        }

        @Override
        public String describe() {
            return "force consumer " + consumer + " power " + power
                    + " on generator " + generator;
        }
    }

    record Recalculate(ScenarioPos consumer) implements ScenarioStep {

        @Override
        public void apply(ScenarioContext context) {
            context.world().recalculate(consumer);
            context.invalidate();
        }

        @Override
        public String describe() {
            return "recalculate consumer " + consumer;
        }
    }

    record Reload(boolean reverse) implements ScenarioStep {

        @Override
        public void apply(ScenarioContext context) {
            context.world().reload(context.placedPositions(), reverse);
            context.invalidate();
        }

        @Override
        public String describe() {
            return "reload network (reverse=" + reverse + ")";
        }
    }

    record UnloadChunks() implements ScenarioStep {

        @Override
        public void apply(ScenarioContext context) {
            context.world().unloadChunks(context.placedPositions());
            context.invalidate();
        }

        @Override
        public String describe() {
            return "unload chunks of placed network";
        }
    }

    record RepeatOnLoad(ScenarioPos pos) implements ScenarioStep {

        @Override
        public void apply(ScenarioContext context) {
            context.world().repeatOnLoad(pos);
            context.invalidate();
        }

        @Override
        public String describe() {
            return "repeat onLoad at " + pos;
        }
    }

    /**
     * Немедленная проверка в середине сценария.
     * В отличие от expectations, исполняется в точке шага.
     */
    record Check(ScenarioExpectation expectation) implements ScenarioStep {

        @Override
        public void apply(ScenarioContext context) {
            context.invalidate();
            expectation.verify(context);
        }

        @Override
        public String describe() {
            return "check " + expectation.describe();
        }
    }

    record RoundTripNbt(ScenarioPos pos) implements ScenarioStep {

        @Override
        public void apply(ScenarioContext context) {
            context.world().roundTripNbt(pos);
            context.invalidate();
        }

        @Override
        public String describe() {
            return "save/load nbt at " + pos;
        }
    }

    record CorruptNbt(ScenarioPos pos) implements ScenarioStep {

        @Override
        public void apply(ScenarioContext context) {
            context.world().corruptNbt(pos);
            context.invalidate();
        }

        @Override
        public String describe() {
            return "load corrupted nbt at " + pos;
        }
    }

    record CaptureIds() implements ScenarioStep {

        @Override
        public void apply(ScenarioContext context) {
            context.captureIds();
        }

        @Override
        public String describe() {
            return "capture element ids";
        }
    }

    record CaptureTopology() implements ScenarioStep {

        @Override
        public void apply(ScenarioContext context) {
            context.captureTopology();
        }

        @Override
        public String describe() {
            return "capture network topology";
        }
    }
}

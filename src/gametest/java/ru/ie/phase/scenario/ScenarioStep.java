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
            context.invalidate();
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
            context.invalidate();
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
}

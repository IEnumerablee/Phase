package ru.ie.phase.unit;

import ru.ie.phase.foundation.net.electrical.NetConsumer;

import java.util.UUID;

/**
 * Потребитель с фиксированной нагрузкой.
 * Хранит фактическое напряжение, которое ему выставило пространство.
 */
public class FakeConsumer extends FakeNetNode implements NetConsumer {

    private final float amperage;
    private final float nominalVoltage;

    private float realVoltage = 0f;

    public FakeConsumer(UUID id, float nominalVoltage, float amperage) {
        super(id);
        this.nominalVoltage = nominalVoltage;
        this.amperage = amperage;
    }

    @Override
    public void updateVoltage(float voltage) {
        realVoltage = voltage;
    }

    @Override
    public float getAmperage() {
        return amperage;
    }

    @Override
    public float getVoltage() {
        return nominalVoltage;
    }

    public float realVoltage() {
        return realVoltage;
    }
}

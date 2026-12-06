package ru.ie.phase.unit;

import ru.ie.phase.foundation.net.NetElement;
import ru.ie.phase.foundation.net.electrical.ElectricalNetSpace;
import ru.ie.phase.foundation.net.electrical.NetGenerator;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Генератор без Minecraft.
 * Повторяет поведение AbstractGenerator: копит заявки, считает падение
 * напряжения при перегрузке и просит пространство обновить потребителя.
 */
@NetElement(netTypeId = "electrical")
public class FakeGenerator implements NetGenerator {

    private final UUID id;
    private final float nominalVoltage;
    private final float amperage;

    private final Map<UUID, Float> statements = new LinkedHashMap<>();

    private ElectricalNetSpace space;
    private float drop = 0f;

    public FakeGenerator(UUID id, float nominalVoltage, float amperage) {
        this.id = id;
        this.nominalVoltage = nominalVoltage;
        this.amperage = amperage;
    }

    public void attach(ElectricalNetSpace space) {
        this.space = space;
    }

    @Override
    public void updatePowerStatement() {
        drop = 0f;

        float usedPower = 0f;
        for (float power : statements.values()) usedPower += power;

        float capacity = nominalVoltage * amperage;
        if (amperage > 0f && usedPower > capacity) {
            drop = (usedPower - capacity) / amperage;
        }

        if (space != null) {
            for (UUID consumerId : statements.keySet()) {
                space.updateConsumerVoltage(consumerId);
            }
        }
    }

    @Override
    public void removeConsumer(UUID consumerId) {
        statements.remove(consumerId);
        updatePowerStatement();
    }

    @Override
    public void updateConsumer(UUID consumerId, float power) {
        statements.put(consumerId, power);
        updatePowerStatement();
    }

    @Override
    public void flushConsumers() {
        statements.clear();
        updatePowerStatement();
    }

    @Override
    public float getNominalVoltage() {
        return nominalVoltage;
    }

    @Override
    public float getAmperage() {
        return amperage;
    }

    @Override
    public float getVoltage() {
        return nominalVoltage - drop;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public float drop() {
        return drop;
    }

    public Map<UUID, Float> statements() {
        return statements;
    }
}

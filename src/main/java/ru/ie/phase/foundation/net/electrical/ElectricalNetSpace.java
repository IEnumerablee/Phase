package ru.ie.phase.foundation.net.electrical;

import ru.ie.phase.foundation.net.AbstractNetSpace;

import java.util.UUID;

public class ElectricalNetSpace extends AbstractNetSpace<CableAgent> {

    // TODO(T-001-math): перенести расчёт мощности из master.
    public void updatePowerStatement(UUID consumerId) {
    }

    // TODO(T-001-math): перенести обновление напряжения потребителя из master.
    public void updateConsumerVoltage(UUID consumerId) {
    }

    // TODO(T-001-math): перенести обновление напряжения потребителя из master.
    public void updateConsumerVoltage(NetConsumer consumer, CableAgent cable) {
    }

    // TODO(T-001-math): перенести расчёт напряжения кабеля из master.
    public float getCableVoltage(UUID cableId) {
        return 0f;
    }
}

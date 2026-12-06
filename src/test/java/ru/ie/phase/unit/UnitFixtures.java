package ru.ie.phase.unit;

import ru.ie.phase.foundation.net.electrical.ElectricalNetSpace;

import java.util.UUID;

/**
 * Фиксированные идентификаторы для unit-тестов.
 * UUID не случайные: тест не зависит от порядка и повторов.
 */
public final class UnitFixtures {

    public static final UUID GENERATOR_A = uuid(1);
    public static final UUID GENERATOR_B = uuid(2);
    public static final UUID CONSUMER = uuid(3);

    public static final UUID CABLE_A = uuid(11);
    public static final UUID CABLE_B = uuid(12);
    public static final UUID CABLE_C = uuid(13);
    public static final UUID CABLE_D = uuid(14);
    public static final UUID CABLE_E = uuid(15);

    public static final UUID UNKNOWN_NODE = uuid(90);
    public static final UUID UNKNOWN_AGENT = uuid(91);

    private UnitFixtures() {
    }

    public static ElectricalNetSpace newSpace() {
        return new ElectricalNetSpace();
    }

    private static UUID uuid(long leastSignificantBits) {
        return new UUID(0L, leastSignificantBits);
    }
}

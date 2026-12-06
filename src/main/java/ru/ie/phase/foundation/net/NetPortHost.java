package ru.ie.phase.foundation.net;

/**
 * Хост портов составного устройства.
 * Простое устройство возвращает себя как {@link NetPort}.
 * Если порта по направлению нет, возвращается {@code null}.
 */
public interface NetPortHost {

    NetPort getPort(ConnectDirection direction);
}

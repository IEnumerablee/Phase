package ru.ie.phase.scenario;

/**
 * Проверка сценария не выполнена.
 */
public class ScenarioAssertionException extends RuntimeException {

    public ScenarioAssertionException(String message) {
        super(message);
    }
}

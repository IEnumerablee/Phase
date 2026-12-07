package ru.ie.phase.scenario;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Результат исполнения сценария.
 * Сценарий может завершиться позже, после отложенных тиков,
 * поэтому объект обновляется раннером.
 */
public final class ScenarioResult {

    public enum Status {
        RUNNING,
        PASSED,
        FAILED
    }

    private final String name;
    private Status status = Status.RUNNING;
    private final List<String> failures = new ArrayList<>();
    private Path artifacts;

    ScenarioResult(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    public Status status() {
        return status;
    }

    public List<String> failures() {
        return List.copyOf(failures);
    }

    public Path artifacts() {
        return artifacts;
    }

    void addFailure(String message) {
        failures.add(message);
        status = Status.FAILED;
    }

    void passed() {
        status = Status.PASSED;
    }

    void failed(Path artifacts) {
        this.artifacts = artifacts;
        status = Status.FAILED;
    }

    public String summary() {
        StringBuilder out = new StringBuilder();
        out.append("scenario '").append(name).append("': ").append(status).append('\n');
        failures.forEach(failure -> out.append(failure).append('\n'));
        if (artifacts != null) {
            out.append("artifacts: ").append(artifacts).append('\n');
        }
        return out.toString();
    }
}

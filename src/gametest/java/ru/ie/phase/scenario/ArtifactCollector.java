package ru.ie.phase.scenario;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * Сбор артефактов ошибки в {@code build/test-artifacts/<scenario>/}.
 * Успешный сценарий артефактов не оставляет.
 */
public final class ArtifactCollector {

    private static final String DEFAULT_DIRECTORY = "build/test-artifacts";
    private static final String DIRECTORY_PROPERTY = "phase.artifacts.dir";

    private ArtifactCollector() {
    }

    public static Path write(Scenario scenario, ScenarioContext context, ScenarioResult result) {
        Path directory = directory(scenario.name());
        try {
            NetworkDump dump = NetworkDump.capture(scenario, context);

            write(directory.resolve("scenario.txt"), scenarioText(scenario, dump));
            write(directory.resolve("network.txt"), dump.toText());
            write(directory.resolve("result.txt"), result.summary());
            return directory;
        } catch (IOException error) {
            System.err.println("Phase: не удалось записать артефакты сценария '"
                    + scenario.name() + "': " + error);
            return null;
        }
    }

    public static Path directory(String scenarioName) {
        String root = System.getProperty(DIRECTORY_PROPERTY, DEFAULT_DIRECTORY);
        return Path.of(root, sanitize(scenarioName));
    }

    /**
     * Удалить артефакты прошлого падения: успешный сценарий их не оставляет.
     */
    public static void clear(String scenarioName) {
        Path directory = directory(scenarioName);
        if (!Files.exists(directory)) return;

        try (Stream<Path> paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException error) {
                    System.err.println("Phase: не удалось удалить артефакт " + path + ": " + error);
                }
            });
        } catch (IOException error) {
            System.err.println("Phase: не удалось очистить артефакты '" + scenarioName + "': " + error);
        }
    }

    private static String scenarioText(Scenario scenario, NetworkDump dump) {
        return "name: " + scenario.name() + "\n"
                + "tags: " + scenario.tags() + "\n"
                + "steps:\n" + scenario.describeSteps()
                + "\n" + dump.toText();
    }

    private static void write(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private static String sanitize(String name) {
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}

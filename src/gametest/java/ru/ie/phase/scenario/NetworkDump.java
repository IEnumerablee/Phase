package ru.ie.phase.scenario;

import java.util.ArrayList;
import java.util.List;

/**
 * Текстовый снимок сетей сценария для артефактов ошибки.
 */
public final class NetworkDump {

    private final String scenarioName;
    private final List<NetworkSnapshot> snapshots;
    private final String worldDescription;

    private NetworkDump(String scenarioName, List<NetworkSnapshot> snapshots, String worldDescription) {
        this.scenarioName = scenarioName;
        this.snapshots = List.copyOf(snapshots);
        this.worldDescription = worldDescription == null ? "" : worldDescription;
    }

    public static NetworkDump capture(Scenario scenario, ScenarioContext context) {
        List<NetworkSnapshot> snapshots = new ArrayList<>();

        for (String name : context.cableNames()) {
            ScenarioPos pos = context.pos(name);
            try {
                snapshots.add(context.world().network(pos));
            } catch (RuntimeException error) {
                snapshots.add(NetworkSnapshot.empty(
                        "",
                        "не удалось снять снимок '" + name + "' в " + pos + ": " + error));
            }
        }

        return new NetworkDump(scenario.name(), snapshots, context.world().describe());
    }

    public String toText() {
        StringBuilder out = new StringBuilder();
        out.append("scenario: ").append(scenarioName).append('\n');
        out.append("world: ").append(worldDescription).append('\n');
        out.append("networks: ").append(snapshots.size()).append('\n');
        for (int i = 0; i < snapshots.size(); i++) {
            out.append("\n--- network #").append(i + 1).append(" ---\n");
            out.append(snapshots.get(i).toText());
        }
        return out.toString();
    }
}

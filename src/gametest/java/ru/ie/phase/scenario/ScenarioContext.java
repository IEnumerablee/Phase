package ru.ie.phase.scenario;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Состояние исполнения одного сценария: мир, именованные позиции и
 * закэшированные снимки сети.
 */
public final class ScenarioContext {

    private final TestWorld world;
    private final Map<String, ScenarioPos> positions;
    private final Map<String, BlockKind> kinds;
    private final Map<String, NetworkSnapshot> snapshots = new LinkedHashMap<>();

    ScenarioContext(TestWorld world, Map<String, ScenarioPos> positions, Map<String, BlockKind> kinds) {
        this.world = world;
        this.positions = new LinkedHashMap<>(positions);
        this.kinds = new LinkedHashMap<>(kinds);
    }

    public TestWorld world() {
        return world;
    }

    public ScenarioPos pos(String name) {
        ScenarioPos pos = positions.get(name);
        if (pos == null) {
            throw new ScenarioAssertionException("неизвестная позиция сценария: " + name);
        }
        return pos;
    }

    public Optional<BlockKind> kind(String name) {
        return Optional.ofNullable(kinds.get(name));
    }

    public Collection<String> names() {
        return List.copyOf(positions.keySet());
    }

    public Collection<String> cableNames() {
        List<String> result = new ArrayList<>();
        kinds.forEach((name, kind) -> {
            if (kind.isCable()) result.add(name);
        });
        return result;
    }

    /**
     * Снимок сети кабеля по имени позиции. Кэш сбрасывается после шага.
     */
    public NetworkSnapshot network(String cableName) {
        NetworkSnapshot cached = snapshots.get(cableName);
        if (cached != null) return cached;

        NetworkSnapshot snapshot = world.network(pos(cableName));
        snapshots.put(cableName, snapshot);
        return snapshot;
    }

    public void invalidate() {
        snapshots.clear();
    }
}

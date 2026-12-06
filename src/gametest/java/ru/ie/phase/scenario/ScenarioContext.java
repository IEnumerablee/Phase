package ru.ie.phase.scenario;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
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

    /** Позиции, которые сейчас стоят в мире, в порядке размещения. */
    private final LinkedHashSet<ScenarioPos> placed = new LinkedHashSet<>();

    private final Map<String, NetworkSnapshot> snapshots = new LinkedHashMap<>();
    private final Map<String, String> capturedIds = new LinkedHashMap<>();
    private final Map<String, NetworkSnapshot> capturedTopology = new LinkedHashMap<>();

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

    public void markPlaced(ScenarioPos pos) {
        placed.add(pos);
        invalidate();
    }

    public void markRemoved(ScenarioPos pos) {
        placed.remove(pos);
        invalidate();
    }

    public List<ScenarioPos> placedPositions() {
        return List.copyOf(placed);
    }

    public List<String> placedNames() {
        List<String> result = new ArrayList<>();
        for (String name : positions.keySet()) {
            if (placed.contains(positions.get(name))) result.add(name);
        }
        return result;
    }

    public List<String> placedCableNames() {
        List<String> result = new ArrayList<>();
        for (String name : placedNames()) {
            if (kinds.get(name).isCable()) result.add(name);
        }
        return result;
    }

    /**
     * Запомнить id всех размещённых элементов.
     */
    public void captureIds() {
        capturedIds.clear();
        for (String name : placedNames()) {
            world.networkId(pos(name)).ifPresent(id -> capturedIds.put(name, id));
        }
    }

    public Optional<String> capturedId(String name) {
        return Optional.ofNullable(capturedIds.get(name));
    }

    /**
     * id элемента: текущий, а если элемент удалён — последний запомненный.
     */
    public Optional<String> resolveId(String name) {
        Optional<String> current = world.networkId(pos(name));
        if (current.isPresent()) return current;
        return capturedId(name);
    }

    public void captureTopology() {
        capturedTopology.clear();
        for (String cable : placedCableNames()) {
            capturedTopology.put(cable, world.network(pos(cable)));
        }
    }

    public Map<String, NetworkSnapshot> capturedTopology() {
        return Collections.unmodifiableMap(capturedTopology);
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

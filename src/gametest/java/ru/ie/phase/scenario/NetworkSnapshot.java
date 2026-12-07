package ru.ie.phase.scenario;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Снимок состояния кабеля и его сети.
 * Чистые данные, без типов Minecraft.
 */
public record NetworkSnapshot(
        String cableId,
        Set<String> nodeIds,
        Set<String> linkIds,
        Map<String, Float> lossmap,
        float cableVoltage,
        String description) {

    public NetworkSnapshot {
        nodeIds = Collections.unmodifiableSet(new LinkedHashSet<>(nodeIds));
        linkIds = Collections.unmodifiableSet(new LinkedHashSet<>(linkIds));
        lossmap = Collections.unmodifiableMap(new LinkedHashMap<>(lossmap));
    }

    public int nodeCount() {
        return nodeIds.size();
    }

    public int linkCount() {
        return linkIds.size();
    }

    public boolean hasLossmap() {
        return !lossmap.isEmpty();
    }

    public boolean hasNaN() {
        if (Float.isNaN(cableVoltage) || Float.isInfinite(cableVoltage)) return true;
        for (Float loss : lossmap.values()) {
            if (loss == null || Float.isNaN(loss) || Float.isInfinite(loss)) return true;
        }
        return false;
    }

    public String toText() {
        StringBuilder out = new StringBuilder();
        out.append("cable: ").append(cableId).append('\n');
        out.append("nodes: ").append(nodeCount()).append(" ").append(nodeIds).append('\n');
        out.append("links: ").append(linkCount()).append(" ").append(linkIds).append('\n');
        out.append("cableVoltage: ").append(cableVoltage).append('\n');
        out.append("lossmap:\n");
        Map<String, Float> sorted = new LinkedHashMap<>();
        lossmap.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> sorted.put(entry.getKey(), entry.getValue()));
        sorted.forEach((id, loss) -> out.append("  ").append(id).append(" = ").append(loss).append('\n'));
        out.append("description: ").append(description).append('\n');
        return out.toString();
    }

    public static NetworkSnapshot empty(String cableId, String description) {
        return new NetworkSnapshot(
                cableId == null ? "" : cableId,
                new LinkedHashSet<>(),
                new LinkedHashSet<>(),
                new LinkedHashMap<>(),
                0f,
                description == null ? "" : description);
    }
}

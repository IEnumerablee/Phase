package ru.ie.phase.foundation.net;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Реестр пространств сети.
 * Ключ — измерение и тип сети.
 * Ядро не знает Minecraft: измерение передаётся строкой.
 */
public class NetRegistry {

    private final Map<SpaceKey, AbstractNetSpace<?>> spaces = new HashMap<>();

    @SuppressWarnings("unchecked")
    public <S extends AbstractNetSpace<?>> S getOrCreate(String dimensionId, String typeId, Supplier<S> factory){
        return (S) spaces.computeIfAbsent(new SpaceKey(dimensionId, typeId), key -> factory.get());
    }

    public AbstractNetSpace<?> get(String dimensionId, String typeId){
        return spaces.get(new SpaceKey(dimensionId, typeId));
    }

    public void clear(){
        spaces.clear();
    }

    private record SpaceKey(String dimensionId, String typeId) {
    }
}

package ru.ie.phase;

import com.mojang.logging.LogUtils;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import ru.ie.phase.declaration.BlockEntities;
import ru.ie.phase.declaration.Blocks;
import ru.ie.phase.foundation.data.PhaseRegistrate;
import ru.ie.phase.foundation.net.NetRegistry;
import ru.ie.phase.foundation.net.electrical.ElectricalNetSpace;

@Mod(Phase.MODID)
public class Phase {

    public static final String MODID = "phase";

    public static final Logger LOGGER = LogUtils.getLogger();
    public static final PhaseRegistrate REGISTRATE = PhaseRegistrate.create(MODID);

    public static final NetRegistry NET_REGISTRY = new NetRegistry();

    private static final String ELECTRICAL = "electrical";

    // NeoForge 1.21.1: the mod event bus is injected into the @Mod constructor.
    // FMLJavaModLoadingContext is gone.
    public Phase(IEventBus modEventBus) {
        init(modEventBus);
    }

    private void init(IEventBus modEventBus)
    {
        REGISTRATE.registerEventListeners(modEventBus);

        Blocks.register();
        BlockEntities.register();
    }

    // TODO(M4): the cable geometry loader is client-only. Register it from a
    // separate Dist.CLIENT @EventBusSubscriber using
    // ModelEvent.RegisterGeometryLoaders and CableModelLoader.LOADER
    // (CableBuilder.CABLE_LOADER). Keep the common Phase class free of
    // net.minecraft.client / net.neoforged.neoforge.client imports so the
    // dedicated server never classloads client-only types.

    /**
     * Электрическое пространство сети для измерения уровня.
     * Экземпляр создаётся лениво и живёт в реестре.
     */
    public static ElectricalNetSpace electrical(Level level){
        String dimensionId = level.dimension().location().toString();
        return NET_REGISTRY.getOrCreate(dimensionId, ELECTRICAL, ElectricalNetSpace::new);
    }

    /**
     * Электрическое пространство, если оно уже создано.
     * Не создаёт новое: используется при выгрузке чанка/остановке сервера,
     * чтобы не resurrect-ить реестр.
     */
    public static ElectricalNetSpace electricalIfPresent(Level level){
        String dimensionId = level.dimension().location().toString();
        if(NET_REGISTRY.get(dimensionId, ELECTRICAL) instanceof ElectricalNetSpace space)
            return space;
        return null;
    }

}

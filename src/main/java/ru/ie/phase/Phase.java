package ru.ie.phase;

import com.mojang.logging.LogUtils;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import ru.ie.phase.content.blocks.cable.CableModelLoader;
import ru.ie.phase.declaration.BlockEntities;
import ru.ie.phase.declaration.Blocks;
import ru.ie.phase.foundation.data.PhaseRegistrate;
import ru.ie.phase.foundation.net.NetRegistry;
import ru.ie.phase.foundation.net.electrical.ElectricalNetSpace;

@Mod("phase")
@Mod.EventBusSubscriber(modid = Phase.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Phase {

    public static final String MODID = "phase";

    public static final Logger LOGGER = LogUtils.getLogger();
    public static final PhaseRegistrate REGISTRATE = PhaseRegistrate.create(MODID);

    public static final NetRegistry NET_REGISTRY = new NetRegistry();

    private static final String ELECTRICAL = "electrical";

    public Phase() {
        init();
    }

    private void init()
    {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        REGISTRATE.registerEventListeners(modEventBus);

        Blocks.register();
        BlockEntities.register();
    }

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

    @SubscribeEvent
    public static void onRegisterModels(ModelRegistryEvent event) {
        ModelLoaderRegistry.registerLoader(CableModelLoader.LOADER, new CableModelLoader());
    }

}

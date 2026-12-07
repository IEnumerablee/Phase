package ru.ie.phase.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import ru.ie.phase.Phase;
import ru.ie.phase.content.blocks.cable.CableModelLoader;

/**
 * Client-only event wiring.
 *
 * <p>Kept out of the common {@link Phase} class so a dedicated server never
 * classloads client-only model types. In NeoForge 1.21.1 the event bus is
 * selected from the event type ({@code ModelEvent} is a mod-bus event), so the
 * annotation only needs the physical side filter.
 */
@EventBusSubscriber(modid = Phase.MODID, value = Dist.CLIENT)
public final class PhaseClient {

    private PhaseClient() {
    }

    @SubscribeEvent
    public static void registerGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register(CableModelLoader.LOADER, new CableModelLoader());
    }

}

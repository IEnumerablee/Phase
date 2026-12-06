package ru.ie.phase;

import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Адаптер жизненного цикла сервера.
 *
 * <p>Ядро ({@code foundation.net}) не знает Minecraft, поэтому очистка
 * {@link Phase#NET_REGISTRY} живёт здесь. {@link ServerStoppedEvent} выбран
 * вместо {@code ServerStoppingEvent}: он приходит после выгрузки миров, когда
 * чанк-хуки уже отработали, и гарантированно не оставляет ссылок на сущности
 * старого мира.</p>
 */
@Mod.EventBusSubscriber(modid = Phase.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ServerEvents {

    private ServerEvents() {
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        Phase.NET_REGISTRY.clear();
        Phase.LOGGER.debug("NET_REGISTRY cleared on server stop");
    }
}

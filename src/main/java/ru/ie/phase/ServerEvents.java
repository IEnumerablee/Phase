package ru.ie.phase;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Адаптер жизненного цикла сервера.
 *
 * <p>Ядро ({@code foundation.net}) не знает Minecraft, поэтому очистка
 * {@link Phase#NET_REGISTRY} живёт здесь. {@link ServerStoppedEvent} выбран
 * вместо {@code ServerStoppingEvent}: он приходит после выгрузки миров, когда
 * чанк-хуки уже отработали, и гарантированно не оставляет ссылок на сущности
 * старого мира.</p>
 */
@EventBusSubscriber(modid = Phase.MODID)
public final class ServerEvents {

    private ServerEvents() {
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        Phase.NET_REGISTRY.clear();
        Phase.LOGGER.debug("NET_REGISTRY cleared on server stop");
    }
}

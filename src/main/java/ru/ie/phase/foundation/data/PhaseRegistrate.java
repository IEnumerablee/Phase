package ru.ie.phase.foundation.data;

import com.tterrag.registrate.AbstractRegistrate;
import com.tterrag.registrate.builders.BlockBuilder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import org.jetbrains.annotations.NotNull;
import ru.ie.phase.content.blocks.cable.Cable;

public class PhaseRegistrate extends AbstractRegistrate<PhaseRegistrate> {

    protected PhaseRegistrate(String modid) {
        super(modid);
    }

    public static PhaseRegistrate create(String modid){
        return new PhaseRegistrate(modid);
    }

    @NotNull
    public PhaseRegistrate registerEventListeners(@NotNull IEventBus bus) {
        return super.registerEventListeners(bus);
    }

    public CableBuilder<PhaseRegistrate> cable(String name, String resourceId, MapColor mapColor, float loss) {
        return this.cable(this.self(), name, resourceId, mapColor, loss);
    }

    @SuppressWarnings("unchecked")
    public <P> CableBuilder<P> cable(P parent, String name, String resourceId, MapColor mapColor, float loss) {
        return (CableBuilder<P>) this.<Block, Cable, P, BlockBuilder<Cable, P>>entry(name,
                (callback) -> CableBuilder.create(this, parent, name, callback, mapColor, loss, resourceId));
    }
}

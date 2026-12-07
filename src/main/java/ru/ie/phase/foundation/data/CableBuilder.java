package ru.ie.phase.foundation.data;

import com.tterrag.registrate.AbstractRegistrate;
import com.tterrag.registrate.builders.BlockBuilder;
import com.tterrag.registrate.builders.BuilderCallback;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.CustomLoaderBuilder;
import org.jetbrains.annotations.NotNull;
import ru.ie.phase.Phase;
import ru.ie.phase.content.blocks.cable.Cable;
import ru.ie.phase.content.blocks.cable.CableTextureRegistry;

public class CableBuilder<P> extends BlockBuilder<Cable, P> {

    /**
     * ID of the custom cable geometry loader. The client-side loader (M4,
     * CableModelLoader) must register under exactly this id.
     */
    public static final ResourceLocation CABLE_LOADER = ResourceLocation.fromNamespaceAndPath(Phase.MODID, "cableloader");

    private String resourceId;

    private CableBuilder(AbstractRegistrate<?> owner, P parent, String name, BuilderCallback callback, NonNullSupplier<BlockBehaviour.Properties> initialProperties, Factory factory) {
        super(owner, parent, name, callback, factory, initialProperties);
    }


    public static <P> CableBuilder<P> create(AbstractRegistrate<?> owner, P parent, String name, BuilderCallback callback, MapColor mapColor, float loss, String resourceId) {
        // 1.18.2 used Material.METAL. 1.21.1 has no block Material, so the
        // metal parity (hardness, tool, sound, map colour) is restored by hand.
        CableBuilder<P> builder = new CableBuilder<>(owner, parent, name, callback,
                () -> BlockBehaviour.Properties.of()
                        .mapColor(mapColor)
                        .strength(5.0F, 6.0F)
                        .requiresCorrectToolForDrops()
                        .sound(SoundType.METAL),
                new Factory(loss));
        builder.resourceId = resourceId;
        return builder;
    }

    @NotNull
    @Override
    public CableBuilder<P> simpleItem() {
        item().defaultModel().register();
        return this;
    }

    @NotNull
    @Override
    public BlockEntry<Cable> register() {
        BlockEntry<Cable> entry = super.register();

        onRegister(cable -> CableTextureRegistry.register(cable, resourceId));

        return entry;
    }

    // Datagen seam: the cable model is produced by a custom geometry loader.
    // The loader itself is client-only and lives in M4; the literal id here
    // keeps this registration/common class free of a client class reference.
    //
    // A cable block has six directional NeighborType properties, i.e. 3^6 =
    // 729 block states. That is intentional: CableDynamicModel reads NORTH/
    // SOUTH/... itself and builds the geometry, so the blockstate only needs a
    // single default variant (the empty variant key) that matches every state.
    // Do not expand this into one variant/multipart per state: it would add
    // thousands of entries and still point at the same dynamic model.
    public CableBuilder<P> model(){

        blockstate((context, provider) ->{

            BlockModelBuilder cableModel = provider.models().getBuilder("%s_cable".formatted(getName()))
                    .parent(provider.models().getExistingFile(provider.mcLoc("cube")))
                    // NeoForge 1.21.1 has no IUnbakedGeometry#getTextures, so the
                    // sprites used by CableDynamicModel only reach the block atlas
                    // because they are declared here in the model JSON.
                    .texture("side", provider.modLoc("block/cable/%s/side".formatted(resourceId)))
                    .texture("end", provider.modLoc("block/cable/%s/end".formatted(resourceId)))
                    .texture("base", provider.modLoc("block/cable/base"))
                    .texture("connector", provider.modLoc("block/cable/connector"))
                    .texture("particle", provider.modLoc("block/cable/%s/end".formatted(resourceId)))
                    .customLoader((blockModelBuilder, helper) ->
                            new CustomLoaderBuilder<BlockModelBuilder>(CABLE_LOADER, blockModelBuilder, helper, false) { })
                    .end();

            provider.simpleBlock(context.get(), cableModel);

        });

        return this;
    }

    private static class Factory implements NonNullFunction<BlockBehaviour.Properties, Cable>
    {
        final float loss;

        Factory(float loss){
            this.loss = loss;
        }

        @NotNull
        @Override
        public Cable apply(@NotNull BlockBehaviour.Properties properties) {
            return new Cable(properties, loss);
        }
    }

}

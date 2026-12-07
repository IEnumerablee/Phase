package ru.ie.phase.content.blocks.cable;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import ru.ie.phase.foundation.data.CableBuilder;

import java.util.function.Function;

/**
 * Client-only geometry loader for the cable block model.
 *
 * <p>The loader id is shared with the datagen side via
 * {@link CableBuilder#CABLE_LOADER} so the generated JSON loader name and the
 * registered loader cannot drift apart.
 *
 * <p>NeoForge 1.21.1 removed {@code IUnbakedGeometry#getTextures}: the block
 * atlas is driven by the {@code textures} block of the model JSON, not by the
 * geometry loader. The datagen side must therefore declare the cable sprites
 * (see the model JSON produced by {@link CableBuilder#model()}); the dynamic
 * model only resolves them from the already-stitched atlas.
 */
public class CableModelLoader implements IGeometryLoader<CableModelLoader.GeneratorModelGeometry> {

    public static final ResourceLocation LOADER = CableBuilder.CABLE_LOADER;

    @Override
    public GeneratorModelGeometry read(JsonObject jsonObject, JsonDeserializationContext deserializationContext) {
        return new GeneratorModelGeometry();
    }

    public static class GeneratorModelGeometry implements IUnbakedGeometry<GeneratorModelGeometry>
    {

        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker modelBaker, Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState, ItemOverrides itemOverrides) {
            return new CableDynamicModel(modelState, spriteGetter, itemOverrides, context.getTransforms());
        }

    }
}

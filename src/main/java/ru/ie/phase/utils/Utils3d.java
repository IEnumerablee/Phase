package ru.ie.phase.utils;

import com.mojang.math.Transformation;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

public class Utils3d {

    private static void putVertex(QuadBakingVertexConsumer builder, Vector3f normal, Vector4f vector, float u, float v, TextureAtlasSprite sprite)
    {
        builder.addVertex((float) vector.x, (float) vector.y, (float) vector.z)
                .setColor(255, 255, 255, 255)
                .setUv(sprite.getU(u), sprite.getV(v))
                .setUv2(0, 0)
                .setNormal(normal.x(), normal.y(), normal.z());
    }

    public static BakedQuad createQuad(Vector3f v1, Vector3f v2, Vector3f v3, Vector3f v4,
                                       Transformation rotation, TextureAtlasSprite sprite,
                                       boolean swapUV)
    {
        Vector3f normal = new Vector3f(v3).sub(v2);
        Vector3f temp = new Vector3f(v1).sub(v2);
        normal.cross(temp);
        normal.normalize();

        rotation = rotation.blockCenterToCorner();
        rotation.transformNormal(normal);

        Vector4f vv1 = new Vector4f(v1, 1.0f); rotation.transformPosition(vv1);
        Vector4f vv2 = new Vector4f(v2, 1.0f); rotation.transformPosition(vv2);
        Vector4f vv3 = new Vector4f(v3, 1.0f); rotation.transformPosition(vv3);
        Vector4f vv4 = new Vector4f(v4, 1.0f); rotation.transformPosition(vv4);

        var builder = new QuadBakingVertexConsumer();
        builder.setSprite(sprite);
        builder.setDirection(Direction.getNearest(normal.x(), normal.y(), normal.z()));
        builder.setShade(true);
        builder.setHasAmbientOcclusion(true);

        // Texture coordinates are normalised to [0, 1] so that a quad always
        // samples the whole sprite, whichever sprite size the pack uses.
        if(swapUV) {
            putVertex(builder, normal, vv1, 0, 0, sprite);
            putVertex(builder, normal, vv2, 1, 0, sprite);
            putVertex(builder, normal, vv3, 1, 1, sprite);
            putVertex(builder, normal, vv4, 0, 1, sprite);
        }else{
            putVertex(builder, normal, vv1, 0, 0, sprite);
            putVertex(builder, normal, vv2, 0, 1, sprite);
            putVertex(builder, normal, vv3, 1, 1, sprite);
            putVertex(builder, normal, vv4, 1, 0, sprite);
        }
        return builder.bakeQuad();
    }

    public static List<BakedQuad> createCube(Vector3f position, Vector3f size,
                                             Transformation rotation,
                                             TextureAtlasSprite spriteSide, TextureAtlasSprite spriteEnd,
                                             boolean swapUV)
    {
        return createCube(position, size.y(), size.x(), size.z(), rotation, spriteSide, spriteEnd, swapUV);
    }

    public static List<BakedQuad> createCube(Vector3f position, float height, float weight, float length,
                                             Transformation rotation,
                                             TextureAtlasSprite spriteSide, TextureAtlasSprite spriteEnd,
                                             boolean swapUV)
    {

        List<BakedQuad> quads = new ArrayList<>();

        TextureAtlasSprite sprite1 = spriteSide;
        TextureAtlasSprite sprite2 = spriteSide;
        TextureAtlasSprite sprite3 = spriteSide;
        TextureAtlasSprite sprite4 = spriteSide;
        TextureAtlasSprite sprite5 = spriteSide;
        TextureAtlasSprite sprite6 = spriteSide;

        boolean swapUV2 = swapUV;

        if(length > weight && length > height){
            sprite1 = spriteEnd;
            sprite2 = spriteEnd;
        }else if(weight > length && weight > height){
            sprite5 = spriteEnd;
            sprite6 = spriteEnd;
            swapUV2 = !swapUV2;
        }else{
            sprite3 = spriteEnd;
            sprite4 = spriteEnd;
        }

        quads.add(createQuad(
                v(position.x(), position.y() + height, position.z()),
                v(position.x() + weight, position.y() + height, position.z()),
                v(position.x() + weight, position.y(), position.z()),
                v(position.x(), position.y(), position.z()),
                rotation, sprite1, swapUV2));

        quads.add(createQuad(
                v(position.x(), position.y(), position.z() + length),
                v(position.x() + weight, position.y(), position.z() + length),
                v(position.x() + weight, position.y() + height, position.z() + length),
                v(position.x(), position.y() + height, position.z() + length),
                rotation, sprite2, swapUV2));

        quads.add(createQuad(
                v(position.x(), position.y(), position.z()),
                v(position.x() + weight, position.y(), position.z()),
                v(position.x() + weight, position.y() , position.z() + length),
                v(position.x(), position.y(), position.z() + length),
                rotation, sprite3, !swapUV));

        quads.add(createQuad(
                v(position.x(), position.y() + height, position.z() + length),
                v(position.x() + weight, position.y() + height, position.z() + length),
                v(position.x() + weight, position.y() + height, position.z()),
                v(position.x(), position.y() + height, position.z()),
                rotation, sprite4, !swapUV));

        quads.add(createQuad(
                v(position.x(), position.y(), position.z()),
                v(position.x(), position.y(), position.z() + length),
                v(position.x(), position.y() + height, position.z() + length),
                v(position.x(), position.y() + height, position.z()),
                rotation, sprite5, swapUV));

        quads.add(createQuad(
                v(position.x() + weight, position.y() + height, position.z()),
                v(position.x() + weight, position.y() + height, position.z() + length),
                v(position.x() + weight, position.y(), position.z() + length),
                v(position.x() + weight, position.y(), position.z()),
                rotation.inverse(), sprite6, swapUV));

        return quads;
    }

    public static Vector3f v(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

}

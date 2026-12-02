package net.modcrafters.minecraft.primalpottery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.modcrafters.minecraft.primalpottery.Ids;
import org.jspecify.annotations.Nullable;
import org.joml.Vector3f;

public final class Sprites {
    private static final Identifier FIRED_CLAY = Ids.of("block/fired_clay");
    private static final Identifier DYED_CLAY = Ids.of("block/dyed_clay");
    private static final Identifier PIGMENT = Ids.of("block/paint_pigment");

    private Sprites() {
    }

    public static TextureAtlasSprite get(Mesh.Texture texture) {
        return sprite(switch (texture) {
            case WHEEL_ATLAS -> Ids.of("block/pottery_wheel");
            case CUTLERY -> Ids.of("block/cutlery");
            case TIMBER -> Ids.of("block/oiled_timber");
            case FIRED_CLAY -> FIRED_CLAY;
            case PIGMENT -> PIGMENT;
            case CLAY -> Ids.of("minecraft", "block/terracotta");
            case MOSS -> Ids.of("minecraft", "block/moss_block");
            case DIRT -> Ids.of("minecraft", "block/dirt");
            case GRASS -> Ids.of("minecraft", "block/grass_block_top");
            case SAND -> Ids.of("minecraft", "block/sand");
        });
    }

    /** Both fired finishes share the same grain. Neutral slip takes the selected dye tint. */
    public static Identifier clayTexture(@Nullable String dye) {
        return dye != null && vanillaDye(dye) ? DYED_CLAY : FIRED_CLAY;
    }

    /** Unfired clay. The pottery shape uses this instead of terracotta. */
    public static Identifier rawTexture() {
        return Ids.of("minecraft", "block/clay");
    }

    /** White when the dye is absent or unknown, so an undyed surface keeps its texture. */
    public static int dyeTint(@Nullable String dye) {
        Integer color = net.modcrafters.minecraft.primalpottery.item.PotteryItem.dyeColor(dye);
        return color == null ? 0xFFFFFF : color;
    }

    public static TextureAtlasSprite sprite(Identifier id) {
        //? if >=26.1 {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS).getSprite(id);
        //?} else
        //return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(id);
    }

    private static boolean vanillaDye(String dye) {
        return switch (dye) {
            case "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan",
                    "purple", "blue", "brown", "green", "red", "black" -> true;
            default -> false;
        };
    }

    public static Identifier blocks() {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    public static final int WATER_TINT = 0x3F76E4;

    /** Water and lava use the still blocks-atlas sprite. Another fluid uses its particle sprite. A missing sprite is absent. */
    public static @Nullable TextureAtlasSprite fluid(Fluid fluid) {
        if (fluid == Fluids.WATER) {
            return still("block/water_still");
        }
        if (fluid == Fluids.LAVA) {
            return still("block/lava_still");
        }
        return particle(fluid.defaultFluidState().createLegacyBlock());
    }

    public static boolean fluidSolid(Fluid fluid) {
        return fluid == Fluids.LAVA;
    }

    public static int fluidColor(Fluid fluid) {
        return fluid == Fluids.WATER ? WATER_TINT : 0xFFFFFF;
    }

    private static @Nullable TextureAtlasSprite still(String path) {
        Identifier id = Ids.of("minecraft", path);
        //? if >=26.1 {
        TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS);
        TextureAtlasSprite sprite = atlas.getSprite(id);
        return sprite == atlas.missingSprite() ? null : sprite;
        //?} else {
        /*java.util.function.Function<Identifier, TextureAtlasSprite> atlas = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
        TextureAtlasSprite sprite = atlas.apply(id);
        TextureAtlasSprite missing = atlas.apply(net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation());
        return sprite == missing ? null : sprite;
        *///?}
    }

    private static @Nullable TextureAtlasSprite particle(BlockState state) {
        //? if >=26.1 {
        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(state).sprite();
        TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS);
        if (sprite == null || sprite == atlas.missingSprite()) {
            return null;
        }
        return sprite;
        //?} else {
        /*TextureAtlasSprite sprite = Minecraft.getInstance().getBlockRenderer().getBlockModel(state).getParticleIcon();
        java.util.function.Function<Identifier, TextureAtlasSprite> atlas = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
        TextureAtlasSprite missing = atlas.apply(net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation());
        if (sprite == null || sprite == missing) {
            return null;
        }
        return sprite;
        *///?}
    }

    public static void draw(Mesh mesh, VertexConsumer buffer, PoseStack.Pose pose, int light) {
        draw(mesh, buffer, pose, light, 255);
    }

    public static void draw(Mesh mesh, VertexConsumer buffer, PoseStack.Pose pose, int light, int alpha) {
        write(mesh, null, buffer, pose, light, alpha);
    }

    public static void draw(Mesh mesh, VertexConsumer buffer, PoseStack.Pose pose, int light, Identifier texture) {
        draw(mesh, null, buffer, pose, light, texture, 0xFFFFFF);
    }

    public static void draw(Mesh mesh, VertexConsumer buffer, PoseStack.Pose pose, int light, Identifier texture, int color) {
        draw(mesh, null, buffer, pose, light, texture, color);
    }

    /** Draws each mesh with one sprite. The meshes are not merged. */
    public static void draw(@Nullable Mesh first, @Nullable Mesh second, VertexConsumer buffer, PoseStack.Pose pose, int light, Identifier texture) {
        draw(first, second, buffer, pose, light, texture, 0xFFFFFF);
    }

    /** Draws each mesh with one sprite, multiplied by {@code color}. The meshes are not merged. */
    public static void draw(@Nullable Mesh first, @Nullable Mesh second, VertexConsumer buffer, PoseStack.Pose pose, int light, Identifier texture, int color) {
        draw(first, second, buffer, pose, light, texture, color, false);
    }

    /**
     * Same as {@link #draw(Mesh, Mesh, VertexConsumer, PoseStack.Pose, int, Identifier, int)}.
     * When {@code shade} is set, each face is darkened the way a block item is, so a flat-lit icon still reads as a solid.
     */
    public static void draw(@Nullable Mesh first, @Nullable Mesh second, VertexConsumer buffer, PoseStack.Pose pose, int light, Identifier texture, int color, boolean shade) {
        TextureAtlasSprite sprite = sprite(texture);
        int red = (color >> 16) & 255;
        int green = (color >> 8) & 255;
        int blue = color & 255;
        if (first != null) {
            write(first.quads(), sprite, buffer, pose, light, red, green, blue, 255, shade);
        }
        if (second != null) {
            write(second.quads(), sprite, buffer, pose, light, red, green, blue, 255, shade);
        }
    }

    private static void write(Mesh mesh, @Nullable TextureAtlasSprite forced, VertexConsumer buffer, PoseStack.Pose pose, int light, int alpha) {
        write(mesh.quads(), forced, buffer, pose, light, 255, 255, 255, alpha, false);
    }

    private static void write(Iterable<Mesh.Quad> faces, @Nullable TextureAtlasSprite forced, VertexConsumer buffer, PoseStack.Pose pose, int light, int red, int green, int blue, int alpha, boolean shade) {
        Vector3f transformed = new Vector3f();
        Mesh.Texture lastTexture = null;
        TextureAtlasSprite lastSprite = null;
        for (Mesh.Quad quad : faces) {
            boolean paint = quad.texture == Mesh.Texture.PIGMENT;
            TextureAtlasSprite sprite = forced;
            if (sprite == null || paint) {
                if (lastTexture != quad.texture) {
                    lastTexture = quad.texture;
                    lastSprite = get(lastTexture);
                }
                sprite = lastSprite;
            }
            int r = paint ? (quad.pigment >> 16) & 255 : red;
            int g = paint ? (quad.pigment >> 8) & 255 : green;
            int b = paint ? quad.pigment & 255 : blue;
            float[] normals = quad.cornerNormals;
            float flatShade = shade && normals == null ? faceShade(quad.nx, quad.ny, quad.nz) : 1.0F;
            for (int vertex = 0; vertex < 4; vertex++) {
                int i = 3 * vertex;
                float nx = normals == null ? quad.nx : normals[i];
                float ny = normals == null ? quad.ny : normals[i + 1];
                float nz = normals == null ? quad.nz : normals[i + 2];
                // Blend the vanilla axis brightnesses for flat-lit inventory icons.
                float brightness = shade && normals != null
                        ? curvedShade(nx, ny, nz)
                        : flatShade;
                put(buffer, pose, transformed, quad.x[vertex], quad.y[vertex], quad.z[vertex],
                        sampleU(sprite, quad.u[vertex]), sampleV(sprite, quad.v[vertex]), light,
                        (int) (r * brightness), (int) (g * brightness), (int) (b * brightness), alpha, nx, ny, nz);
            }
        }
    }

    static void drawPlacedClay(Iterable<Mesh.Quad> faces, VertexConsumer buffer, PoseStack.Pose pose, int light, TextureAtlasSprite sprite, int color) {
        write(faces, sprite, buffer, pose, light, color >> 16 & 255, color >> 8 & 255, color & 255, 255, false);
    }

    private static float curvedShade(float nx, float ny, float nz) {
        return nx * nx * 0.6F + nz * nz * 0.8F + ny * ny * (ny > 0 ? 1.0F : 0.5F);
    }

    /** Block-item brightness for the nearest axis. Up is full, down is half, north and south are 0.8, east and west are 0.6. */
    private static float faceShade(float nx, float ny, float nz) {
        float ax = Math.abs(nx);
        float ay = Math.abs(ny);
        float az = Math.abs(nz);
        if (ay >= ax && ay >= az) {
            return ny > 0 ? 1.0F : 0.5F;
        }
        if (az >= ax) {
            return 0.8F;
        }
        return 0.6F;
    }

    public static void drawTinted(Mesh mesh, VertexConsumer buffer, PoseStack.Pose pose, int light, int color) {
        write(mesh.quads(), null, buffer, pose, light, (color >> 16) & 255, (color >> 8) & 255, color & 255, 255, false);
    }

    public static void drawFluid(Mesh mesh, VertexConsumer buffer, PoseStack.Pose pose, int light, TextureAtlasSprite sprite, int color) {
        int red = (color >> 16) & 255;
        int green = (color >> 8) & 255;
        int blue = color & 255;
        Vector3f transformed = new Vector3f();
        for (Mesh.Quad quad : mesh.quads()) {
            for (int vertex = 0; vertex < 4; vertex++) {
                put(buffer, pose, transformed, quad.x[vertex], quad.y[vertex], quad.z[vertex], sampleU(sprite, quad.u[vertex]), sampleV(sprite, quad.v[vertex]), light, red, green, blue, 255, quad.nx, quad.ny, quad.nz);
            }
        }
    }

    private static float sampleU(TextureAtlasSprite sprite, float unit) {
        return sprite.getU(unit / 16.0F);
    }

    static void drawPaint(Mesh overlay, PaintAtlas.Tile tile, VertexConsumer buffer, PoseStack.Pose pose, int light) {
        drawPaint(overlay, tile, buffer, pose, light, false);
    }

    static void drawPaint(Mesh overlay, PaintAtlas.Tile tile, VertexConsumer buffer, PoseStack.Pose pose, int light, boolean shade) {
        drawPaint(overlay.quads(), tile, buffer, pose, light, shade);
    }

    static void drawPaint(Iterable<Mesh.Quad> faces, PaintAtlas.Tile tile, VertexConsumer buffer, PoseStack.Pose pose, int light, boolean shade) {
        tile.page().upload();
        Vector3f transformed = new Vector3f();
        for (Mesh.Quad quad : faces) {
            for (int v = 0; v < 4; v++) {
                float u = (tile.x() + quad.u[v]) / PaintAtlas.SIZE;
                float t = (tile.y() + quad.v[v]) / PaintAtlas.SIZE;
                float nx = quad.cornerNormals[3*v], ny = quad.cornerNormals[3*v+1], nz = quad.cornerNormals[3*v+2];
                int white = shade ? (int) (255 * curvedShade(nx, ny, nz)) : 255;
                put(buffer, pose, transformed, quad.x[v], quad.y[v], quad.z[v], u, t, light, white, white, white, 255, nx, ny, nz);
            }
        }
    }

    private static float sampleV(TextureAtlasSprite sprite, float unit) {
        return sprite.getV(unit / 16.0F);
    }

    private static void put(
            VertexConsumer buffer,
            PoseStack.Pose pose,
            Vector3f transformed,
            float x,
            float y,
            float z,
            float u,
            float v,
            int light,
            int red,
            int green,
            int blue,
            int alpha,
            float nx,
            float ny,
            float nz
    ) {
        pose.pose().transformPosition(x, y, z, transformed);
        float px = transformed.x, py = transformed.y, pz = transformed.z;
        pose.transformNormal(nx, ny, nz, transformed);
        // Use the consumer's whole-vertex path for the entity buffer format.
        //? if <1.21 {
        /*buffer.vertex(px, py, pz, red / 255F, green / 255F, blue / 255F, alpha / 255F,
                u, v, OverlayTexture.NO_OVERLAY, light, transformed.x, transformed.y, transformed.z);
        *///?} else {
        int argb = alpha << 24 | red << 16 | green << 8 | blue;
        buffer.addVertex(px, py, pz, argb, u, v, OverlayTexture.NO_OVERLAY, light, transformed.x, transformed.y, transformed.z);
        //?}
    }
}

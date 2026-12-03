package net.modcrafters.minecraft.primalpottery.client;

import net.modcrafters.minecraft.primalpottery.pottery.PaintColors;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.mixin.IconModelAccessor;
import net.modcrafters.minecraft.primalpottery.mixin.MinecraftUseDelayAccessor;
import net.modcrafters.minecraft.primalpottery.mixin.SpritePixelsAccessor;
import net.modcrafters.minecraft.primalpottery.network.IconStampPayload;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
//? if >=26.1 {
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;
//?}

public final class ItemIconStamp {
    public static Consumer<IconStampPayload> sender;

    private ItemIconStamp() {}

    public static void send(Player player, BlockPos pos) {
        var client = Minecraft.getInstance();
        ItemStack icon = player.getOffhandItem();
        int[] pixels = new int[FacePaint.CELLS];
        String pattern = readLayers(client, player, icon, pixels) ? quantize(pixels) : "";
        ((MinecraftUseDelayAccessor) client).primalpottery$setUseDelay(-1);
        sender.accept(new IconStampPayload(pos, BuiltInRegistries.ITEM.getId(icon.getItem()), pattern));
    }

    static boolean readLayers(Minecraft client, Player player, ItemStack icon, int[] pixels) {
        //? if >=26.1 {
        List<ItemStackRenderState.LayerRenderState> layers = new ArrayList<>();
        var state = new ItemStackRenderState() {
            @Override
            public LayerRenderState newLayer() {
                var layer = super.newLayer();
                layers.add(layer);
                return layer;
            }
        };
        client.getItemModelResolver().updateForLiving(state, icon, ItemDisplayContext.GUI, player);
        for (var layer : layers) {
            var data = (IconModelAccessor) layer;
            if (data.primalpottery$specialRenderer() != null
                    || (data.primalpottery$transform().properties() & org.joml.Matrix4fc.PROPERTY_IDENTITY) == 0) return false;
            boolean front = false;
            for (var quad : data.primalpottery$quads().all()) {
                Direction face = quad.direction();
                for (int i = 0; i < 4; i++) {
                    var p = quad.position(i);
                    if (!spriteVertex(face, p.x(), p.y(), p.z())) return false;
                }
                if (face == Direction.SOUTH) {
                    var material = quad.materialInfo();
                    var tints = layer.tintLayers();
                    int index = material.tintIndex();
                    int tint = index >= 0 && index < tints.size() ? tints.getInt(index) : -1;
                    if (!sample(pixels, material.sprite().contents(), tint)) return false;
                    front = true;
                }
            }
            if (!front) return false;
        }
        return !layers.isEmpty();
        //?} else {
        /*var renderer = client.getItemRenderer();
        var model = renderer.getModel(icon, player.level(), player, player.getId());
        if (icon.is(net.minecraft.world.item.Items.TRIDENT) || icon.is(net.minecraft.world.item.Items.SPYGLASS)) {
            var id = BuiltInRegistries.ITEM.getKey(icon.getItem());
            model = client.getModelManager().getModel(net.minecraft.client.resources.model.ModelIdentifier.vanilla(id.getPath(), "inventory"));
        }
        if (model.isCustomRenderer() || model.isGui3d()) return false;
        var colors = ((IconModelAccessor) renderer).primalpottery$colors();
        boolean front = false;
        for (var quad : model.getQuads(null, null, net.minecraft.util.RandomSource.create(42))) {
            Direction face = quad.getDirection();
            int[] vertices = quad.getVertices();
            for (int v = 0; v < vertices.length; v += vertices.length / 4) {
                if (!spriteVertex(face, Float.intBitsToFloat(vertices[v]), Float.intBitsToFloat(vertices[v+1]),
                        Float.intBitsToFloat(vertices[v+2]))) return false;
            }
            if (face == Direction.SOUTH) {
                int tint = quad.isTinted() ? colors.getColor(icon, quad.getTintIndex()) : -1;
                if (!sample(pixels, quad.getSprite().contents(), tint | 0xFF000000)) return false;
                front = true;
            }
        }
        return front;
        *///?}
    }

    // Generated sprites have full-size front and back faces and a one-texel extrusion.
    static boolean spriteVertex(Direction face, float x, float y, float z) {
        if (face.getAxis() != Direction.Axis.Z) return z >= 7.5f/16 && z <= 8.5f/16;
        return (x == 0 || x == 1) && (y == 0 || y == 1) && z == (face == Direction.SOUTH ? 8.5f : 7.5f)/16;
    }

    private static boolean sample(int[] pixels, SpriteContents sprite, int tint) {
        if (sprite.name().getPath().equals("missingno")) return false;
        var image = ((SpritePixelsAccessor) sprite).primalpottery$image();
        int width = sprite.width(), height = sprite.height();
        int frame = 0;
        if (image.getWidth() > width || image.getHeight() > height) {
            //? if >=26.1 {
            frame = sprite.getUniqueFrames().getFirst();
            //?} else
            //frame = sprite.getUniqueFrames().findFirst().orElse(0);
        }
        int columns = image.getWidth() / width;
        int left = frame % columns * width, top = frame / columns * height;
        //? if >=26.1 {
        sampleFrame(pixels, image::getPixel, left, top, width, height, tint);
        //?} else {
        /*sampleFrame(pixels, (x, y) -> {
            int abgr = image.getPixelRGBA(x, y);
            return abgr & 0xFF00FF00 | (abgr & 255) << 16 | (abgr >>> 16 & 255);
        }, left, top, width, height, tint);
        *///?}
        return true;
    }

    static void sampleFrame(int[] pixels, java.util.function.IntBinaryOperator argbAt,
            int left, int top, int width, int height, int tint) {
        for (int i = 0; i < pixels.length; i++) {
            int x = left + (2 * (i % 16) + 1) * width / 32, y = top + (2 * (i / 16) + 1) * height / 32;
            pixels[i] = composite(pixels[i], argbAt.applyAsInt(x, y), tint);
        }
    }

    static int composite(int back, int front, int tint) {
        int alpha = (front >>> 24) * (tint >>> 24) / 255;
        if (alpha == 0) return back;
        int behind = (back >>> 24) * (255 - alpha) / 255;
        int combined = alpha + behind;
        int result = combined << 24;
        for (int shift = 0; shift <= 16; shift += 8) {
            int ink = (front >>> shift & 255) * (tint >>> shift & 255) / 255;
            result |= ((ink * alpha + (back >>> shift & 255) * behind) / combined) << shift;
        }
        return result;
    }

    static String quantize(int[] pixels) {
        StringBuilder paint = new StringBuilder(FacePaint.CELLS);
        boolean visible = false;
        for (int argb : pixels) {
            if ((argb >>> 24) == 0) {
                paint.append('.');
                continue;
            }
            visible = true;
            int closest = 0, bestDistance = Integer.MAX_VALUE;
            for (int dye = 0; dye < FacePaint.COLORS; dye++) {
                int rgb = PaintColors.rgb(dye);
                int r = (argb >>> 16 & 255) - (rgb >>> 16 & 255);
                int g = (argb >>> 8 & 255) - (rgb >>> 8 & 255);
                int b = (argb & 255) - (rgb & 255);
                int distance = 3*r*r + 6*g*g + 2*b*b;
                if (distance < bestDistance) {
                    bestDistance = distance;
                    closest = dye;
                }
            }
            paint.append((char) ('A' + closest));
        }
        return visible ? paint.toString() : "";
    }
}

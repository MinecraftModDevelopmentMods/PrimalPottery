package net.modcrafters.minecraft.primalpottery.forge.client;

import net.modcrafters.minecraft.primalpottery.forge.PaintChannel;
import net.modcrafters.minecraft.primalpottery.forge.PaintingRegistration;
import net.modcrafters.minecraft.primalpottery.painting.IconPixels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid="primalpottery", bus=Mod.EventBusSubscriber.Bus.MOD, value=Dist.CLIENT)
public final class PaintingClient {
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(PaintingRegistration.MENU.get(), PaintingScreen::new));
    }
    @SubscribeEvent public static void registerModel(ModelEvent.RegisterAdditional event) {
        event.register(new ResourceLocation("primalpottery", "block/dyed_clay"));
    }
    public static void sendStamp(Player player, BlockPos pos) {
        ItemStack icon = player.getOffhandItem();
        PaintChannel.stamp(pos, Item.getId(icon.getItem()), pattern(player, icon));
    }
    public static String pattern(Player player, ItemStack icon) {
        int[] pixels = iconPixels(player, icon);
        return pixels == null ? "" : IconPixels.quantize(pixels);
    }

    /** Returns the composited icon in row-major ARGB order, or null for a model that is not a flat sprite. */
    public static int[] iconPixels(Player player, ItemStack icon) {
        var client = Minecraft.getInstance();
        var model = client.getItemRenderer().getModel(icon, player.level(), player, 42);
        if (icon.is(Items.TRIDENT) || icon.is(Items.SPYGLASS)) {
            var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(icon.getItem());
            model = client.getModelManager().getModel(new net.minecraft.client.resources.model.ModelResourceLocation(id, "inventory"));
        }
        if (model.isCustomRenderer() || model.isGui3d()) return null;
        int[] pixels = new int[256];
        boolean foundFront = false;
        for (BakedQuad quad : model.getQuads(null, null, RandomSource.create(42))) {
            Direction face = quad.getDirection();
            int[] vertices = quad.getVertices();
            for (int i = 0; i < vertices.length; i += vertices.length/4) {
                if (!IconPixels.spriteVertex(face.getAxis() == Direction.Axis.Z, face == Direction.SOUTH,
                        Float.intBitsToFloat(vertices[i]),Float.intBitsToFloat(vertices[i+1]),Float.intBitsToFloat(vertices[i+2]))) return null;
            }
            if (face != Direction.SOUTH) continue;
            foundFront = true;
            int tint = quad.isTinted() ? client.getItemColors().getColor(icon,quad.getTintIndex()) : -1;
            var sprite = quad.getSprite();
            if (sprite.contents().name().getPath().equals("missingno")) return null;
            IconPixels.sampleFrame(pixels, (x,y) -> {
                int abgr = sprite.getPixelRGBA(0,x,y);
                return abgr & 0xff00ff00 | (abgr & 255) << 16 | (abgr >>> 16 & 255);
            },0,0,sprite.contents().width(),sprite.contents().height(), tint | 0xff000000);
        }
        return foundFront ? pixels : null;
    }
}

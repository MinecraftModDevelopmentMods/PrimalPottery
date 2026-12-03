package net.modcrafters.minecraft.primalpottery.legacy.client;

import net.modcrafters.minecraft.primalpottery.legacy.PaintChannel;
import net.modcrafters.minecraft.primalpottery.legacy.PaintingRegistration;
import net.modcrafters.minecraft.primalpottery.painting.IconPixels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid="primalpottery", value=Side.CLIENT)
public final class PaintingClient {
    @SubscribeEvent public static void registerModel(ModelRegistryEvent event) {
        Item table = Item.getItemFromBlock(PaintingRegistration.TABLE);
        ModelLoader.setCustomModelResourceLocation(table, 0, new ModelResourceLocation(table.getRegistryName(), "inventory"));
    }
    @SubscribeEvent public static void stitch(TextureStitchEvent.Pre event) {
        event.getMap().registerSprite(new ResourceLocation("primalpottery", "block/dyed_clay"));
    }
    public static void sendStamp(EntityPlayer player, BlockPos pos) {
        ItemStack icon = player.getHeldItemOffhand();
        PaintChannel.stamp(pos, Item.getIdFromItem(icon.getItem()), pattern(player, icon));
    }
    public static String pattern(EntityPlayer player, ItemStack icon) {
        int[] pixels = iconPixels(player, icon);
        return pixels == null ? "" : IconPixels.quantize(pixels);
    }

    /** Returns the composited icon in row-major ARGB order, or null for a model that is not a flat sprite. */
    public static int[] iconPixels(EntityPlayer player, ItemStack icon) {
        Minecraft client = Minecraft.getMinecraft();
        IBakedModel model = client.getRenderItem().getItemModelWithOverrides(icon, player.world, player);
        if (model.isBuiltInRenderer() || model.isGui3d()) return null;
        int[] pixels = new int[256];
        boolean foundFront = false;
        for (BakedQuad quad : model.getQuads(null, null, 42)) {
            EnumFacing face = quad.getFace();
            int[] vertices = quad.getVertexData();
            for (int i = 0; i < vertices.length; i += vertices.length/4) {
                if (!IconPixels.spriteVertex(face.getAxis() == EnumFacing.Axis.Z, face == EnumFacing.SOUTH,
                        Float.intBitsToFloat(vertices[i]),Float.intBitsToFloat(vertices[i+1]),Float.intBitsToFloat(vertices[i+2]))) return null;
            }
            if (face != EnumFacing.SOUTH) continue;
            foundFront = true;
            int tint = quad.hasTintIndex() ? client.getItemColors().colorMultiplier(icon,quad.getTintIndex()) : -1;
            TextureAtlasSprite sprite = quad.getSprite();
            if (sprite.getIconName().equals("missingno") || sprite.getFrameCount() == 0) return null;
            int[] frame = sprite.getFrameTextureData(0)[0];
            IconPixels.sampleFrame(pixels, (x,y) -> frame[y*sprite.getIconWidth()+x],0,0,
                    sprite.getIconWidth(),sprite.getIconHeight(), tint | 0xff000000);
        }
        return foundFront ? pixels : null;
    }
}

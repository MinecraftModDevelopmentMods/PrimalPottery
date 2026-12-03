package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.*;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.modcrafters.minecraft.primalpottery.painting.Pigments;

public final class PaintingRegistration implements IGuiHandler {
    public static final PaintingTableBlock TABLE = new PaintingTableBlock();
    static Object mod;
    public static void register(Object instance) {
        mod = instance;
        NetworkRegistry.INSTANCE.registerGuiHandler(instance, new PaintingRegistration());
        GameRegistry.registerTileEntity(PaintingTableEntity.class, new ResourceLocation("primalpottery", "painting_table"));
        PaintChannel.register();
    }
    @Mod.EventBusSubscriber(modid = "primalpottery")
    public static final class Registry {
        @SubscribeEvent public static void blocks(RegistryEvent.Register<Block> event) {
            event.getRegistry().register(TABLE.setRegistryName("primalpottery", "painting_table"));
        }
        @SubscribeEvent public static void items(RegistryEvent.Register<Item> event) {
            event.getRegistry().register(new ItemBlock(TABLE).setRegistryName(TABLE.getRegistryName()));
        }
        @SubscribeEvent public static void recipes(RegistryEvent.Register<IRecipe> event) {
            event.getRegistry().register(new DyePotRecipe().setRegistryName("primalpottery", "paint_pottery"));
        }
    }

    public Object getServerGuiElement(int id, EntityPlayer player, World level, int x, int y, int z) {
        if (id != 23 || !(level.getTileEntity(new BlockPos(x,y,z)) instanceof PaintingTableEntity)) return null;
        return new PaintingMenu(player, (PaintingTableEntity) level.getTileEntity(new BlockPos(x,y,z)));
    }
    @SideOnly(Side.CLIENT)
    public Object getClientGuiElement(int id, EntityPlayer player, World level, int x, int y, int z) {
        return id == 23 ? new net.modcrafters.minecraft.primalpottery.legacy.client.PaintingScreen(new PaintingMenu(player, null)) : null;
    }
    public static int color(ItemStack stack) {
        return stack.getItem() == Items.DYE && stack.getMetadata() >= 0 && stack.getMetadata() <= 15 ? 15 - stack.getMetadata() : -1;
    }
    public static ItemStack dye(int color) {
        return new ItemStack(Items.DYE, 1, 15 - color);
    }
    public static int tint(ItemStack stack) {
        return stack.hasTagCompound() ? Pigments.clayTint(stack.getTagCompound().getString("dye")) : -1;
    }
    public static boolean dyed(ItemStack stack) { return tint(stack) != -1; }
    public static boolean isPot(ItemStack stack) { return stack.getItem() == Item.getItemFromBlock(PrimalPotteryForge.POT); }
}

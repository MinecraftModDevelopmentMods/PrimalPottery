package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

public final class VesselData {
    private VesselData() {}

    public static boolean lid(ItemStack stack) { return stack.hasTagCompound() && stack.getTagCompound().getBoolean("lid"); }
    public static boolean planted(ItemStack stack) { return soil(stack) != Blocks.AIR; }
    public static boolean hasExtras(ItemStack stack) {
        return stack.hasTagCompound() && (stack.getTagCompound().getBoolean("lid") || stack.getTagCompound().hasKey("soil") || stack.getTagCompound().hasKey("fluid"));
    }
    public static NBTTagCompound data(ItemStack stack) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        return stack.getTagCompound();
    }
    public static int amount(ItemStack stack) {
        if (!stack.hasTagCompound() || !stack.getTagCompound().hasKey("fluid") || fluid(stack) == null) return 0;
        return Math.max(0, Math.min(stack.getTagCompound().getInteger("amount"), PaintedPotEntity.fromStack(stack).classify().volume()));
    }
    public static String fluidId(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getString("fluid") : "";
    }
    public static Fluid fluid(ItemStack stack) {
        String id = fluidId(stack);
        if (id.isEmpty()) return null;
        return FluidRegistry.getFluid(id.startsWith("minecraft:") ? id.substring(10) : id);
    }
    public static void storeFluid(ItemStack stack, String id, int amount) {
        NBTTagCompound tag = data(stack);
        if (amount <= 0) {
            tag.removeTag("fluid");
            tag.removeTag("amount");
        } else {
            tag.setString("fluid", id);
            tag.setInteger("amount", amount);
        }
    }

    public static Block soil(ItemStack stack) { return block(stack, "soil"); }
    public static Block plant(ItemStack stack) { return block(stack, "plant"); }
    private static Block block(ItemStack stack, String key) {
        if (!stack.hasTagCompound()) return Blocks.AIR;
        String id = stack.getTagCompound().getString(key);
        if (id.isEmpty()) return Blocks.AIR;
        Block result = Block.getBlockFromName(id);
        return result == null ? Blocks.AIR : result;
    }
    static void setBlock(ItemStack pot, String key, Block block, int metadata) {
        NBTTagCompound tag = data(pot);
        if (block == Blocks.AIR) {
            tag.removeTag(key);
            tag.removeTag(key + "_meta");
        } else {
            tag.setString(key, block.getRegistryName().toString());
            tag.setInteger(key + "_meta", metadata);
        }
    }
    public static int light(ItemStack pot) {
        if (amount(pot) <= 0) return 0;
        Fluid fluid = fluid(pot);
        return Math.min(15, Math.max(0, fluid.getLuminosity()));
    }

    public static int limit(ItemStack stack) {
        return planted(stack) || amount(stack) > 0 ? 1 : PaintedPotEntity.fromStack(stack).size().emptyStackLimit;
    }
}

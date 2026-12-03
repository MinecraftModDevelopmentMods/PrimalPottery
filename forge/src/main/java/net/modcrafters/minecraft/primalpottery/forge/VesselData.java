package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.nbt.CompoundTag;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

public final class VesselData {
    private VesselData() {}

    public static boolean lid(ItemStack stack) { return stack.hasTag() && stack.getTag().getBoolean("lid"); }
    public static boolean planted(ItemStack stack) { return soil(stack) != Blocks.AIR; }
    public static boolean hasExtras(ItemStack stack) {
        return stack.hasTag() && (stack.getTag().getBoolean("lid") || stack.getTag().contains("soil") || stack.getTag().contains("fluid"));
    }
    public static CompoundTag data(ItemStack stack) {
        return stack.getOrCreateTag();
    }
    public static int amount(ItemStack stack) {
        if (!stack.hasTag() || !stack.getTag().contains("fluid") || fluid(stack) == null) return 0;
        return Math.max(0, Math.min(stack.getTag().getInt("amount"), PaintedPotEntity.fromStack(stack).classify().volume()));
    }
    public static String fluidId(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getString("fluid") : "";
    }
    public static Fluid fluid(ItemStack stack) {
        String id = fluidId(stack);
        if (id.isEmpty()) return null;
        ResourceLocation key = ResourceLocation.tryParse(id);
        Fluid fluid = key == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.get(key);
        return fluid == Fluids.EMPTY ? null : fluid;
    }
    public static void storeFluid(ItemStack stack, String id, int amount) {
        CompoundTag tag = data(stack);
        if (amount <= 0) {
            tag.remove("fluid");
            tag.remove("amount");
        } else {
            tag.putString("fluid", id);
            tag.putInt("amount", amount);
        }
    }

    public static Block soil(ItemStack stack) { return block(stack, "soil"); }
    public static Block plant(ItemStack stack) { return block(stack, "plant"); }
    private static Block block(ItemStack stack, String key) {
        if (!stack.hasTag()) return Blocks.AIR;
        String id = stack.getTag().getString(key);
        if (id.isEmpty()) return Blocks.AIR;
        ResourceLocation name = ResourceLocation.tryParse(id);
        return name == null ? Blocks.AIR : BuiltInRegistries.BLOCK.get(name);
    }
    static void setBlock(ItemStack pot, String key, Block block) {
        CompoundTag tag = data(pot);
        if (block == Blocks.AIR) {
            tag.remove(key);
        } else {
            tag.putString(key, BuiltInRegistries.BLOCK.getKey(block).toString());
        }
    }
    public static int light(ItemStack pot) {
        if (amount(pot) <= 0) return 0;
        Fluid fluid = fluid(pot);
        return fluid.defaultFluidState().createLegacyBlock().getLightEmission();
    }

    public static int limit(ItemStack stack) {
        return planted(stack) || amount(stack) > 0 ? 1 : PaintedPotEntity.fromStack(stack).size().emptyStackLimit;
    }
}

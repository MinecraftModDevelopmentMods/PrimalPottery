package net.modcrafters.minecraft.primalpottery.forge.mixin;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.modcrafters.minecraft.primalpottery.forge.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Iron Furnaces hands out the recipe's fixed result, so a fired pot would lose its shape and dye. */
@Pseudo
@Mixin(targets = "ironfurnaces.tileentity.furnaces.BlockIronFurnaceTileBase", remap = false)
public abstract class IronFurnaceMixin {
    @ModifyVariable(method = "canSmelt", at = @At("STORE"), ordinal = 0, require = 0, remap = false)
    private ItemStack primalpottery$checkFired(ItemStack result) {
        return primalpottery$fired(result, 0);
    }

    // The first stack these read is the input, the second is the result.
    @ModifyVariable(method = {"smeltItem", "smeltItemMult"}, at = @At("STORE"), ordinal = 1, require = 0, remap = false)
    private ItemStack primalpottery$smeltFired(ItemStack result) {
        return primalpottery$fired(result, 0);
    }

    @ModifyVariable(method = "canFactorySmelt", at = @At("STORE"), ordinal = 0, require = 0, remap = false)
    private ItemStack primalpottery$checkFactoryFired(ItemStack result, Recipe<?> recipe, int slot) {
        return primalpottery$fired(result, slot);
    }

    @ModifyVariable(method = {"smeltFactoryItem", "smeltFactoryItemMult"}, at = @At("STORE"), ordinal = 1, require = 0, remap = false)
    private ItemStack primalpottery$smeltFactoryFired(ItemStack result, Recipe<?> recipe, int slot) {
        return primalpottery$fired(result, slot);
    }

    private ItemStack primalpottery$fired(ItemStack result, int slot) {
        return FirePotteryRecipe.preserveProfile(result, ((Container) (Object) this).getItem(slot));
    }
}

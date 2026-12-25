package net.modcrafters.minecraft.primalpottery.forge.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.modcrafters.minecraft.primalpottery.forge.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Nature's Aura only heats a furnace whose output matches the recipe's fixed result, so it would stop after one pot. */
@Pseudo
@Mixin(targets = "de.ellpeck.naturesaura.blocks.tiles.BlockEntityFurnaceHeater", remap = false)
public abstract class FurnaceHeaterMixin {
    // The first stack this reads is the input, the second is the result.
    @ModifyVariable(method = "isReady", at = @At("STORE"), ordinal = 1, require = 0, remap = false)
    private ItemStack primalpottery$keepShape(ItemStack result, AbstractFurnaceBlockEntity furnace) {
        return FirePotteryRecipe.preserveProfile(result, furnace.getItem(0));
    }
}

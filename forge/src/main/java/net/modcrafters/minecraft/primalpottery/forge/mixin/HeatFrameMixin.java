package net.modcrafters.minecraft.primalpottery.forge.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraftforge.items.IItemHandler;
import net.modcrafters.minecraft.primalpottery.forge.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** PneumaticCraft's heat frame puts the recipe's fixed result back in the container. */
@Pseudo
@Mixin(targets = "me.desht.pneumaticcraft.common.entity.semiblock.HeatFrameEntity", remap = false)
public abstract class HeatFrameMixin {
    @ModifyVariable(method = "/^lambda\\$tryCookSlot\\$/", at = @At("STORE"), ordinal = 0, require = 0, remap = false)
    private ItemStack primalpottery$keepShape(ItemStack result, IItemHandler items, int slot, SmeltingRecipe recipe) {
        return FirePotteryRecipe.preserveProfile(result, items.getStackInSlot(slot));
    }
}

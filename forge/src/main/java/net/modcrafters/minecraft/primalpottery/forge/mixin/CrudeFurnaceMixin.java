package net.modcrafters.minecraft.primalpottery.forge.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.modcrafters.minecraft.primalpottery.forge.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** UtilitiX's crude furnace hands out the recipe's fixed result. */
@Pseudo
@Mixin(targets = "de.melanx.utilitix.content.crudefurnace.TileCrudeFurnace", remap = false)
public abstract class CrudeFurnaceMixin {
    @Shadow(remap = false) public abstract IItemHandlerModifiable getUnrestricted();

    @ModifyVariable(method = "tick", at = @At("STORE"), ordinal = 0, require = 0, remap = false)
    private ItemStack primalpottery$keepShape(ItemStack result) {
        return FirePotteryRecipe.preserveProfile(result, getUnrestricted().getStackInSlot(1));
    }
}

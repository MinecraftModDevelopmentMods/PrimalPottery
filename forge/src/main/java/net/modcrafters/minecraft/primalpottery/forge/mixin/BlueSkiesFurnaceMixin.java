package net.modcrafters.minecraft.primalpottery.forge.mixin;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.forge.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Blue Skies' forge and oven check the fired pot, then hand out the recipe's fixed result. */
@Pseudo
@Mixin(targets = {"com.legacy.blue_skies.block_entity.HorizoniteForgeBlockEntity", "com.legacy.blue_skies.block_entity.SnowcapOvenBlockEntity"}, remap = false)
public abstract class BlueSkiesFurnaceMixin {
    // The first stack this reads is the input, the second is the result.
    @ModifyVariable(method = "smelt", at = @At("STORE"), ordinal = 1, require = 0, remap = false)
    private ItemStack primalpottery$keepShape(ItemStack result) {
        return FirePotteryRecipe.preserveProfile(result, ((Container) (Object) this).getItem(0));
    }
}

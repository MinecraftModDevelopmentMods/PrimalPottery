package net.modcrafters.minecraft.primalpottery.mixin;

import com.enderio.enderio.content.machines.alloy.AlloySmeltingRecipe;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.recipe.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Ender IO copies the furnace recipes with their fixed results. {@link EnderIoTaskMixin} passes in the pot that it's about to fire. */
@Pseudo
@Mixin(value = AlloySmeltingRecipe.class, remap = false)
public abstract class EnderIoSmeltingMixin {
    @ModifyExpressionValue(method = "craft(Lcom/enderio/enderio/content/machines/alloy/AlloySmeltingRecipe$Input;Lnet/minecraft/core/RegistryAccess;)Ljava/util/List;",
            at = @At(value = "FIELD", target = "Lcom/enderio/enderio/content/machines/alloy/AlloySmeltingRecipe;output:Lnet/minecraft/world/item/ItemStack;"), require = 0, remap = false)
    private ItemStack primalpottery$keepShape(ItemStack result, AlloySmeltingRecipe.Input input, RegistryAccess registries) {
        return input.inputs().isEmpty() ? result : FirePotteryRecipe.preserveProfile(result, input.inputs().getFirst());
    }
}

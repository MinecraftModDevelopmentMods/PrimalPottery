package net.modcrafters.minecraft.primalpottery.mixin;

import aztech.modern_industrialization.machines.components.CrafterComponent;
import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.neoforge.compat.IndustrialSmelting;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Modern Industrialization copies the furnace recipes with their fixed results. It takes the pot when it starts, so remember its shape until it's done. */
@Pseudo
@Mixin(value = CrafterComponent.class, remap = false)
public abstract class ModernIndustrializationMixin {
    @Shadow(remap = false) @Final private CrafterComponent.Inventory inventory;
    @Unique private ItemStack primalpottery$fired = ItemStack.EMPTY;

    @Inject(method = "canStartRecipe", at = @At("HEAD"), require = 0, remap = false)
    private void primalpottery$rememberPot(MachineRecipe recipe, CallbackInfoReturnable<Boolean> info) {
        if (IndustrialSmelting.firesPottery(recipe)) primalpottery$fired = IndustrialSmelting.fireFirst(inventory.getItemInputs());
    }

    @ModifyExpressionValue(method = "putItemOutputs", at = @At(value = "FIELD", target = "Laztech/modern_industrialization/machines/recipe/MachineRecipe;itemOutputs:Ljava/util/List;"), require = 0, remap = false)
    private List<MachineRecipe.ItemOutput> primalpottery$keepShape(List<MachineRecipe.ItemOutput> outputs, MachineRecipe recipe) {
        return primalpottery$fired.isEmpty() || !IndustrialSmelting.firesPottery(recipe) ? outputs : IndustrialSmelting.output(primalpottery$fired);
    }

    @Inject(method = "writeNbt", at = @At("TAIL"), require = 0, remap = false)
    private void primalpottery$save(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo info) {
        if (!primalpottery$fired.isEmpty()) tag.put("primalpottery_fired", primalpottery$fired.save(registries));
    }

    @Inject(method = "readNbt", at = @At("TAIL"), require = 0, remap = false)
    private void primalpottery$load(CompoundTag tag, HolderLookup.Provider registries, boolean upgrading, CallbackInfo info) {
        primalpottery$fired = ItemStack.parseOptional(registries, tag.getCompound("primalpottery_fired"));
    }
}

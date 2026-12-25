package net.modcrafters.minecraft.primalpottery.mixin;

import aztech.modern_industrialization.machines.MachineBlockEntity;
import aztech.modern_industrialization.machines.components.CrafterComponent;
import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import aztech.modern_industrialization.machines.recipe.MachineRecipeType;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.modcrafters.minecraft.primalpottery.neoforge.compat.IndustrialSmelting;
import net.swedz.tesseract.neoforge.compat.mi.component.craft.AbstractModularCrafterComponent;
import net.swedz.tesseract.neoforge.compat.mi.component.craft.ModularCrafterAccessBehavior;
import net.swedz.tesseract.neoforge.compat.mi.component.craft.multiplied.MultipliedCrafterComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The large furnaces of Extended Industrialization fire several items at once. Only take pots that are the same, and remember their shape. */
@Pseudo
@Mixin(value = MultipliedCrafterComponent.class, remap = false)
public abstract class LargeFurnaceMixin extends AbstractModularCrafterComponent<RecipeHolder<MachineRecipe>> {
    @Unique private ItemStack primalpottery$fired = ItemStack.EMPTY;

    private LargeFurnaceMixin(MachineBlockEntity machine, CrafterComponent.Inventory inventory, ModularCrafterAccessBehavior behavior) {
        super(machine, inventory, behavior);
    }

    @Inject(method = "calculateMultiplier", at = @At("HEAD"), require = 0, remap = false)
    private void primalpottery$rememberPot(RecipeHolder<MachineRecipe> recipe, CallbackInfoReturnable<Integer> info) {
        if (IndustrialSmelting.firesPottery(recipe.value())) primalpottery$fired = IndustrialSmelting.fireFirst(inventory.getItemInputs());
    }

    @ModifyReturnValue(method = "calculateItemInputRecipeMultiplier", at = @At("RETURN"), require = 0, remap = false)
    private int primalpottery$takeSamePots(int multiplier, MachineRecipe recipe) {
        return IndustrialSmelting.firesPottery(recipe) ? Math.min(multiplier, IndustrialSmelting.countSame(inventory.getItemInputs())) : multiplier;
    }

    @ModifyExpressionValue(method = "canItemOutputsAllFit", at = @At(value = "FIELD", target = "Laztech/modern_industrialization/machines/recipe/MachineRecipe;itemOutputs:Ljava/util/List;"), require = 0, remap = false)
    private List<MachineRecipe.ItemOutput> primalpottery$fitShape(List<MachineRecipe.ItemOutput> outputs, MachineRecipe recipe) {
        return primalpottery$fired.isEmpty() || !IndustrialSmelting.firesPottery(recipe) ? outputs : IndustrialSmelting.output(primalpottery$fired);
    }

    @ModifyArg(method = "putItemOutputs(Lnet/minecraft/world/item/crafting/RecipeHolder;ZZ)Z", at = @At(value = "INVOKE", target = "Lnet/swedz/tesseract/neoforge/compat/mi/helper/CrafterComponentHelper;putItemOutputs(Laztech/modern_industrialization/machines/recipe/MachineRecipe;ZZLnet/swedz/tesseract/neoforge/compat/mi/component/craft/ModularCrafterAccessBehavior;Laztech/modern_industrialization/machines/components/CrafterComponent$Inventory;I)Z"),
            index = 0, require = 0, remap = false)
    private MachineRecipe primalpottery$keepShape(MachineRecipe recipe) {
        if (primalpottery$fired.isEmpty() || !IndustrialSmelting.firesPottery(recipe)) return recipe;
        MachineRecipe fired = MachineRecipeInvoker.primalpottery$create((MachineRecipeType) recipe.getType());
        fired.itemOutputs = IndustrialSmelting.output(primalpottery$fired);
        return fired;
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

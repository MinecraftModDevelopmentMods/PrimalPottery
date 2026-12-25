package net.modcrafters.minecraft.primalpottery.forge;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;

public final class FirePotteryRecipe extends SmeltingRecipe {
    private FirePotteryRecipe(ResourceLocation id) {
        super(id, "", CookingBookCategory.MISC, Ingredient.of(PrimalPotteryForge.RAW.get()),
                new ItemStack(PrimalPotteryForge.ITEM.get()), 0.1F, 200);
    }

    @Override public ItemStack assemble(Container furnace, RegistryAccess registries) {
        ItemStack fired = fired(furnace.getItem(0));
        // Forge's furnace compares item IDs before growing an occupied output slot.
        ItemStack output = furnace.getContainerSize() > 2 ? furnace.getItem(2) : ItemStack.EMPTY;
        return output.isEmpty() || ItemStack.isSameItemSameTags(output, fired) ? fired : ItemStack.EMPTY;
    }

    /** For machines that hand out a recipe's fixed result: fires {@code input} instead when it is raw pottery. */
    public static ItemStack preserveProfile(ItemStack result, ItemStack input) {
        return input.is(PrimalPotteryForge.RAW.get()) && result.is(PrimalPotteryForge.ITEM.get()) ? fired(input) : result;
    }

    /** The same, for machines that only compare item types: nothing while {@code output} holds anything but the same pot. */
    public static ItemStack preserveProfile(ItemStack result, ItemStack input, ItemStack output) {
        ItemStack fired = preserveProfile(result, input);
        return fired == result || output.isEmpty() || ItemStack.isSameItemSameTags(output, fired) ? fired : ItemStack.EMPTY;
    }

    private static ItemStack fired(ItemStack raw) {
        ItemStack fired = new ItemStack(PrimalPotteryForge.ITEM.get());
        if (raw.hasTag()) fired.setTag(raw.getTag().copy());
        return fired;
    }

    // Special: the result depends on the input. Machines that skip such recipes leave the raw pot alone instead of losing its shape.
    @Override public boolean isSpecial() { return true; }

    @Override public RecipeSerializer<?> getSerializer() { return PrimalPotteryForge.FIRING.get(); }

    public static final class Serializer implements RecipeSerializer<FirePotteryRecipe> {
        public FirePotteryRecipe fromJson(ResourceLocation id, JsonObject json) { return new FirePotteryRecipe(id); }
        public FirePotteryRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) { return new FirePotteryRecipe(id); }
        public void toNetwork(FriendlyByteBuf buffer, FirePotteryRecipe recipe) {}
    }
}

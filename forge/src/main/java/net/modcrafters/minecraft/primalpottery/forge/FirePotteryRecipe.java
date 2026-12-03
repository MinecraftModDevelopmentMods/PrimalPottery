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
        ItemStack fired = new ItemStack(PrimalPotteryForge.ITEM.get());
        ItemStack raw = furnace.getItem(0);
        if (raw.hasTag()) fired.setTag(raw.getTag().copy());
        return fired;
    }

    @Override public RecipeSerializer<?> getSerializer() { return PrimalPotteryForge.FIRING.get(); }

    public static final class Serializer implements RecipeSerializer<FirePotteryRecipe> {
        public FirePotteryRecipe fromJson(ResourceLocation id, JsonObject json) { return new FirePotteryRecipe(id); }
        public FirePotteryRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) { return new FirePotteryRecipe(id); }
        public void toNetwork(FriendlyByteBuf buffer, FirePotteryRecipe recipe) {}
    }
}

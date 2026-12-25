package net.modcrafters.minecraft.primalpottery.forge.compat;

import com.google.gson.JsonObject;
import mekanism.api.recipes.ItemStackToItemStackRecipe;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.modcrafters.minecraft.primalpottery.forge.FirePotteryRecipe;
import net.modcrafters.minecraft.primalpottery.forge.PrimalPotteryForge;

/** Mekanism skips special furnace recipes. Its own kind can read the input, so the pot keeps its shape and dye.
 * Only load this class when Mekanism is installed. */
public final class MekanismSmelting extends ItemStackToItemStackRecipe {
    private static final ResourceLocation SMELTING = new ResourceLocation("mekanism", "smelting");

    private MekanismSmelting(ResourceLocation id) {
        super(id, IngredientCreatorAccess.item().from(PrimalPotteryForge.RAW.get()), new ItemStack(PrimalPotteryForge.ITEM.get()));
    }

    @Override public ItemStack getOutput(ItemStack input) { return FirePotteryRecipe.preserveProfile(super.getOutput(input), input); }

    @Override public RecipeType<?> getType() { return BuiltInRegistries.RECIPE_TYPE.get(SMELTING); }

    @Override public RecipeSerializer<?> getSerializer() { return PrimalPotteryForge.MEKANISM_SMELTING.get(); }

    @Override public void write(FriendlyByteBuf buffer) {}

    public static final class Serializer implements RecipeSerializer<MekanismSmelting> {
        public MekanismSmelting fromJson(ResourceLocation id, JsonObject json) { return new MekanismSmelting(id); }
        public MekanismSmelting fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) { return new MekanismSmelting(id); }
        public void toNetwork(FriendlyByteBuf buffer, MekanismSmelting recipe) {}
    }
}

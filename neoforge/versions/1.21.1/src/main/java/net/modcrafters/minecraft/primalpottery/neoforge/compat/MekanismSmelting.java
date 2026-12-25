package net.modcrafters.minecraft.primalpottery.neoforge.compat;

import com.mojang.serialization.MapCodec;
import mekanism.api.recipes.basic.BasicSmeltingRecipe;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.modcrafters.minecraft.primalpottery.item.ModItems;
import net.modcrafters.minecraft.primalpottery.recipe.FirePotteryRecipe;

/** Mekanism skips special furnace recipes. Its own kind can read the input, so the pot keeps its shape and dye.
 * Only load this class when Mekanism is installed. */
public final class MekanismSmelting extends BasicSmeltingRecipe {
    // Built on first use: Mekanism's recipe types aren't registered yet when serializers are.
    public static final RecipeSerializer<BasicSmeltingRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public MapCodec<BasicSmeltingRecipe> codec() {
            return MapCodec.unit(MekanismSmelting::new);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, BasicSmeltingRecipe> streamCodec() {
            return StreamCodec.of((buffer, recipe) -> {}, buffer -> new MekanismSmelting());
        }
    };

    private MekanismSmelting() {
        super(IngredientCreatorAccess.item().from(ModItems.RAW_POTTERY), new ItemStack(ModItems.POTTERY));
    }

    @Override
    public ItemStack getOutput(ItemStack input) {
        return FirePotteryRecipe.preserveProfile(super.getOutput(input), input);
    }

    @Override
    public RecipeSerializer<BasicSmeltingRecipe> getSerializer() {
        return SERIALIZER;
    }
}

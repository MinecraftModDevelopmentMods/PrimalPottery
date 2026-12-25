package net.modcrafters.minecraft.primalpottery.recipe;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
//? if >=26.1
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.modcrafters.minecraft.primalpottery.item.ModItems;
import net.modcrafters.minecraft.primalpottery.item.PotteryItem;
import net.modcrafters.minecraft.primalpottery.pottery.VesselContents;
//? if >=1.21
import net.minecraft.world.item.crafting.SingleRecipeInput;

/** Smelts raw pottery, dyed or not, into the fired item. The parent result is never used. */
public final class FirePotteryRecipe extends SmeltingRecipe {
    public static final FirePotteryRecipe INSTANCE = new FirePotteryRecipe();
    //? if >=26.1 {
    public static final RecipeSerializer<FirePotteryRecipe> SERIALIZER = new RecipeSerializer<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE));
    //?} else {
    /*public static final RecipeSerializer<FirePotteryRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public MapCodec<FirePotteryRecipe> codec() {
            return MapCodec.unit(INSTANCE);
        }

        @Override
        public StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, FirePotteryRecipe> streamCodec() {
            return StreamCodec.unit(INSTANCE);
        }
    };
    *///?}

    //? if >=26.1 {
    private FirePotteryRecipe() {
        super(
                new Recipe.CommonInfo(false),
                new CookingBookInfo(net.minecraft.world.item.crafting.CookingBookCategory.MISC, ""),
                Ingredient.of(ModItems.RAW_POTTERY),
                new net.minecraft.world.item.ItemStackTemplate(ModItems.POTTERY),
                0.1F,
                200
        );
    }
    //?} else {
    /*private FirePotteryRecipe() {
        super(
                "",
                net.minecraft.world.item.crafting.CookingBookCategory.MISC,
                Ingredient.of(ModItems.RAW_POTTERY),
                new ItemStack(ModItems.POTTERY),
                0.1F,
                200
        );
    }
    *///?}

    //? if >=26.1 {
    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return input.item().is(ModItems.RAW_POTTERY);
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input) {
        return fired(input.item());
    }
    //?} elif >=1.21 {
    /*@Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return input.item().is(ModItems.RAW_POTTERY);
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, net.minecraft.core.HolderLookup.Provider registries) {
        return fired(input.item());
    }
    *///?} else {
    /*@Override
    public boolean matches(net.minecraft.world.Container input, Level level) {
        return input.getItem(0).is(ModItems.RAW_POTTERY);
    }

    @Override
    public ItemStack assemble(net.minecraft.world.Container input, net.minecraft.core.HolderLookup.Provider registries) {
        return fired(input.getItem(0));
    }
    *///?}

    @Override
    public boolean isSpecial() {
        return true;
    }

    //? if >=26.1 {
    @Override
    @SuppressWarnings("unchecked")
    public RecipeSerializer<SmeltingRecipe> getSerializer() {
        return (RecipeSerializer<SmeltingRecipe>) (RecipeSerializer<?>) SERIALIZER;
    }
    //?} else {
    /*@Override
    public RecipeSerializer<FirePotteryRecipe> getSerializer() {
        return SERIALIZER;
    }
    *///?}

    /** For machines that hand out a recipe's fixed result: fires {@code input} instead when it is raw pottery. */
    public static ItemStack preserveProfile(ItemStack result, ItemStack input) {
        return input.is(ModItems.RAW_POTTERY) && result.is(ModItems.POTTERY) ? fired(input) : result;
    }

    /** The same, for machines that only compare item types: nothing while {@code output} holds anything but the same pot. */
    public static ItemStack preserveProfile(ItemStack result, ItemStack input, ItemStack output) {
        ItemStack fired = preserveProfile(result, input);
        return fired == result || output.isEmpty() || ItemStack.isSameItemSameComponents(output, fired) ? fired : ItemStack.EMPTY;
    }

    private static ItemStack fired(ItemStack raw) {
        return PotteryItem.stack(PotteryItem.read(raw), VesselContents.EMPTY, false, PotteryItem.dye(raw));
    }
}

package net.modcrafters.minecraft.primalpottery.forge.compat;

import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.modcrafters.minecraft.primalpottery.forge.FirePotteryRecipe;

/** JEI hides special recipes, and firing is one so that other mods leave raw pots alone. Show it as a plain furnace recipe. */
@JeiPlugin
public final class JeiFiring implements IModPlugin {
    @Override public ResourceLocation getPluginUid() { return new ResourceLocation("primalpottery", "firing"); }

    @Override public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        for (var recipe : level.getRecipeManager().getAllRecipesFor(RecipeType.SMELTING)) {
            if (!(recipe instanceof FirePotteryRecipe)) continue;
            registration.addRecipes(RecipeTypes.SMELTING, List.of(new SmeltingRecipe(recipe.getId(), recipe.getGroup(), recipe.category(),
                    recipe.getIngredients().get(0), recipe.getResultItem(level.registryAccess()), recipe.getExperience(), recipe.getCookingTime())));
        }
    }
}

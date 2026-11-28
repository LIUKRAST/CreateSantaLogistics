package net.liukrast.santa.jei;

import mezz.jei.api.recipe.RecipeType;
import net.liukrast.santa.Santa;
import net.liukrast.santa.world.item.crafting.RoboElfTradingRecipe;
import net.liukrast.santa.world.item.crafting.SantaClausTradingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

public class SantaJEIRecipeTypes {
    private SantaJEIRecipeTypes() {}

    public static final RecipeType<RecipeHolder<RoboElfTradingRecipe>> ROBO_ELF_TRADING =
            RecipeType.createRecipeHolderType(Santa.CONSTANTS.id("robo_elf_trading"));

    public static final RecipeType<RecipeHolder<SantaClausTradingRecipe>> SANTA_CLAUS_TRADING =
            RecipeType.createRecipeHolderType(Santa.CONSTANTS.id("santa_claus_trading"));
}

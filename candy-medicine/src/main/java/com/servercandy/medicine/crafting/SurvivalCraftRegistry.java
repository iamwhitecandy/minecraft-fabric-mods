package com.servercandy.medicine.crafting;

import com.servercandy.medicine.CandyMedicineMod;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SurvivalCraftRegistry {
    private static final List<SurvivalRecipe> RECIPES = new ArrayList<>();

    public static void init() {
        RECIPES.clear();

        RECIPES.add(new SurvivalRecipe(
                "tear_leather_chestplate",
                "Разорвать кожаную куртку",
                "Разорвать куртку на 4 чистые тканевые тряпки для перевязки кровотечений.",
                List.of(new SurvivalRecipe.Ingredient(Items.LEATHER_CHESTPLATE, 1)),
                new ItemStack(CandyMedicineMod.RAG, 4)
        ));

        RECIPES.add(new SurvivalRecipe(
                "tear_leather_leggings",
                "Разорвать кожаные штаны",
                "Разорвать штаны на 3 тканевые тряпки.",
                List.of(new SurvivalRecipe.Ingredient(Items.LEATHER_LEGGINGS, 1)),
                new ItemStack(CandyMedicineMod.RAG, 3)
        ));

        RECIPES.add(new SurvivalRecipe(
                "tear_leather_helmet",
                "Разорвать кожаную шапку",
                "Разорвать шапку на 2 тканевые тряпки.",
                List.of(new SurvivalRecipe.Ingredient(Items.LEATHER_HELMET, 1)),
                new ItemStack(CandyMedicineMod.RAG, 2)
        ));

        RECIPES.add(new SurvivalRecipe(
                "tear_leather_boots",
                "Разорвать кожаные сапоги",
                "Разорвать сапоги на 2 тканевые тряпки.",
                List.of(new SurvivalRecipe.Ingredient(Items.LEATHER_BOOTS, 1)),
                new ItemStack(CandyMedicineMod.RAG, 2)
        ));

        RECIPES.add(new SurvivalRecipe(
                "craft_splint",
                "Медицинская шина",
                "Собрать шину для лечения переломов из стерильного бинта и тканевой тряпки.",
                List.of(
                        new SurvivalRecipe.Ingredient(CandyMedicineMod.BANDAGE, 1),
                        new SurvivalRecipe.Ingredient(CandyMedicineMod.RAG, 1)
                ),
                new ItemStack(CandyMedicineMod.SPLINT, 1)
        ));
    }

    public static List<SurvivalRecipe> getRecipes() {
        if (RECIPES.isEmpty()) {
            init();
        }
        return Collections.unmodifiableList(RECIPES);
    }

    public static SurvivalRecipe getRecipe(String id) {
        for (SurvivalRecipe r : getRecipes()) {
            if (r.getId().equals(id)) {
                return r;
            }
        }
        return null;
    }
}

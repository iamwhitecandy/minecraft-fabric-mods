package com.servercandy.medicine.crafting;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public class SurvivalRecipe {
    public static class Ingredient {
        public final Item item;
        public final int count;
        public final String optionalItemId; // For optional items from other mods (e.g. toughasnails)

        public Ingredient(Item item, int count) {
            this.item = item;
            this.count = count;
            this.optionalItemId = null;
        }

        public Ingredient(String optionalItemId, int count) {
            this.item = null;
            this.count = count;
            this.optionalItemId = optionalItemId;
        }

        public Item resolveItem() {
            if (item != null) return item;
            if (optionalItemId != null) {
                Identifier id = Identifier.tryParse(optionalItemId);
                if (id != null && Registries.ITEM.containsId(id)) {
                    return Registries.ITEM.get(id);
                }
            }
            return null;
        }
    }

    private final String id;
    private final String title;
    private final String description;
    private final List<Ingredient> ingredients;
    private final ItemStack result;

    public SurvivalRecipe(String id, String title, String description, List<Ingredient> ingredients, ItemStack result) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.ingredients = ingredients;
        this.result = result;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public List<Ingredient> getIngredients() {
        return ingredients;
    }

    public ItemStack getResult() {
        return result.copy();
    }

    public boolean canCraft(PlayerEntity player) {
        for (Ingredient ing : ingredients) {
            Item required = ing.resolveItem();
            if (required == null) return false;
            int found = 0;
            for (int i = 0; i < player.getInventory().size(); i++) {
                ItemStack stack = player.getInventory().getStack(i);
                if (!stack.isEmpty() && stack.isOf(required)) {
                    found += stack.getCount();
                }
            }
            if (found < ing.count) {
                return false;
            }
        }
        return true;
    }

    public int getAvailableCount(PlayerEntity player, Ingredient ing) {
        Item required = ing.resolveItem();
        if (required == null) return 0;
        int found = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty() && stack.isOf(required)) {
                found += stack.getCount();
            }
        }
        return found;
    }

    public boolean executeCraft(PlayerEntity player) {
        if (!canCraft(player)) return false;

        for (Ingredient ing : ingredients) {
            Item required = ing.resolveItem();
            int needed = ing.count;
            for (int i = 0; i < player.getInventory().size() && needed > 0; i++) {
                ItemStack stack = player.getInventory().getStack(i);
                if (!stack.isEmpty() && stack.isOf(required)) {
                    int take = Math.min(stack.getCount(), needed);
                    stack.decrement(take);
                    needed -= take;
                }
            }
        }

        ItemStack output = getResult();
        if (!player.getInventory().insertStack(output)) {
            player.dropItem(output, false);
        }
        return true;
    }
}

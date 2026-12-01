package com.example.backpack.item;

import com.example.backpack.BackpackMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

public class ModItems {

    public static final BackpackItem SMALL_BACKPACK  = new BackpackItem(BackpackTier.SMALL);
    public static final BackpackItem MEDIUM_BACKPACK = new BackpackItem(BackpackTier.MEDIUM);
    public static final BackpackItem LARGE_BACKPACK  = new BackpackItem(BackpackTier.LARGE);

    public static void register() {
        Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath(BackpackMod.MOD_ID, "small_backpack"),
                SMALL_BACKPACK);
        Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath(BackpackMod.MOD_ID, "medium_backpack"),
                MEDIUM_BACKPACK);
        Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath(BackpackMod.MOD_ID, "large_backpack"),
                LARGE_BACKPACK);
    }
}

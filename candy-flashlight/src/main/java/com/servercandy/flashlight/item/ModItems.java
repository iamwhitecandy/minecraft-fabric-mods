package com.servercandy.flashlight.item;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModItems {
    public static final String MOD_ID = "candy_flashlight";

    public static final FlashlightItem FLASHLIGHT = register("flashlight", new FlashlightItem(new Item.Settings()));
    public static final NvgItem NVG = register("nvg", new NvgItem(new Item.Settings()));
    public static final BatteryItem BATTERY = register("battery", new BatteryItem(new Item.Settings()));

    private static <T extends Item> T register(String id, T item) {
        return Registry.register(Registries.ITEM, Identifier.of(MOD_ID, id), item);
    }

    public static void registerModItems() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> {
            entries.add(FLASHLIGHT);
            entries.add(NVG);
            entries.add(BATTERY);
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            entries.add(FLASHLIGHT);
            entries.add(NVG);
        });
    }
}

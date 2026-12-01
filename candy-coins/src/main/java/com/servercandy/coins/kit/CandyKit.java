package com.servercandy.coins.kit;

import net.minecraft.item.ItemStack;

import java.util.List;

public class CandyKit {
    private final String id;
    private final String name;
    private final String permission;
    private final long cooldownSeconds;
    private final ItemStack icon;
    private final List<String> description;
    private final List<ItemStack> items;

    public CandyKit(String id, String name, String permission, long cooldownSeconds, ItemStack icon, List<String> description, List<ItemStack> items) {
        this.id = id;
        this.name = name;
        this.permission = permission;
        this.cooldownSeconds = cooldownSeconds;
        this.icon = icon;
        this.description = description;
        this.items = items;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPermission() {
        return permission;
    }

    public long getCooldownSeconds() {
        return cooldownSeconds;
    }

    public ItemStack getIcon() {
        return icon.copy();
    }

    public List<String> getDescription() {
        return description;
    }

    public List<ItemStack> getItems() {
        return items.stream().map(ItemStack::copy).toList();
    }
}

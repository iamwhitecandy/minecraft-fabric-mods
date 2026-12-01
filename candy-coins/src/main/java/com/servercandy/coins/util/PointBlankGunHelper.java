package com.servercandy.coins.util;

import net.minecraft.component.ComponentType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class PointBlankGunHelper {
    private static ComponentType<NbtCompound> customTagComponent;
    private static ComponentType<Long> tsComponent;
    private static boolean initialized = false;

    private static final Map<String, Integer> CAPACITY_MAP = new HashMap<>();

    static {
        CAPACITY_MAP.put("m9", 15);
        CAPACITY_MAP.put("m1911a1", 7);
        CAPACITY_MAP.put("glock17", 17);
        CAPACITY_MAP.put("glock18", 19);
        CAPACITY_MAP.put("p30l", 15);
        CAPACITY_MAP.put("mk23", 12);
        CAPACITY_MAP.put("deserteagle", 7);

        CAPACITY_MAP.put("m870", 6);
        CAPACITY_MAP.put("m590", 8);
        CAPACITY_MAP.put("spas12", 8);
        CAPACITY_MAP.put("citoricxs", 2);
        CAPACITY_MAP.put("aa12", 20);

        CAPACITY_MAP.put("mp5", 30);
        CAPACITY_MAP.put("ump45", 25);
        CAPACITY_MAP.put("vector", 30);

        CAPACITY_MAP.put("ak74", 30);
        CAPACITY_MAP.put("ak47", 30);
        CAPACITY_MAP.put("ak12", 30);
        CAPACITY_MAP.put("an94", 30);
        CAPACITY_MAP.put("m4a1", 30);
        CAPACITY_MAP.put("aug", 30);
        CAPACITY_MAP.put("aughbar", 42);
        CAPACITY_MAP.put("g36c", 30);
        CAPACITY_MAP.put("g36k", 30);
        CAPACITY_MAP.put("hk416", 30);
        CAPACITY_MAP.put("scarl", 30);
        CAPACITY_MAP.put("mk14ebr", 20);
        CAPACITY_MAP.put("g3", 20);
        CAPACITY_MAP.put("g41", 30);
        CAPACITY_MAP.put("ar57", 50);

        CAPACITY_MAP.put("l96a1", 5);
        CAPACITY_MAP.put("sl8", 10);
        CAPACITY_MAP.put("m249", 100);
        CAPACITY_MAP.put("gm6lynx", 5);
        CAPACITY_MAP.put("c14", 5);
        CAPACITY_MAP.put("ballista", 5);
    }

    @SuppressWarnings("unchecked")
    private static void ensureInit() {
        if (initialized) return;
        initialized = true;
        ComponentType<?> ct = Registries.DATA_COMPONENT_TYPE.get(Identifier.of("pointblank", "custom_tag"));
        if (ct != null) {
            customTagComponent = (ComponentType<NbtCompound>) ct;
        }
        ComponentType<?> ts = Registries.DATA_COMPONENT_TYPE.get(Identifier.of("pointblank", "ts"));
        if (ts != null) {
            tsComponent = (ComponentType<Long>) ts;
        }
    }

    public static boolean isPointBlankGun(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        Identifier id = Registries.ITEM.getId(stack.getItem());
        if (id == null || !"pointblank".equals(id.getNamespace())) return false;
        return CAPACITY_MAP.containsKey(id.getPath().toLowerCase());
    }

    public static int getGunCapacity(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 30;
        Identifier id = Registries.ITEM.getId(stack.getItem());
        if (id != null) {
            Integer cap = CAPACITY_MAP.get(id.getPath().toLowerCase());
            if (cap != null) return cap;
        }
        return 30;
    }

    /**
     * Initializes gun with non-zero mid/lid, valid timestamp, and specific ammo count.
     * Crucially: DOES NOT use an empty "as" list (avoids NBT list codec issues).
     * Because mid/lid are non-zero, PointBlank will NOT add default attachments.
     * Because no attachment tags exist, the gun is completely clean without attachments.
     * Because ts is always set to currentTimeMillis, PointBlank's getTagAndTimestamp never throws NPE.
     */
    public static void prepareCleanGun(ItemStack stack, int ammo) {
        if (stack == null || stack.isEmpty()) return;
        ensureInit();
        if (customTagComponent == null) return;

        NbtCompound tag = stack.get(customTagComponent);
        if (tag == null) {
            tag = new NbtCompound();
        } else {
            tag = tag.copy();
        }

        UUID uuid = UUID.randomUUID();
        long mid = uuid.getMostSignificantBits();
        long lid = uuid.getLeastSignificantBits();
        if (mid == 0L) mid = 1L;
        if (lid == 0L) lid = 1L;

        tag.putLong("mid", mid);
        tag.putLong("lid", lid);
        tag.putInt("ammo", Math.max(0, ammo));

        tag.remove("as");
        tag.remove("ammox");
        tag.remove("sa");

        stack.set(customTagComponent, tag);
        if (tsComponent != null) {
            stack.set(tsComponent, System.currentTimeMillis());
        }
    }

    /**
     * Intercepts world ItemEntities (e.g. from zombies or mob drops).
     * If the gun is newly spawned (mid == 0 or absent), strips attachments and sets random loaded ammo.
     */
    public static void processWorldItemEntity(ItemEntity itemEntity) {
        if (itemEntity == null) return;
        ItemStack stack = itemEntity.getStack();
        if (!isPointBlankGun(stack)) return;

        ensureInit();
        if (customTagComponent == null) return;

        NbtCompound tag = stack.get(customTagComponent);
        if (tag != null && tag.contains("mid") && tag.getLong("mid") != 0L) {
            // Already initialized gun (e.g. dropped by a player), don't touch
            return;
        }

        int capacity = getGunCapacity(stack);
        int ammo;
        if (capacity <= 2) {
            ammo = ThreadLocalRandom.current().nextInt(1, capacity + 1);
        } else if (capacity <= 8) {
            ammo = ThreadLocalRandom.current().nextInt(2, capacity + 1);
        } else {
            int minAmmo = Math.max(3, (int) (capacity * 0.35));
            int maxAmmo = Math.min(capacity, (int) (capacity * 0.90));
            ammo = ThreadLocalRandom.current().nextInt(minAmmo, maxAmmo + 1);
        }

        prepareCleanGun(stack, ammo);
        itemEntity.setStack(stack);
    }
}
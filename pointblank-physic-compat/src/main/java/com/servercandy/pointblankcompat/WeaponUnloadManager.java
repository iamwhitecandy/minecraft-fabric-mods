package com.servercandy.pointblankcompat;

import com.vicmatskiv.pointblank.item.AmmoItem;
import com.vicmatskiv.pointblank.item.FireModeInstance;
import com.vicmatskiv.pointblank.item.GunItem;
import net.minecraft.class_1268; // Hand
import net.minecraft.class_1792; // Item
import net.minecraft.class_1799; // ItemStack
import net.minecraft.class_1802; // Items
import net.minecraft.class_2561; // Text
import net.minecraft.class_2960; // Identifier
import net.minecraft.class_3222; // ServerPlayerEntity
import net.minecraft.class_3417; // SoundEvents
import net.minecraft.class_7923; // Registries

public class WeaponUnloadManager {

    /**
     * Unloads PointBlank firearm in player's main hand, giving physical ammo to the inventory.
     * Also converts bugged ammodefault items to 9mm immediately.
     */
    public static boolean tryUnloadGun(class_3222 player) {
        class_1799 stack = player.method_6047(); // getMainHandStack()
        if (stack.method_7960()) return false; // isEmpty()

        class_2960 currentId = class_7923.field_41178.method_10221(stack.method_7909());
        if (currentId != null && currentId.method_12832().contains("ammodefault")) {
            int count = stack.method_7947();
            class_1792 ammo9mm = class_7923.field_41178.method_10223(class_2960.method_60655("pointblank", "ammo9mm"));
            if (ammo9mm != null && ammo9mm != class_1802.field_8162) {
                player.method_6122(class_1268.field_5808, new class_1799(ammo9mm, count));
                player.method_7353(class_2561.method_43470("§aПатроны конвертированы в 9mm!"), true);
                player.method_5783(class_3417.field_14627, 1.0f, 1.2f);
                return true;
            }
        }

        if (!(stack.method_7909() instanceof GunItem gunItem)) {
            return false;
        }

        FireModeInstance fireMode = GunItem.getFireModeInstance(stack);
        if (fireMode == null) return false;

        int ammo = GunItem.getAmmo(stack, fireMode);
        if (ammo <= 0) {
            player.method_7353(class_2561.method_43470("§e[PointBlank] Оружие уже разряжено!"), true);
            player.method_5783(class_3417.field_14984, 0.7f, 1.4f);
            return true;
        }

        class_1792 ammoItem = resolveAmmoItem(gunItem, fireMode, stack);
        if (ammoItem == null) {
            player.method_7353(class_2561.method_43470("§c[PointBlank] Не удалось определить подходящий калибр."), true);
            return true;
        }

        GunItem.setAmmo(stack, fireMode, 0);

        class_1799 ammoStack = new class_1799(ammoItem, ammo);
        player.method_31548().method_7398(ammoStack); // player.getInventory().offerOrDrop(ammoStack)

        player.method_5783(class_3417.field_14627, 1.0f, 1.2f);
        player.method_7353(class_2561.method_43470("§a[PointBlank] Оружие разряжено: +" + ammo + " шт. " + ammoItem.method_7848().getString()), true);
        return true;
    }

    private static class_1792 resolveAmmoItem(GunItem gunItem, FireModeInstance fireMode, class_1799 stack) {
        try {
            var list = gunItem.getCompatibleAmmo();
            if (list != null) {
                for (AmmoItem candidate : list) {
                    if (candidate != null) {
                        class_2960 id = class_7923.field_41178.method_10221(candidate);
                        if (id != null) {
                            String path = id.method_12832().toLowerCase();
                            if (!path.contains("creative") && !path.contains("default")) {
                                return candidate;
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        try {
            var list = fireMode.getActualAmmo();
            if (list != null) {
                for (AmmoItem candidate : list) {
                    if (candidate != null) {
                        class_2960 id = class_7923.field_41178.method_10221(candidate);
                        if (id != null) {
                            String path = id.method_12832().toLowerCase();
                            if (!path.contains("creative") && !path.contains("default")) {
                                return candidate;
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        try {
            AmmoItem candidate = fireMode.getAmmo();
            if (candidate != null) {
                class_2960 id = class_7923.field_41178.method_10221(candidate);
                if (id != null) {
                    String path = id.method_12832().toLowerCase();
                    if (!path.contains("creative") && !path.contains("default")) {
                        return candidate;
                    }
                }
            }
        } catch (Throwable ignored) {}

        try {
            class_2960 gunId = class_7923.field_41178.method_10221(gunItem);
            if (gunId != null) {
                class_1792 fallback = getFallbackAmmo(gunId.method_12832().toLowerCase());
                if (fallback != null) return fallback;
            }
        } catch (Throwable ignored) {}

        return null;
    }

    private static class_1792 getFallbackAmmo(String lower) {
        String ammoName = null;
        if (lower.contains("glock") || lower.contains("m9") || lower.contains("mp5") || lower.contains("tmp")
                || lower.contains("p30l") || lower.contains("ro635") || lower.contains("mp18") || lower.contains("mp_18")) {
            ammoName = "ammo9mm";
        } else if (lower.contains("1911") || lower.contains("ump45") || lower.contains("vector")) {
            ammoName = "ammo45acp";
        } else if (lower.contains("mp7")) {
            ammoName = "ammo46";
        } else if (lower.contains("p90") || lower.contains("ar57") || lower.contains("five_seven")) {
            ammoName = "ammo57";
        } else if (lower.contains("deagle") || lower.contains("deserteagle")) {
            ammoName = "ammo50ae";
        } else if (lower.contains("rhino") || lower.contains("357")) {
            ammoName = "ammo357";
        } else if (lower.contains("ak74") || lower.contains("an94") || lower.contains("ak12")) {
            ammoName = "ammo545";
        } else if (lower.contains("ak47") || lower.contains("repeater") || lower.contains("vpo136")) {
            ammoName = "ammo762";
        } else if (lower.contains("m4") || lower.contains("m16") || lower.contains("hk416") || lower.contains("scar")
                || lower.contains("g36") || lower.contains("aug") || lower.contains("g41") || lower.contains("ar15")
                || lower.contains("tx15") || lower.contains("mini14") || lower.contains("mk12")) {
            ammoName = "ammo556";
        } else if (lower.contains("g3") || lower.contains("mk14") || lower.contains("uar10") || lower.contains("xm3")
                || lower.contains("sl8") || lower.contains("vpo101") || lower.contains("m14") || lower.contains("cz550")
                || lower.contains("m700") || lower.contains("308")) {
            ammoName = "ammo762x51";
        } else if (lower.contains("xm7") || lower.contains("68")) {
            ammoName = "ammo68";
        } else if (lower.contains("l96") || lower.contains("c14") || lower.contains("wa2000") || lower.contains("ballista")) {
            ammoName = "ammo338lapua";
        } else if (lower.contains("gm6") || lower.contains("minigun") || lower.contains("m134") || lower.contains("50bmg")) {
            ammoName = "ammo50bmg";
        } else if (lower.contains("870") || lower.contains("590") || lower.contains("spas") || lower.contains("1014")
                || lower.contains("aa12") || lower.contains("citori") || lower.contains("hs12") || lower.contains("izh43")
                || lower.contains("toz106")) {
            ammoName = "ammo12gauge";
        } else if (lower.contains("luger") || lower.contains("cz457") || lower.contains("american180") || lower.contains("22lr")) {
            ammoName = "22lr";
        } else if (lower.contains("cz527") || lower.contains("ruger")) {
            ammoName = "222rem";
        } else if (lower.contains("vpo209") || lower.contains("366")) {
            ammoName = "366tkm";
        } else if (lower.contains("derringer")) {
            ammoName = "45mmplomb";
        } else if (lower.contains("win70") || lower.contains("300win")) {
            ammoName = "300win";
        } else if (lower.contains("m32")) {
            ammoName = "grenade40mm";
        } else if (lower.contains("smaw")) {
            ammoName = "smaw_rocket";
        } else if (lower.contains("at4")) {
            ammoName = "at4_rocket";
        } else if (lower.contains("javelin")) {
            ammoName = "javelin_rocket";
        }

        if (ammoName != null) {
            class_2960 id = class_2960.method_60655("pointblank", ammoName);
            if (class_7923.field_41178.method_10250(id)) {
                class_1792 item = class_7923.field_41178.method_10223(id);
                if (item != class_1802.field_8162) return item;
            }
        }
        return null;
    }
}

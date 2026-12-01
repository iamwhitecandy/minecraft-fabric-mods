package com.servercandy.medicine.util;

import net.minecraft.entity.player.PlayerEntity;

import java.lang.reflect.Method;

public class ThirstHelperCompat {
    private static Method getThirstMethod = null;
    private static Method addExhaustionMethod = null;
    private static Method getThirstValMethod = null;
    private static boolean initialized = false;

    private static void init() {
        if (!initialized) {
            initialized = true;
            try {
                Class<?> helperClass = Class.forName("toughasnails.api.thirst.ThirstHelper");
                getThirstMethod = helperClass.getMethod("getThirst", PlayerEntity.class);
                Class<?> iThirstClass = Class.forName("toughasnails.api.thirst.IThirst");
                addExhaustionMethod = iThirstClass.getMethod("addExhaustion", float.class);
                getThirstValMethod = iThirstClass.getMethod("getThirst");
            } catch (Throwable ignored) {
                getThirstMethod = null;
                addExhaustionMethod = null;
                getThirstValMethod = null;
            }
        }
    }

    public static void addThirstExhaustion(PlayerEntity player, float amount) {
        init();
        if (getThirstMethod != null && addExhaustionMethod != null) {
            try {
                Object thirst = getThirstMethod.invoke(null, player);
                if (thirst != null) {
                    addExhaustionMethod.invoke(thirst, amount);
                }
            } catch (Throwable ignored) {}
        }
    }

    public static int getThirst(PlayerEntity player) {
        init();
        if (getThirstMethod != null && getThirstValMethod != null) {
            try {
                Object thirst = getThirstMethod.invoke(null, player);
                if (thirst != null) {
                    return (int) getThirstValMethod.invoke(thirst);
                }
            } catch (Throwable ignored) {}
        }
        return 20;
    }
}

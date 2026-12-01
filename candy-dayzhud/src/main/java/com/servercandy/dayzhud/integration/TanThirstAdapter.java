package com.servercandy.dayzhud.integration;

import net.minecraft.entity.player.PlayerEntity;
import java.lang.reflect.Method;

public class TanThirstAdapter {
    private static Method getThirstMethod;
    private static Method getThirstValueMethod;
    private static Method isThirstEnabledMethod;
    private static boolean initialized = false;

    private static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        try {
            Class<?> helperClass = Class.forName("toughasnails.api.thirst.ThirstHelper");
            for (Method m : helperClass.getMethods()) {
                if ("getThirst".equals(m.getName()) && m.getParameterCount() == 1) {
                    m.setAccessible(true);
                    getThirstMethod = m;
                } else if ("isThirstEnabled".equals(m.getName()) && m.getParameterCount() == 0) {
                    m.setAccessible(true);
                    isThirstEnabledMethod = m;
                }
            }

            Class<?> thirstInterface = Class.forName("toughasnails.api.thirst.IThirst");
            for (Method m : thirstInterface.getMethods()) {
                if ("getThirst".equals(m.getName()) && m.getParameterCount() == 0) {
                    m.setAccessible(true);
                    getThirstValueMethod = m;
                    break;
                }
            }
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    public static float getThirstLevel(PlayerEntity player) {
        try {
            init();
            if (isThirstEnabledMethod != null) {
                Object enabled = isThirstEnabledMethod.invoke(null);
                if (Boolean.FALSE.equals(enabled)) {
                    return 1.0f;
                }
            }
            if (getThirstMethod != null && getThirstValueMethod != null) {
                Object thirstObj = getThirstMethod.invoke(null, player);
                if (thirstObj != null) {
                    Object val = getThirstValueMethod.invoke(thirstObj);
                    if (val instanceof Number num) {
                        return Math.max(0.0f, Math.min(1.0f, num.floatValue() / 20.0f));
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return 1.0f;
    }
}

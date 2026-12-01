package com.servercandy.dayzhud.integration;

import net.minecraft.entity.player.PlayerEntity;
import java.lang.reflect.Method;

public class TanTemperatureAdapter {
    private static Method getTemperatureForPlayerMethod;
    private static Method isTemperatureEnabledMethod;
    private static boolean initialized = false;

    private static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        try {
            Class<?> helperClass = Class.forName("toughasnails.api.temperature.TemperatureHelper");
            for (Method m : helperClass.getMethods()) {
                if ("getTemperatureForPlayer".equals(m.getName()) && m.getParameterCount() == 1) {
                    m.setAccessible(true);
                    getTemperatureForPlayerMethod = m;
                } else if ("isTemperatureEnabled".equals(m.getName()) && m.getParameterCount() == 0) {
                    m.setAccessible(true);
                    isTemperatureEnabledMethod = m;
                }
            }
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    /**
     * Returns:
     * -2: ICY (Freezing)
     * -1: COLD
     *  0: NEUTRAL (Comfortable)
     * +1: WARM
     * +2: HOT (Hyperthermia)
     */
    public static int getPlayerTemperature(PlayerEntity player) {
        try {
            init();
            if (isTemperatureEnabledMethod != null) {
                Object enabled = isTemperatureEnabledMethod.invoke(null);
                if (Boolean.FALSE.equals(enabled)) {
                    return 0;
                }
            }
            if (getTemperatureForPlayerMethod != null) {
                Object tempLevelObj = getTemperatureForPlayerMethod.invoke(null, player);
                if (tempLevelObj instanceof Enum<?> enumVal) {
                    String name = enumVal.name();
                    return switch (name) {
                        case "ICY" -> -2;
                        case "COLD" -> -1;
                        case "WARM" -> 1;
                        case "HOT" -> 2;
                        default -> 0; // NEUTRAL
                    };
                }
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }
}

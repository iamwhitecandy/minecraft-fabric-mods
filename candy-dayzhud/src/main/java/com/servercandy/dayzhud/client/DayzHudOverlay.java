package com.servercandy.dayzhud.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.servercandy.dayzhud.config.DayzHudConfig;
import com.servercandy.dayzhud.integration.ThirstDataProvider;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

public class DayzHudOverlay {
    public static final Identifier TEXTURE = Identifier.of("candy_dayzhud", "textures/gui/dayz_icons.png");
    private static final int TEX_SIZE = 128;
    private static final int ICON_SIZE = 16;
    private static final int SPACING = 5;

    private static float lastHealth = -1;
    private static float lastFood = -1;
    private static float lastThirst = -1;
    private static int healthRate = 0; // -3 to +3
    private static int foodRate = 0;
    private static int thirstRate = 0;
    private static long lastSampleTime = 0;

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntity player = client.player;

        if (player == null || client.options.hudHidden) {
            return;
        }

        if (player.isSpectator() || player.isCreative()) {
            return;
        }

        DayzHudConfig config = DayzHudConfig.get();

        float maxHealth = Math.max(1.0f, player.getMaxHealth());
        float currentHealth = MathHelper.clamp(player.getHealth(), 0.0f, maxHealth);
        float hpRatio = currentHealth / maxHealth;

        float currentFood = MathHelper.clamp(player.getHungerManager().getFoodLevel(), 0, 20);
        float foodRatio = currentFood / 20.0f;

        float thirstRatio = MathHelper.clamp(ThirstDataProvider.getThirst(player), 0.0f, 1.0f);

        int armor = player.getArmor();
        float armorRatio = MathHelper.clamp(armor / 20.0f, 0.0f, 1.0f);

        updateRateOfChange(player, currentHealth, currentFood, thirstRatio);

        boolean isBleeding = checkBleeding(player);

        int tempLevel = com.servercandy.dayzhud.integration.TemperatureDataProvider.getTemperature(player);
        boolean showTemp = config.showTemperature && com.servercandy.dayzhud.integration.TemperatureDataProvider.isTanLoaded();
        if (showTemp && config.temperatureMode == DayzHudConfig.TempDisplayMode.AUTO_HIDE && tempLevel == 0) {
            showTemp = false; // Hidden when comfortable, zero clutter
        }

        int screenWidth = context.getScaledWindowWidth();
        int screenHeight = context.getScaledWindowHeight();

        boolean isVertical = (config.orientation == DayzHudConfig.Orientation.VERTICAL);

        boolean showArmor = config.showArmorWhenZero || armor > 0;
        int iconCount = 3; // Health, Food, Water
        if (showArmor) iconCount++;
        if (showTemp) iconCount++;

        int totalWidth;
        int totalHeight;
        if (isVertical) {
            totalWidth = ICON_SIZE;
            totalHeight = iconCount * ICON_SIZE + (iconCount - 1) * SPACING;
        } else {
            totalWidth = iconCount * ICON_SIZE + (iconCount - 1) * SPACING;
            totalHeight = ICON_SIZE;
        }

        int baseX = 0;
        int baseY = 0;

        switch (config.hudAnchor) {
            case BOTTOM_RIGHT -> {
                int rightMargin = isVertical ? 8 : 14;
                baseX = screenWidth - totalWidth - rightMargin + config.xOffset;
                baseY = screenHeight - totalHeight - 12 + config.yOffset;
            }
            case BOTTOM_CENTER -> {
                baseX = (screenWidth - totalWidth) / 2 + config.xOffset;
                baseY = screenHeight - (isVertical ? totalHeight + 12 : 48) + config.yOffset;
            }
            case BOTTOM_LEFT -> {
                baseX = 14 + config.xOffset;
                baseY = screenHeight - totalHeight - 12 + config.yOffset;
            }
            case TOP_RIGHT -> {
                int rightMargin = isVertical ? 8 : 14;
                baseX = screenWidth - totalWidth - rightMargin + config.xOffset;
                baseY = 14 + config.yOffset;
            }
        }

        boolean customScale = config.scale > 0.05f && Math.abs(config.scale - 1.0f) > 0.01f;
        if (customScale) {
            context.getMatrices().push();
            context.getMatrices().scale(config.scale, config.scale, 1.0f);
            baseX = (int) (baseX / config.scale);
            baseY = (int) (baseY / config.scale);
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        int curX = baseX;
        int curY = baseY;

        renderDayzIcon(context, curX, curY, 0, 16, hpRatio, true, config);
        if (config.showChevrons && healthRate != 0) {
            int chevX = isVertical ? curX - 11 : curX;
            int chevY = isVertical ? curY : curY - 7;
            renderChevron(context, chevX, chevY, healthRate);
        }
        if (isBleeding) {
            int bldX = isVertical ? curX - 11 : curX + 4;
            int bldY = isVertical ? curY : curY - 8;
            renderBleedDrop(context, bldX, bldY);
        }
        if (isVertical) curY += ICON_SIZE + SPACING; else curX += ICON_SIZE + SPACING;

        renderDayzIcon(context, curX, curY, 32, 48, foodRatio, false, config);
        if (config.showChevrons && foodRate != 0) {
            int chevX = isVertical ? curX - 11 : curX;
            int chevY = isVertical ? curY : curY - 7;
            renderChevron(context, chevX, chevY, foodRate);
        }
        if (isVertical) curY += ICON_SIZE + SPACING; else curX += ICON_SIZE + SPACING;

        renderDayzIcon(context, curX, curY, 64, 80, thirstRatio, false, config);
        if (config.showChevrons && thirstRate != 0) {
            int chevX = isVertical ? curX - 11 : curX;
            int chevY = isVertical ? curY : curY - 7;
            renderChevron(context, chevX, chevY, thirstRate);
        }
        if (isVertical) curY += ICON_SIZE + SPACING; else curX += ICON_SIZE + SPACING;

        if (showArmor) {
            renderArmorIcon(context, curX, curY, 96, 112, armorRatio, armor > 0, config);
            if (isVertical) curY += ICON_SIZE + SPACING; else curX += ICON_SIZE + SPACING;
        }

        if (showTemp) {
            renderTemperatureIcon(context, curX, curY, tempLevel, isVertical, config);
            if (isVertical) curY += ICON_SIZE + SPACING; else curX += ICON_SIZE + SPACING;
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();

        if (customScale) {
            context.getMatrices().pop();
        }
    }

    private static void renderDayzIcon(DrawContext context, int x, int y, int uEmpty, int uFill, float ratio, boolean isHealth, DayzHudConfig config) {
        if (config.showDarkBadgeBackground) {
            renderBadgeBox(context, x - 2, y - 2, ICON_SIZE + 4, ICON_SIZE + 4);
        }

        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 0.75f);
        context.drawTexture(TEXTURE, x, y, uEmpty, 0, ICON_SIZE, ICON_SIZE, TEX_SIZE, TEX_SIZE);

        int fillHeight = Math.round(ICON_SIZE * ratio);
        if (fillHeight > 0) {
            int yOffset = ICON_SIZE - fillHeight;

            float[] color = getStatColor(ratio, config.enableCriticalPulse);
            RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);

            context.drawTexture(TEXTURE, x, y + yOffset, uFill, yOffset, ICON_SIZE, fillHeight, TEX_SIZE, TEX_SIZE);
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void renderArmorIcon(DrawContext context, int x, int y, int uEmpty, int uFill, float ratio, boolean hasArmor, DayzHudConfig config) {
        if (config.showDarkBadgeBackground) {
            renderBadgeBox(context, x - 2, y - 2, ICON_SIZE + 4, ICON_SIZE + 4);
        }

        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 0.75f);
        context.drawTexture(TEXTURE, x, y, uEmpty, 0, ICON_SIZE, ICON_SIZE, TEX_SIZE, TEX_SIZE);

        if (hasArmor && ratio > 0.0f) {
            int fillHeight = Math.round(ICON_SIZE * ratio);
            if (fillHeight > 0) {
                int yOffset = ICON_SIZE - fillHeight;
                RenderSystem.setShaderColor(0.85f, 0.90f, 0.95f, 1.0f);
                context.drawTexture(TEXTURE, x, y + yOffset, uFill, yOffset, ICON_SIZE, fillHeight, TEX_SIZE, TEX_SIZE);
            }
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void renderTemperatureIcon(DrawContext context, int x, int y, int tempLevel, boolean isVertical, DayzHudConfig config) {
        boolean subtle = (tempLevel == 0 && config.temperatureMode == DayzHudConfig.TempDisplayMode.SUBTLE_ALWAYS);

        if (config.showDarkBadgeBackground && !subtle) {
            renderBadgeBox(context, x - 2, y - 2, ICON_SIZE + 4, ICON_SIZE + 4);
        }

        // Shivering jitter if freezing (DayZ hypothermia)
        if (tempLevel == -2) {
            int jitter = (int) ((System.currentTimeMillis() / 70) % 3) - 1;
            x += jitter;
        }

        float outlineAlpha = subtle ? 0.30f : 0.75f;
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, outlineAlpha);
        context.drawTexture(TEXTURE, x, y, 0, 32, ICON_SIZE, ICON_SIZE, TEX_SIZE, TEX_SIZE);

        int fillHeight;
        float[] color;
        int chevron = 0;

        switch (tempLevel) {
            case -2 -> { // ICY / Freezing
                fillHeight = 5;
                if (config.enableCriticalPulse) {
                    float sin = (float) (0.55 + 0.45 * Math.sin(System.currentTimeMillis() * 0.009));
                    color = new float[]{0.15f * sin, 0.50f * sin, 0.95f, 1.0f};
                } else {
                    color = new float[]{0.20f, 0.60f, 0.95f, 1.0f};
                }
                chevron = -2;
            }
            case -1 -> { // COLD
                fillHeight = 8;
                color = new float[]{0.50f, 0.80f, 0.95f, 0.90f};
                chevron = -1;
            }
            case 1 -> { // WARM
                fillHeight = 13;
                color = new float[]{0.95f, 0.70f, 0.25f, 0.90f};
                chevron = 1;
            }
            case 2 -> { // HOT / Hyperthermia
                fillHeight = 16;
                if (config.enableCriticalPulse) {
                    float sin = (float) (0.55 + 0.45 * Math.sin(System.currentTimeMillis() * 0.009));
                    color = new float[]{0.95f, 0.20f * sin, 0.10f * sin, 1.0f};
                } else {
                    color = new float[]{0.95f, 0.25f, 0.15f, 1.0f};
                }
                chevron = 2;
            }
            default -> { // NEUTRAL (Comfortable)
                fillHeight = 10;
                color = new float[]{0.80f, 0.80f, 0.80f, 0.35f};
            }
        }

        if (fillHeight > 0) {
            int yOffset = ICON_SIZE - fillHeight;
            RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
            context.drawTexture(TEXTURE, x, y + yOffset, 16, 32 + yOffset, ICON_SIZE, fillHeight, TEX_SIZE, TEX_SIZE);
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        if (config.showChevrons && chevron != 0) {
            int chevX = isVertical ? x - 11 : x;
            int chevY = isVertical ? y : y - 7;
            renderChevron(context, chevX, chevY, chevron);
        }
    }

    private static void renderBadgeBox(DrawContext context, int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + h, 0x90111111);
        context.fill(x, y, x + w, y + 1, 0x50333333);
        context.fill(x, y + h - 1, x + w, y + h, 0x50333333);
        context.fill(x, y, x + 1, y + h, 0x50333333);
        context.fill(x + w - 1, y, x + w, y + h, 0x50333333);
    }

    private static float[] getStatColor(float ratio, boolean enablePulse) {
        if (ratio > 0.75f) {
            return new float[]{0.96f, 0.96f, 0.96f, 1.0f};
        } else if (ratio > 0.50f) {
            return new float[]{0.92f, 0.86f, 0.28f, 1.0f};
        } else if (ratio > 0.25f) {
            return new float[]{0.88f, 0.48f, 0.12f, 1.0f};
        } else {
            if (enablePulse && ratio < 0.18f) {
                float sin = (float) (0.55 + 0.45 * Math.sin(System.currentTimeMillis() * 0.008));
                return new float[]{0.85f * sin + 0.35f * (1.0f - sin), 0.12f * sin, 0.12f * sin, 1.0f};
            }
            return new float[]{0.82f, 0.14f, 0.14f, 1.0f};
        }
    }

    private static void renderChevron(DrawContext context, int x, int y, int rate) {
        int u;
        if (rate > 0) {
            int level = Math.min(3, rate);
            u = 16 * level; // 16, 32, 48
            RenderSystem.setShaderColor(0.9f, 0.95f, 0.9f, 0.95f);
        } else {
            int level = Math.min(3, Math.abs(rate));
            u = 48 + 16 * level; // 64, 80, 96
            RenderSystem.setShaderColor(0.95f, 0.3f, 0.3f, 0.95f);
        }
        context.drawTexture(TEXTURE, x, y, u, 16, ICON_SIZE, ICON_SIZE, TEX_SIZE, TEX_SIZE);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void renderBleedDrop(DrawContext context, int x, int y) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        context.drawTexture(TEXTURE, x, y, 112, 16, ICON_SIZE, ICON_SIZE, TEX_SIZE, TEX_SIZE);
    }

    private static boolean checkBleeding(PlayerEntity player) {
        for (StatusEffectInstance effect : player.getStatusEffects()) {
            String effectId = effect.getEffectType().getIdAsString().toLowerCase();
            if (effectId.contains("bleed")) {
                return true;
            }
        }
        return false;
    }

    private static void updateRateOfChange(PlayerEntity player, float hp, float food, float thirst) {
        long now = System.currentTimeMillis();
        if (lastHealth < 0) {
            lastHealth = hp;
            lastFood = food;
            lastThirst = thirst;
            lastSampleTime = now;
            return;
        }

        if (player.hurtTime > 0) {
            healthRate = -2;
        } else if (player.hasStatusEffect(StatusEffects.REGENERATION)) {
            healthRate = +2;
        } else if (player.hasStatusEffect(StatusEffects.POISON) || player.hasStatusEffect(StatusEffects.WITHER)) {
            healthRate = -2;
        }

        if (player.hasStatusEffect(StatusEffects.HUNGER)) {
            foodRate = -2;
        }

        if (now - lastSampleTime >= 650) {
            float dHp = hp - lastHealth;
            if (player.hurtTime <= 0 && !player.hasStatusEffect(StatusEffects.REGENERATION) && !player.hasStatusEffect(StatusEffects.POISON)) {
                if (dHp > 0.4f) healthRate = 2;
                else if (dHp > 0.05f) healthRate = 1;
                else if (dHp < -0.4f) healthRate = -2;
                else if (dHp < -0.05f) healthRate = -1;
                else healthRate = 0;
            }

            float dFood = food - lastFood;
            if (!player.hasStatusEffect(StatusEffects.HUNGER)) {
                if (dFood > 1.0f) foodRate = 2;
                else if (dFood > 0.1f) foodRate = 1;
                else if (dFood < -0.8f) foodRate = -2;
                else if (dFood < -0.05f) foodRate = -1;
                else foodRate = 0;
            }

            float dThirst = thirst - lastThirst;
            if (dThirst > 0.08f) thirstRate = 2;
            else if (dThirst > 0.01f) thirstRate = 1;
            else if (dThirst < -0.08f) thirstRate = -2;
            else if (dThirst < -0.01f) thirstRate = -1;
            else thirstRate = 0;

            lastHealth = hp;
            lastFood = food;
            lastThirst = thirst;
            lastSampleTime = now;
        }
    }
}

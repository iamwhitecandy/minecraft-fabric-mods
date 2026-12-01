package com.servercandy.coins.trade.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class TradePromptHud {
    public record PromptEntry(String sender, long startTime, long endTime) {
        public boolean isExpired(long now) {
            return now > endTime;
        }

        public float getProgress(long now) {
            long total = endTime - startTime;
            if (total <= 0) return 0f;
            long remaining = endTime - now;
            return Math.max(0.0f, Math.min(1.0f, (float) remaining / (float) total));
        }

        public float getRemainingSeconds(long now) {
            return Math.max(0.0f, (endTime - now) / 1000.0f);
        }
    }

    private static final Map<String, PromptEntry> activePrompts = new ConcurrentHashMap<>();

    public static void showPrompt(String sender, int durationMs) {
        if (sender == null || sender.isBlank()) {
            activePrompts.clear();
            return;
        }

        if (durationMs <= 0) {
            activePrompts.remove(sender);
            return;
        }

        long now = System.currentTimeMillis();
        activePrompts.put(sender, new PromptEntry(sender, now, now + durationMs));
    }

    public static void clearPrompt() {
        activePrompts.clear();
    }

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) return;
        if (client.currentScreen != null) return; // Do not render over open menus
        if (client.player.hasVehicle()) return; // Do not render while sitting in a car or riding any vehicle

        long now = System.currentTimeMillis();

        activePrompts.values().removeIf(p -> p.isExpired(now));
        if (activePrompts.isEmpty()) return;

        List<PromptEntry> entries = new ArrayList<>(activePrompts.values());
        entries.sort(Comparator.comparingLong(PromptEntry::endTime));

        // Limit to max 4 items to keep screen clean
        if (entries.size() > 4) {
            entries = entries.subList(0, 4);
        }

        int screenWidth = context.getScaledWindowWidth();
        int screenHeight = context.getScaledWindowHeight();

        int chipHeight = 16;
        int spacing = 3;
        int totalHeight = (entries.size() * chipHeight) + ((entries.size() - 1) * spacing);
        int startY = (screenHeight - totalHeight) / 2;

        int currentY = startY;

        for (PromptEntry entry : entries) {
            float progress = entry.getProgress(now);
            float remainingSec = entry.getRemainingSeconds(now);

            String timeStr = String.format(Locale.ROOT, "%.1fc", remainingSec);
            Text label = Text.literal("§8[§2СВЯЗЬ§8] §f" + entry.sender() + " §8| §2[F] §7" + timeStr);

            int textWidth = client.textRenderer.getWidth(label);
            int chipWidth = textWidth + 12;
            int x = screenWidth - chipWidth - 10;

            context.fill(x, currentY, x + chipWidth, currentY + chipHeight, 0xF012151A);

            context.drawBorder(x, currentY, chipWidth, chipHeight, 0xFF2D3540);

            context.drawText(client.textRenderer, label, x + 6, currentY + 4, 0xFFFFFFFF, true);

            int barW = chipWidth - 4;
            int fillW = (int) (barW * progress);
            int barColor = (progress > 0.35f) ? 0xFFE6A23C : 0xFFF56C6C;

            if (fillW > 0) {
                context.fill(x + 2, currentY + chipHeight - 2, x + 2 + fillW, currentY + chipHeight - 1, barColor);
            }

            currentY += chipHeight + spacing;
        }
    }
}

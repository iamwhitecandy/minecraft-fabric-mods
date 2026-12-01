package com.servercandy.coins.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.servercandy.coins.CandyCoinsMod;
import com.servercandy.coins.net.ValetActionPayload;
import com.servercandy.coins.storage.config.CandyStorageConfig;
import com.servercandy.coins.storage.config.CandyStorageConfigLoader;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class ValetScreen extends Screen {
    private static final int WINDOW_WIDTH = 340;
    private static final int WINDOW_HEIGHT = 224;

    private final double openX, openY, openZ;
    private final boolean isAdmin;
    private final String targetPlayerName;
    private String garageJson;

    private int winX;
    private int winY;

    public static class ClientSlotState {
        public int slotIndex;
        public boolean unlocked;
        public long expiryTimestamp;
        public boolean hasVehicle;
        public String vehicleName = "";
        public String carType = "";
        public float health = 100.0f;
        public int fuel = 0;
        public boolean locked = true;
    }

    private final List<ClientSlotState> slotStates = new ArrayList<>();
    private int nearbyCarCount = 0;

    public ValetScreen(double openX, double openY, double openZ, boolean isAdmin, String targetPlayerName, String garageJson) {
        super(Text.literal("Парковщик / Автогараж"));
        this.openX = openX;
        this.openY = openY;
        this.openZ = openZ;
        this.isAdmin = isAdmin;
        this.targetPlayerName = targetPlayerName;
        this.garageJson = garageJson;
        parseGarageJson(garageJson);
    }

    @Override
    protected void init() {
        this.winX = (this.width - WINDOW_WIDTH) / 2;
        this.winY = (this.height - WINDOW_HEIGHT) / 2;
    }

    public void updateGarageJson(String newJson) {
        this.garageJson = newJson;
        parseGarageJson(newJson);
    }

    private void parseGarageJson(String json) {
        slotStates.clear();
        for (int i = 0; i < 3; i++) {
            ClientSlotState s = new ClientSlotState();
            s.slotIndex = i;
            s.unlocked = (i == 0);
            s.expiryTimestamp = (i == 0) ? -1L : 0L;
            slotStates.add(s);
        }

        if (json == null || json.isEmpty()) return;
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (root.has("nearbyCars")) {
                this.nearbyCarCount = root.get("nearbyCars").getAsInt();
            }
            if (root.has("slots") && root.get("slots").isJsonArray()) {
                JsonArray arr = root.getAsJsonArray("slots");
                for (int i = 0; i < arr.size() && i < slotStates.size(); i++) {
                    JsonObject obj = arr.get(i).getAsJsonObject();
                    ClientSlotState s = slotStates.get(i);
                    s.unlocked = obj.get("unlocked").getAsBoolean();
                    s.expiryTimestamp = obj.get("expiry").getAsLong();
                    s.hasVehicle = obj.get("hasVehicle").getAsBoolean();
                    if (s.hasVehicle) {
                        s.vehicleName = obj.has("vehicleName") ? obj.get("vehicleName").getAsString() : "";
                        s.carType = obj.has("carType") ? obj.get("carType").getAsString() : "";
                        s.health = obj.has("health") ? obj.get("health").getAsFloat() : 100.0f;
                        s.fuel = obj.has("fuel") ? obj.get("fuel").getAsInt() : 0;
                        s.locked = obj.has("locked") && obj.get("locked").getAsBoolean();
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    @Override
    public void tick() {
        super.tick();
        if (client != null && client.player != null) {
            double maxDist = CandyStorageConfigLoader.get().valet.maxInteractionDistance;
            double dx = client.player.getX() - openX;
            double dy = client.player.getY() - openY;
            double dz = client.player.getZ() - openZ;
            if (dx * dx + dy * dy + dz * dz > maxDist * maxDist) {
                this.close();
            }
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (client != null && (client.options.inventoryKey.matchesKey(keyCode, scanCode)
                || keyCode == GLFW.GLFW_KEY_E
                || scanCode == 18)) {
            this.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(winX, winY, winX + WINDOW_WIDTH, winY + WINDOW_HEIGHT, 0xFA141714);
        ctx.drawBorder(winX, winY, WINDOW_WIDTH, WINDOW_HEIGHT, 0xFF2C382E);

        ctx.fill(winX + 1, winY + 1, winX + WINDOW_WIDTH - 1, winY + 18, 0xFF1A221C);
        ctx.fill(winX + 1, winY + 18, winX + WINDOW_WIDTH - 1, winY + 19, 0xFF273529);

        int ironCount = countCoins(CandyCoinsMod.IRON_COIN);
        int silverCount = countCoins(CandyCoinsMod.SILVER_COIN);
        int goldCount = countCoins(CandyCoinsMod.GOLD_COIN);

        int balX = winX + WINDOW_WIDTH - 146;
        ctx.drawItem(new ItemStack(CandyCoinsMod.IRON_COIN), balX, winY + 1);
        ctx.drawText(textRenderer, Text.literal("§f" + ironCount), balX + 15, winY + 5, 0xCCCCCC, false);

        ctx.drawItem(new ItemStack(CandyCoinsMod.SILVER_COIN), balX + 42, winY + 1);
        ctx.drawText(textRenderer, Text.literal("§f" + silverCount), balX + 57, winY + 5, 0xE0E0E0, false);

        ctx.drawItem(new ItemStack(CandyCoinsMod.GOLD_COIN), balX + 84, winY + 1);
        ctx.drawText(textRenderer, Text.literal("§6" + goldCount), balX + 99, winY + 5, 0xFFA500, false);

        // Title with trimming to ensure zero overlap with balance
        int maxTitleW = balX - (winX + 8) - 6;
        String title = isAdmin ? ("§8[§4ADMIN§8] §7АВТОПАРК: §f" + targetPlayerName) : "§8[§2ГАРАЖ§8] §fДИСПЕТЧЕР ТЕХНИКИ";
        if (textRenderer.getWidth(title) > maxTitleW && maxTitleW > 20) {
            title = textRenderer.trimToWidth(title, maxTitleW - 8) + "…";
        }
        ctx.drawText(textRenderer, Text.literal(title), winX + 8, winY + 5, 0xFFFFFF, false);

        int closeX = winX + WINDOW_WIDTH - 15;
        int closeY = winY + 3;
        boolean closeHovered = mouseX >= closeX && mouseX < closeX + 12 && mouseY >= closeY && mouseY < closeY + 12;
        ctx.fill(closeX, closeY, closeX + 12, closeY + 12, closeHovered ? 0xFF5C2020 : 0xFF241616);
        ctx.drawBorder(closeX, closeY, 12, 12, closeHovered ? 0xFFB03838 : 0xFF452222);
        ctx.drawText(textRenderer, "✕", closeX + 3, closeY + 2, closeHovered ? 0xFFFFFF : 0x8FA092, false);

        String sub = "§7Техники поблизости: §f" + nearbyCarCount + " ед. §8(только личные авто с пустым багажником)";
        ctx.drawText(textRenderer, Text.literal(sub), winX + 10, winY + 24, 0x8FA092, false);

        for (int i = 0; i < 3; i++) {
            int slotY = winY + 38 + i * 60;
            renderSlotCard(ctx, i, winX + 10, slotY, WINDOW_WIDTH - 20, 56, mouseX, mouseY);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderSlotCard(DrawContext ctx, int slotIndex, int x, int y, int w, int h, int mouseX, int mouseY) {
        ClientSlotState s = (slotIndex < slotStates.size()) ? slotStates.get(slotIndex) : new ClientSlotState();
        boolean unlocked = s.unlocked || isAdmin;

        int bg = unlocked ? 0xFF18201A : 0xFF141212;
        int border = unlocked ? 0xFF29382C : 0xFF4A1F1F;
        ctx.fill(x, y, x + w, y + h, bg);
        ctx.drawBorder(x, y, w, h, border);

        String badge = switch (slotIndex) {
            case 0 -> "§8[§2БОКС 1 - ОСНОВНОЙ§8]";
            case 1 -> "§8[§7БОКС 2 - ДОПОЛНИТЕЛЬНЫЙ§8]";
            case 2 -> "§8[§7БОКС 3 - РАСШИРЕННЫЙ§8]";
            default -> "§8[§7БОКС " + (slotIndex + 1) + "§8]";
        };
        ctx.drawText(textRenderer, Text.literal(badge), x + 8, y + 6, 0xFFFFFF, false);

        if (unlocked) {
            if (s.hasVehicle) {
                String carName = s.vehicleName.isEmpty() ? "Транспортное средство" : s.vehicleName;
                ctx.drawText(textRenderer, Text.literal("§f" + carName), x + 8, y + 18, 0xFFFFFF, false);

                String lockStatus = s.locked ? "§8[§4ЗАКРЫТ§8]" : "§8[§2ОТКРЫТ§8]";
                String stats = "§7Прочность: §f" + (int) s.health + "% §8| §7Бак: §f" + s.fuel + "л §8| " + lockStatus;
                ctx.drawText(textRenderer, Text.literal(stats), x + 8, y + 29, 0xCCCCCC, false);

                if (slotIndex > 0) {
                    long remainingMs = s.expiryTimestamp - System.currentTimeMillis();
                    long days = remainingMs / (24L * 3600L * 1000L);
                    long hours = (remainingMs % (24L * 3600L * 1000L)) / (3600L * 1000L);
                    String lease = "§8[Срок: §f" + (days > 0 ? (days + "д " + hours + "ч") : (hours + "ч")) + "§8]";
                    ctx.drawText(textRenderer, Text.literal(lease), x + 8, y + 41, 0xFFFFFF, false);
                }

                int btnW = 95;
                int btnH = 20;
                int btnX = x + w - btnW - 8;
                int btnY = y + 7;
                boolean hov = mouseX >= btnX && mouseX < btnX + btnW && mouseY >= btnY && mouseY < btnY + btnH;
                ctx.fill(btnX, btnY, btnX + btnW, btnY + btnH, hov ? 0xFF244F2D : 0xFF193820);
                ctx.drawBorder(btnX, btnY, btnW, btnH, hov ? 0xFF3E8F50 : 0xFF285C34);
                ctx.drawText(textRenderer, "§2[ЗАБРАТЬ]", btnX + 16, btnY + 6, 0xFFFFFF, false);

                if (slotIndex > 0) {
                    int rW = 95;
                    int rH = 18;
                    int rX = x + w - rW - 8;
                    int rY = y + 31;
                    boolean rHov = mouseX >= rX && mouseX < rX + rW && mouseY >= rY && mouseY < rY + rH;
                    ctx.fill(rX, rY, rX + rW, rY + rH, rHov ? 0xFF423B1E : 0xFF262210);
                    ctx.drawBorder(rX, rY, rW, rH, rHov ? 0xFFC8A32E : 0xFF7A641A);
                    ctx.drawText(textRenderer, "§6[ПРОДЛИТЬ]", rX + 14, rY + 5, 0xFFFFFF, false);
                }
            } else {
                ctx.drawText(textRenderer, Text.literal("§8Бокс свободен для размещения техники"), x + 8, y + 21, 0x8FA092, false);

                if (slotIndex > 0) {
                    long remainingMs = s.expiryTimestamp - System.currentTimeMillis();
                    long days = remainingMs / (24L * 3600L * 1000L);
                    long hours = (remainingMs % (24L * 3600L * 1000L)) / (3600L * 1000L);
                    String lease = "§8[Срок: §f" + (days > 0 ? (days + "д " + hours + "ч") : (hours + "ч")) + "§8]";
                    ctx.drawText(textRenderer, Text.literal(lease), x + 8, y + 36, 0xFFFFFF, false);
                }

                int btnW = 100;
                int btnH = 22;
                int btnX = x + w - btnW - 8;
                int btnY = y + 16;
                boolean hov = mouseX >= btnX && mouseX < btnX + btnW && mouseY >= btnY && mouseY < btnY + btnH;
                ctx.fill(btnX, btnY, btnX + btnW, btnY + btnH, hov ? 0xFF28382C : 0xFF1B281F);
                ctx.drawBorder(btnX, btnY, btnW, btnH, hov ? 0xFF4B6B52 : 0xFF2E4534);
                ctx.drawText(textRenderer, "§7[ЗАПАРКОВАТЬ]", btnX + 4, btnY + 7, 0xFFFFFF, false);
            }
        } else {
            CandyStorageConfig.SlotRentalConfig cfg = CandyStorageConfigLoader.get().valet.getSlotConfig(slotIndex);
            String coinName = (cfg != null) ? CandyStorageConfig.getCoinRussianName(cfg.coin) : "серебра";
            int price = (cfg != null) ? cfg.price : 100;
            int days = (cfg != null) ? cfg.durationDays : 7;

            ctx.drawText(textRenderer, Text.literal("§8[§4БОКС ЗАКРЫТ§8]"), x + 8, y + 20, 0xA86060, false);
            ctx.drawText(textRenderer, Text.literal("§7Стоимость: §f" + price + " §7" + coinName + " §8/ §7" + days + " дн."), x + 8, y + 34, 0x8FA092, false);

            int btnW = 100;
            int btnH = 22;
            int btnX = x + w - btnW - 8;
            int btnY = y + 16;
            boolean hov = mouseX >= btnX && mouseX < btnX + btnW && mouseY >= btnY && mouseY < btnY + btnH;
            ctx.fill(btnX, btnY, btnX + btnW, btnY + btnH, hov ? 0xFF4A1F1F : 0xFF2E1313);
            ctx.drawBorder(btnX, btnY, btnW, btnH, hov ? 0xFF9E3535 : 0xFF612020);
            ctx.drawText(textRenderer, "§6[АРЕНДА]", btnX + 18, btnY + 7, 0xFFFFFF, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int closeX = winX + WINDOW_WIDTH - 15;
            int closeY = winY + 3;
            if (mouseX >= closeX && mouseX < closeX + 12 && mouseY >= closeY && mouseY < closeY + 12) {
                if (client != null && client.player != null) {
                    client.player.playSoundToPlayer(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.6f, 1.0f);
                }
                this.close();
                return true;
            }

            for (int i = 0; i < 3; i++) {
                int slotY = winY + 38 + i * 60;
                int w = WINDOW_WIDTH - 20;
                int x = winX + 10;
                ClientSlotState s = (i < slotStates.size()) ? slotStates.get(i) : new ClientSlotState();
                boolean unlocked = s.unlocked || isAdmin;

                if (unlocked) {
                    if (s.hasVehicle) {
                        int btnW = 95;
                        int btnH = 20;
                        int btnX = x + w - btnW - 8;
                        int btnY = slotY + 7;
                        if (mouseX >= btnX && mouseX < btnX + btnW && mouseY >= btnY && mouseY < btnY + btnH) {
                            playClick();
                            ClientPlayNetworking.send(new ValetActionPayload(ValetActionPayload.ACTION_UNPARK, i, 0));
                            return true;
                        }

                        if (i > 0) {
                            int rW = 95;
                            int rH = 18;
                            int rX = x + w - rW - 8;
                            int rY = slotY + 31;
                            if (mouseX >= rX && mouseX < rX + rW && mouseY >= rY && mouseY < rY + rH) {
                                playClick();
                                ClientPlayNetworking.send(new ValetActionPayload(ValetActionPayload.ACTION_RENT_SLOT, i, 0));
                                return true;
                            }
                        }
                    } else {
                        int btnW = 100;
                        int btnH = 22;
                        int btnX = x + w - btnW - 8;
                        int btnY = slotY + 16;
                        if (mouseX >= btnX && mouseX < btnX + btnW && mouseY >= btnY && mouseY < btnY + btnH) {
                            playClick();
                            ClientPlayNetworking.send(new ValetActionPayload(ValetActionPayload.ACTION_PARK, i, 0));
                            return true;
                        }
                    }
                } else {
                    int btnW = 100;
                    int btnH = 22;
                    int btnX = x + w - btnW - 8;
                    int btnY = slotY + 16;
                    if (mouseX >= btnX && mouseX < btnX + btnW && mouseY >= btnY && mouseY < btnY + btnH) {
                        playClick();
                        ClientPlayNetworking.send(new ValetActionPayload(ValetActionPayload.ACTION_RENT_SLOT, i, 0));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void playClick() {
        if (client != null && client.player != null) {
            client.player.playSoundToPlayer(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.7f, 1.2f);
        }
    }

    private int countCoins(Item coin) {
        if (client == null || client.player == null) return 0;
        int count = 0;
        for (int i = 0; i < client.player.getInventory().size(); i++) {
            ItemStack s = client.player.getInventory().getStack(i);
            if (!s.isEmpty() && s.getItem() == coin) {
                count += s.getCount();
            }
        }
        return count;
    }
}

package com.servercandy.car.client.screen;

import com.servercandy.car.CandyCarMod;
import com.servercandy.car.config.CarConfig;
import com.servercandy.car.entity.CarType;
import com.servercandy.car.network.CraftCarC2SPacket;
import com.servercandy.car.screen.CarWorkshopScreenHandler;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CarWorkshopScreen extends HandledScreen<CarWorkshopScreenHandler> {
    private static final CarType[] CAR_TYPES = CarType.values();
    private int selectedCarIndex = 3; // Default: OFFROADER
    private ButtonWidget prevButton;
    private ButtonWidget nextButton;
    private ButtonWidget craftButton;

    public CarWorkshopScreen(CarWorkshopScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = 210;
        this.backgroundHeight = 212;
        this.titleX = 12;
        this.titleY = 6;
        this.playerInventoryTitleX = 24;
        this.playerInventoryTitleY = 116;
    }

    @Override
    protected void init() {
        super.init();

        int left = this.x;
        int top = this.y;

        this.prevButton = ButtonWidget.builder(Text.literal("◀"), button -> {
            this.selectedCarIndex = (this.selectedCarIndex - 1 + CAR_TYPES.length) % CAR_TYPES.length;
            updateButtons();
        }).dimensions(left + 12, top + 18, 16, 18).build();

        this.nextButton = ButtonWidget.builder(Text.literal("▶"), button -> {
            this.selectedCarIndex = (this.selectedCarIndex + 1) % CAR_TYPES.length;
            updateButtons();
        }).dimensions(left + 182, top + 18, 16, 18).build();

        this.craftButton = ButtonWidget.builder(Text.literal("Собрать автомобиль"), button -> {
            CarType current = getSelectedCar();
            if (canCraft(current)) {
                ClientPlayNetworking.send(new CraftCarC2SPacket(current.getId(), this.handler.getPos()));
            }
        }).dimensions(left + 35, top + 96, 140, 18).build();

        this.addDrawableChild(this.prevButton);
        this.addDrawableChild(this.nextButton);
        this.addDrawableChild(this.craftButton);

        updateButtons();
    }

    private CarType getSelectedCar() {
        if (selectedCarIndex < 0 || selectedCarIndex >= CAR_TYPES.length) {
            selectedCarIndex = 0;
        }
        return CAR_TYPES[selectedCarIndex];
    }

    private void updateButtons() {
        if (this.craftButton != null) {
            boolean ready = canCraft(getSelectedCar());
            this.craftButton.active = ready;
            this.craftButton.setMessage(ready
                    ? Text.literal("Собрать автомобиль").formatted(Formatting.GREEN, Formatting.BOLD)
                    : Text.literal("Собрать автомобиль").formatted(Formatting.DARK_GRAY));
        }
    }

    @Override
    protected void handledScreenTick() {
        super.handledScreenTick();
        updateButtons();
    }

    private int countAvailable(String itemId) {
        Identifier id = Identifier.tryParse(itemId);
        if (id == null) return 0;
        Item item = Registries.ITEM.get(id);
        if (item == Items.AIR) return 0;

        int count = 0;
        if (this.client != null && this.client.player != null) {
            for (ItemStack stack : this.client.player.getInventory().main) {
                if (stack.isOf(item)) count += stack.getCount();
            }
        }
        return count;
    }

    private boolean canCraft(CarType carType) {
        CarConfig.CarWorkshopRecipe recipe = this.handler.getConfig().workshopRecipes.get(carType.getId());
        if (recipe == null || recipe.ingredients == null || recipe.ingredients.isEmpty()) return false;
        for (Map.Entry<String, Integer> entry : recipe.ingredients.entrySet()) {
            if (countAvailable(entry.getKey()) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    public static String getCarDisplayName(CarType type) {
        return switch (type) {
            case HATCHBACK -> "Хэтчбек";
            case SEDAN -> "Седан";
            case COUPE -> "Купе (Спорт)";
            case OFFROADER -> "Внедорожник";
            case PICKUP -> "Пикап";
            case POLICE -> "Полиция";
            case AMBULANCE -> "Скорая помощь";
            case BUGGY -> "Багги";
            case MILITARY_SUV -> "Броневик";
            case MILITARY_TRUCK -> "Грузовик 6x6";
        };
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int left = this.x;
        int top = this.y;

        context.fill(left, top, left + this.backgroundWidth, top + this.backgroundHeight, 0xFF242822);
        context.fill(left + 2, top + 2, left + this.backgroundWidth - 2, top + this.backgroundHeight - 2, 0xFF353C31);
        context.fill(left + 4, top + 4, left + this.backgroundWidth - 4, top + this.backgroundHeight - 4, 0xFF1E231C);

        context.fill(left + 4, top + 15, left + this.backgroundWidth - 4, top + 16, 0xFF353C31);

        CarType current = getSelectedCar();

        int carIconBoxX = left + 32;
        int carIconBoxY = top + 18;
        drawSlotBox(context, carIconBoxX, carIconBoxY);
        ItemStack carStack = new ItemStack(CandyCarMod.getCarItem(current));
        context.drawItem(carStack, carIconBoxX + 1, carIconBoxY + 1);

        String carName = getCarDisplayName(current);
        context.drawText(this.textRenderer, carName, left + 54, top + 23, 0xFFFFFFAA, true);

        int specY = top + 39;
        String specs = String.format("❤ %d HP   ⚡ %d км/ч   💺 %d м.   📦 %d сл.",
                (int) current.getMaxHealth(),
                Math.round(current.getMaxSpeed() * 72),
                current.getSeats().size(),
                current.getTrunkSlots());
        context.drawText(this.textRenderer, specs, left + 14, specY, 0xFFCCCCCC, false);

        context.fill(left + 8, top + 52, left + this.backgroundWidth - 8, top + 53, 0xFF353C31);

        context.drawText(this.textRenderer, "Необходимые детали (из инвентаря):", left + 12, top + 56, 0xFFDDDD88, false);

        CarConfig.CarWorkshopRecipe recipe = this.handler.getConfig().workshopRecipes.get(current.getId());
        if (recipe != null && recipe.ingredients != null && !recipe.ingredients.isEmpty()) {
            int i = 0;
            int totalIngs = recipe.ingredients.size();
            int spacing = totalIngs > 4 ? 36 : 44;
            int startX = left + 14;

            for (Map.Entry<String, Integer> entry : recipe.ingredients.entrySet()) {
                if (i >= 5) break;
                int boxX = startX + i * spacing;
                int boxY = top + 67;

                drawSlotBox(context, boxX, boxY);

                Identifier id = Identifier.tryParse(entry.getKey());
                Item item = id != null ? Registries.ITEM.get(id) : Items.AIR;
                ItemStack ingStack = new ItemStack(item);
                context.drawItem(ingStack, boxX + 1, boxY + 1);

                int available = countAvailable(entry.getKey());
                int required = entry.getValue();
                String countStr = available + "/" + required;
                int countColor = available >= required ? 0xFF55FF55 : 0xFFFF5555;
                int strW = this.textRenderer.getWidth(countStr);
                context.drawText(this.textRenderer, countStr, boxX + (18 - strW) / 2, boxY + 19, countColor, true);

                i++;
            }
        }

        int playerInvX = 24;
        int playerInvY = 126;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBox(context, left + playerInvX + col * 18, top + playerInvY + row * 18);
            }
        }

        int hotbarY = playerInvY + 58;
        for (int col = 0; col < 9; col++) {
            drawSlotBox(context, left + playerInvX + col * 18, top + hotbarY);
        }
    }

    private void drawSlotBox(DrawContext context, int x, int y) {
        context.fill(x - 1, y - 1, x + 17, y + 17, 0xFF141712);
        context.fill(x, y, x + 16, y + 16, 0xFF4A5445);
        context.fill(x + 1, y + 1, x + 16, y + 16, 0xFF353C31);
        context.fill(x + 1, y + 1, x + 15, y + 15, 0xFF242822);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);
        this.drawMouseoverTooltip(context, mouseX, mouseY);

        int left = this.x;
        int top = this.y;
        CarType current = getSelectedCar();

        int carIconBoxX = left + 32;
        int carIconBoxY = top + 18;
        if (mouseX >= carIconBoxX && mouseX <= carIconBoxX + 18 && mouseY >= carIconBoxY && mouseY <= carIconBoxY + 18) {
            ItemStack carStack = new ItemStack(CandyCarMod.getCarItem(current));
            context.drawItemTooltip(this.textRenderer, carStack, mouseX, mouseY);
        }

        CarConfig.CarWorkshopRecipe recipe = this.handler.getConfig().workshopRecipes.get(current.getId());
        if (recipe != null && recipe.ingredients != null && !recipe.ingredients.isEmpty()) {
            int i = 0;
            int totalIngs = recipe.ingredients.size();
            int spacing = totalIngs > 4 ? 36 : 44;
            int startX = left + 14;

            for (Map.Entry<String, Integer> entry : recipe.ingredients.entrySet()) {
                if (i >= 5) break;
                int boxX = startX + i * spacing;
                int boxY = top + 67;

                if (mouseX >= boxX && mouseX <= boxX + 18 && mouseY >= boxY && mouseY <= boxY + 18) {
                    Identifier id = Identifier.tryParse(entry.getKey());
                    Item item = id != null ? Registries.ITEM.get(id) : Items.AIR;
                    ItemStack ingStack = new ItemStack(item);
                    context.drawItemTooltip(this.textRenderer, ingStack, mouseX, mouseY);
                }
                i++;
            }
        }

        if (this.craftButton != null && this.craftButton.isMouseOver(mouseX, mouseY)) {
            boolean ready = canCraft(current);
            boolean toInventory = this.handler.getConfig().canTakeCarToInventory;

            List<Text> tips = new ArrayList<>();
            if (ready) {
                tips.add(Text.literal("Все компоненты в наличии!").formatted(Formatting.GREEN, Formatting.BOLD));
                if (toInventory) {
                    tips.add(Text.literal("Автомобиль будет добавлен в ваш инвентарь.").formatted(Formatting.GRAY));
                } else {
                    tips.add(Text.literal("Автомобиль сразу появится перед верстаком,").formatted(Formatting.YELLOW));
                    tips.add(Text.literal("вы сядете за руль и он будет заперт на вас!").formatted(Formatting.YELLOW));
                }
            } else {
                tips.add(Text.literal("Не хватает деталей для сборки:").formatted(Formatting.RED, Formatting.BOLD));
                if (recipe != null && recipe.ingredients != null) {
                    for (Map.Entry<String, Integer> entry : recipe.ingredients.entrySet()) {
                        int avail = countAvailable(entry.getKey());
                        int req = entry.getValue();
                        if (avail < req) {
                            Identifier id = Identifier.tryParse(entry.getKey());
                            String name = id != null ? Registries.ITEM.get(id).getName().getString() : entry.getKey();
                            tips.add(Text.literal("• " + name + ": нужно " + req + ", у вас " + avail).formatted(Formatting.RED));
                        }
                    }
                }
            }
            context.drawTooltip(this.textRenderer, tips, mouseX, mouseY);
        }
    }
}

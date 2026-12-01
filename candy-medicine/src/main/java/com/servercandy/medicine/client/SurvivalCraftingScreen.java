package com.servercandy.medicine.client;

import com.servercandy.medicine.crafting.SurvivalCraftRegistry;
import com.servercandy.medicine.crafting.SurvivalRecipe;
import com.servercandy.medicine.network.CraftActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public class SurvivalCraftingScreen extends Screen {
    private final Screen parent;
    private int selectedIndex = 0;
    private ButtonWidget craftButton;

    public SurvivalCraftingScreen(Screen parent) {
        super(Text.literal("Ремесло выживания"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();

        int panelW = 340;
        int panelH = 210;
        int startX = (this.width - panelW) / 2;
        int startY = (this.height - panelH) / 2;

        List<SurvivalRecipe> recipes = SurvivalCraftRegistry.getRecipes();

        int btnW = 145;
        int btnH = 19;
        int listY = startY + 28;

        for (int i = 0; i < recipes.size(); i++) {
            final int index = i;
            SurvivalRecipe r = recipes.get(i);
            boolean canCraft = this.client != null && this.client.player != null && r.canCraft(this.client.player);
            String prefix = canCraft ? "§a✔ §f" : "§7• ";
            String label = prefix + r.getTitle();
            if (label.length() > 22) {
                label = label.substring(0, 21) + "…";
            }

            this.addDrawableChild(ButtonWidget.builder(Text.literal(label), btn -> {
                this.selectedIndex = index;
                this.updateCraftButton();
            }).dimensions(startX + 10, listY + (i * (btnH + 2)), btnW, btnH).build());
        }

        int rightX = startX + 165;
        this.craftButton = ButtonWidget.builder(Text.literal("§a⚒ Создать"), btn -> {
            if (this.selectedIndex >= 0 && this.selectedIndex < recipes.size()) {
                SurvivalRecipe r = recipes.get(this.selectedIndex);
                if (this.client != null && this.client.player != null && r.canCraft(this.client.player)) {
                    ClientPlayNetworking.send(new CraftActionPayload(r.getId()));
                    this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 1.0f));
                    this.clearAndInit(); // Refresh availability
                }
            }
        }).dimensions(rightX, startY + panelH - 34, 100, 22).build();

        this.addDrawableChild(this.craftButton);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), btn -> {
            if (this.client != null) {
                this.client.setScreen(this.parent);
            }
        }).dimensions(startX + panelW - 68, startY + panelH - 34, 60, 22).build());

        this.updateCraftButton();
    }

    private void updateCraftButton() {
        if (this.craftButton != null && this.client != null && this.client.player != null) {
            List<SurvivalRecipe> recipes = SurvivalCraftRegistry.getRecipes();
            if (this.selectedIndex >= 0 && this.selectedIndex < recipes.size()) {
                SurvivalRecipe r = recipes.get(this.selectedIndex);
                this.craftButton.active = r.canCraft(this.client.player);
            } else {
                this.craftButton.active = false;
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        int panelW = 340;
        int panelH = 210;
        int startX = (this.width - panelW) / 2;
        int startY = (this.height - panelH) / 2;

        context.fill(startX, startY, startX + panelW, startY + panelH, 0xE018181A);
        context.drawBorder(startX, startY, panelW, panelH, 0xFF4A4A52);

        context.fill(startX + 1, startY + 1, startX + panelW - 1, startY + 22, 0xFF2A2A32);
        context.drawText(this.textRenderer, "§6⚒ §fРемесло выживания (DayZ)", startX + 10, startY + 7, 0xFFFFFF, false);

        // Dividing line between left and right column
        context.fill(startX + 160, startY + 25, startX + 161, startY + panelH - 8, 0xFF4A4A52);

        List<SurvivalRecipe> recipes = SurvivalCraftRegistry.getRecipes();
        if (this.selectedIndex >= 0 && this.selectedIndex < recipes.size()) {
            SurvivalRecipe r = recipes.get(this.selectedIndex);
            int rightX = startX + 170;
            int detailY = startY + 30;

            ItemStack out = r.getResult();
            context.drawItem(out, rightX, detailY);
            context.drawItemInSlot(this.textRenderer, out, rightX, detailY);

            context.drawText(this.textRenderer, "§e" + r.getTitle(), rightX + 24, detailY + 4, 0xFFFFFF, false);

            detailY += 26;

            List<net.minecraft.text.OrderedText> descLines = this.textRenderer.wrapLines(Text.literal("§7" + r.getDescription()), 155);
            for (net.minecraft.text.OrderedText line : descLines) {
                context.drawText(this.textRenderer, line, rightX, detailY, 0xCCCCCC, false);
                detailY += 10;
            }

            detailY += 8;
            context.drawText(this.textRenderer, "§6Необходимые ресурсы:", rightX, detailY, 0xFFFFFF, false);
            detailY += 14;

            for (SurvivalRecipe.Ingredient ing : r.getIngredients()) {
                Item item = ing.resolveItem();
                int has = this.client != null && this.client.player != null ? r.getAvailableCount(this.client.player, ing) : 0;
                boolean enough = has >= ing.count;

                if (item != null) {
                    context.drawItem(new ItemStack(item), rightX, detailY - 2);
                }

                String ingName = item != null ? item.getName().getString() : "Материал";
                String countText = (enough ? "§a" : "§c") + has + "/" + ing.count + (enough ? " ✔" : " ✗");
                context.drawText(this.textRenderer, ingName, rightX + 20, detailY + 2, enough ? 0xDDDDDD : 0x888888, false);
                context.drawText(this.textRenderer, countText, rightX + 115, detailY + 2, 0xFFFFFF, false);

                detailY += 18;
            }
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        } else {
            super.close();
        }
    }
}

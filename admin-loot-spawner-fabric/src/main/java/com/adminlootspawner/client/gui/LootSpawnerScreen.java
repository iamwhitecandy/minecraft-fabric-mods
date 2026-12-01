package com.adminlootspawner.client.gui;

import com.adminlootspawner.data.LootProfile;
import com.adminlootspawner.data.LootProfileManager;
import com.adminlootspawner.network.DeleteProfilePayload;
import com.adminlootspawner.network.OpenSpawnerScreenPayload;
import com.adminlootspawner.network.SetSpawnerProfilePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class LootSpawnerScreen extends Screen {

    private final OpenSpawnerScreenPayload data;
    private String selectedProfileId;

    public LootSpawnerScreen(OpenSpawnerScreenPayload data) {
        super(Text.literal("Настройка спавнера лута"));
        this.data = data;
        this.selectedProfileId = data.profileId();
    }

    @Override
    protected void init() {
        super.init();

        int leftX = this.width / 2 - 210;
        int rightX = this.width / 2 + 10;
        int startY = 36;

        List<LootProfile> profiles = new ArrayList<>(LootProfileManager.getProfiles().values());
        if (profiles.isEmpty()) {
            profiles.add(LootProfileManager.getDefaultProfile());
        }

        int btnY = startY;
        for (int i = 0; i < Math.min(profiles.size(), 7); i++) {
            LootProfile p = profiles.get(i);
            boolean isSelected = p.getId().equals(this.selectedProfileId);
            String prefix = isSelected ? "▶ " : "  ";
            Text label = Text.literal(prefix + p.getDisplayName()).styled(s -> s.withColor(p.getColor()));

            this.addDrawableChild(ButtonWidget.builder(label, btn -> {
                this.selectedProfileId = p.getId();
                this.clearAndInit();
            }).dimensions(leftX, btnY, 200, 20).build());

            btnY += 22;
        }

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Новый профиль"), btn -> {
            MinecraftClient.getInstance().setScreen(new ProfileEditorScreen(this, this.data, null, true));
        }).dimensions(leftX, startY + 160, 95, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("✎ Редакт."), btn -> {
            LootProfile selected = LootProfileManager.getProfile(this.selectedProfileId);
            MinecraftClient.getInstance().setScreen(new ProfileEditorScreen(this, this.data, selected, false));
        }).dimensions(leftX + 105, startY + 160, 95, 20).build());

        LootProfile current = LootProfileManager.getProfile(this.selectedProfileId);

        int actionY = startY + 80;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("✔ Применить к этому блоку"), btn -> {
            sendAction(0);
            this.close();
        }).dimensions(rightX, actionY, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("📦 Взять блок в инвентарь"), btn -> {
            sendAction(3);
        }).dimensions(rightX, actionY + 24, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("⚡ Заспавнить сейчас"), btn -> {
            sendAction(1);
        }).dimensions(rightX, actionY + 48, 95, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("✖ Очистить"), btn -> {
            sendAction(2);
        }).dimensions(rightX + 105, actionY + 48, 95, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Удалить профиль"), btn -> {
            if (LootProfileManager.getProfiles().size() > 1) {
                ClientPlayNetworking.send(new DeleteProfilePayload(this.selectedProfileId));
                this.selectedProfileId = LootProfileManager.getDefaultProfile().getId();
                this.clearAndInit();
            }
        }).dimensions(rightX, actionY + 80, 200, 18).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), btn -> this.close())
                .dimensions(this.width / 2 - 60, this.height - 28, 120, 20).build());
    }

    private void sendAction(int action) {
        ClientPlayNetworking.send(new SetSpawnerProfilePayload(
                this.data.pos(),
                this.selectedProfileId,
                action
        ));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        int leftX = this.width / 2 - 210;
        int rightX = this.width / 2 + 10;
        int startY = 36;

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 14, 0xFFFFFF);

        context.drawTextWithShadow(this.textRenderer, "Выберите тип / профиль лута:", leftX, startY - 14, 0xAAAAAA);
        context.drawTextWithShadow(this.textRenderer, "Параметры выбранного профиля:", rightX, startY - 14, 0xAAAAAA);

        LootProfile current = LootProfileManager.getProfile(this.selectedProfileId);
        if (current != null) {
            context.drawTextWithShadow(this.textRenderer, "• Название: " + current.getDisplayName(), rightX, startY + 4, current.getColor());
            context.drawTextWithShadow(this.textRenderer, "• Интервал цикла: " + (current.getCycleIntervalSeconds() / 60) + " мин. (" + current.getCycleIntervalSeconds() + " сек.)", rightX, startY + 18, 0xDDDDDD);
            if (current.isVanilla()) {
                context.drawTextWithShadow(this.textRenderer, "• Таблица: " + current.getVanillaLootTableId(), rightX, startY + 32, 0xDDDDDD);
            } else {
                context.drawTextWithShadow(this.textRenderer, "• Предметов за раз: " + current.getMinRolls() + "-" + current.getMaxRolls() + " (в пуле: " + current.getEntries().size() + ")", rightX, startY + 32, 0xDDDDDD);
            }
            context.drawTextWithShadow(this.textRenderer, "• Высота спавна: +" + current.getOffsetY(), rightX, startY + 46, 0xDDDDDD);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

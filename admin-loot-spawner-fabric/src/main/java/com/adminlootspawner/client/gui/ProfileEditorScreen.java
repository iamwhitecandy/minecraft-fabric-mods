package com.adminlootspawner.client.gui;

import com.adminlootspawner.data.LootEntry;
import com.adminlootspawner.data.LootProfile;
import com.adminlootspawner.network.OpenSpawnerScreenPayload;
import com.adminlootspawner.network.SaveProfilePayload;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public class ProfileEditorScreen extends Screen {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int ITEMS_PER_PAGE = 3;
    private static final int SUGGESTIONS_PER_PAGE = 3;

    private final Screen parentScreen;
    private final OpenSpawnerScreenPayload spawnerData;
    private final LootProfile profile;
    private final boolean isNew;

    private int currentPage = 0;
    private int suggestPage = 0;

    private TextFieldWidget idField;
    private TextFieldWidget nameField;
    private TextFieldWidget intervalField;
    private TextFieldWidget rollsMinField;
    private TextFieldWidget rollsMaxField;
    private TextFieldWidget colorField;
    private TextFieldWidget vanillaTableField;

    private TextFieldWidget newItemIdField;
    private TextFieldWidget newWeightField;
    private TextFieldWidget newMinCountField;
    private TextFieldWidget newMaxCountField;

    private final List<String> allMatchingSuggestions = new ArrayList<>();
    private final List<ClickableWidget> suggestionWidgets = new ArrayList<>();

    public ProfileEditorScreen(Screen parentScreen, OpenSpawnerScreenPayload spawnerData, LootProfile profile, boolean isNew) {
        super(Text.literal(isNew ? "Создание профиля лута" : "Редактирование: " + profile.getDisplayName()));
        this.parentScreen = parentScreen;
        this.spawnerData = spawnerData;
        this.profile = profile != null ? profile : new LootProfile("custom_" + System.currentTimeMillis() % 1000, "Новый лут", 0xFF5555, 900, 0.5, 1, 1, new ArrayList<>(), "");
        this.isNew = isNew;
    }

    @Override
    protected void init() {
        super.init();

        int leftX = this.width / 2 - 220;
        int rightX = this.width / 2 + 10;
        int rightWidth = 215;
        int startY = 18;

        this.idField = new TextFieldWidget(this.textRenderer, leftX, startY + 10, 195, 15, Text.of(""));
        this.idField.setText(this.profile.getId());
        this.idField.setEditable(this.isNew);
        this.addDrawableChild(this.idField);

        this.nameField = new TextFieldWidget(this.textRenderer, leftX, startY + 38, 195, 15, Text.of(""));
        this.nameField.setText(this.profile.getDisplayName());
        this.addDrawableChild(this.nameField);

        this.intervalField = new TextFieldWidget(this.textRenderer, leftX, startY + 66, 92, 15, Text.of(""));
        this.intervalField.setText(String.valueOf(Math.max(1, this.profile.getCycleIntervalSeconds() / 60)));
        this.addDrawableChild(this.intervalField);

        this.colorField = new TextFieldWidget(this.textRenderer, leftX + 103, startY + 66, 92, 15, Text.of(""));
        this.colorField.setText(String.format("%06X", this.profile.getColor() & 0xFFFFFF));
        this.addDrawableChild(this.colorField);

        int colorY = startY + 84;
        int[] palette = {0xFF4444, 0x44FF44, 0x3388FF, 0xFFDD33, 0xCC44FF, 0x33FFFF, 0xFF8833, 0xFFFFFF};
        for (int i = 0; i < palette.length; i++) {
            final int col = palette[i];
            this.addDrawableChild(ButtonWidget.builder(Text.literal("■"), btn -> colorField.setText(String.format("%06X", col)))
                    .dimensions(leftX + (i * 25), colorY, 21, 14).build());
        }

        this.rollsMinField = new TextFieldWidget(this.textRenderer, leftX, startY + 110, 92, 15, Text.of(""));
        this.rollsMinField.setText(String.valueOf(this.profile.getMinRolls()));
        this.addDrawableChild(this.rollsMinField);

        this.rollsMaxField = new TextFieldWidget(this.textRenderer, leftX + 103, startY + 110, 92, 15, Text.of(""));
        this.rollsMaxField.setText(String.valueOf(this.profile.getMaxRolls()));
        this.addDrawableChild(this.rollsMaxField);

        this.vanillaTableField = new TextFieldWidget(this.textRenderer, leftX, startY + 138, 195, 15, Text.of(""));
        this.vanillaTableField.setText(this.profile.getVanillaLootTableId());
        this.addDrawableChild(this.vanillaTableField);

        List<LootEntry> entries = this.profile.getEntries();
        int totalPages = Math.max(1, (int) Math.ceil((double) entries.size() / ITEMS_PER_PAGE));
        if (this.currentPage >= totalPages) this.currentPage = totalPages - 1;
        if (this.currentPage < 0) this.currentPage = 0;

        int startIndex = this.currentPage * ITEMS_PER_PAGE;
        int endIndex = Math.min(entries.size(), startIndex + ITEMS_PER_PAGE);

        int itemRowY = startY + 10;
        for (int i = startIndex; i < endIndex; i++) {
            final int itemIndex = i;
            this.addDrawableChild(ButtonWidget.builder(Text.literal("✖"), btn -> {
                if (itemIndex < profile.getEntries().size()) {
                    profile.getEntries().remove(itemIndex);
                    this.clearAndInit();
                }
            }).dimensions(rightX + rightWidth - 18, itemRowY - 1, 16, 12).build());

            itemRowY += 12;
        }

        int pageY = startY + 48;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("◀"), btn -> {
            if (currentPage > 0) {
                currentPage--;
                this.clearAndInit();
            }
        }).dimensions(rightX, pageY, 24, 13).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("▶"), btn -> {
            if (currentPage < totalPages - 1) {
                currentPage++;
                this.clearAndInit();
            }
        }).dimensions(rightX + rightWidth - 24, pageY, 24, 13).build());

        int searchY = startY + 68;
        this.newItemIdField = new TextFieldWidget(this.textRenderer, rightX, searchY + 12, rightWidth, 15, Text.of(""));
        this.newItemIdField.setPlaceholder(Text.literal("Поиск (backpack, sword, пусто)"));
        this.newItemIdField.setChangedListener(this::onSearchQueryChanged);
        this.addDrawableChild(this.newItemIdField);

        int fieldsY = searchY + 84;
        this.newWeightField = new TextFieldWidget(this.textRenderer, rightX, fieldsY + 10, 64, 15, Text.of(""));
        this.newWeightField.setText("20");
        this.addDrawableChild(this.newWeightField);

        this.newMinCountField = new TextFieldWidget(this.textRenderer, rightX + 75, fieldsY + 10, 64, 15, Text.of(""));
        this.newMinCountField.setText("1");
        this.addDrawableChild(this.newMinCountField);

        this.newMaxCountField = new TextFieldWidget(this.textRenderer, rightX + 150, fieldsY + 10, 64, 15, Text.of(""));
        this.newMaxCountField.setText("1");
        this.addDrawableChild(this.newMaxCountField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Предмет"), btn -> addItemFromFields())
                .dimensions(rightX, fieldsY + 30, 68, 18).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Из руки"), btn -> addHeldItem())
                .dimensions(rightX + 71, fieldsY + 30, 68, 18).tooltip(Tooltip.of(Text.literal("Добавляет предмет из руки со всеми зачарованиями и свойствами!"))).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("∅ Ничего"), btn -> addEmptyEntry())
                .dimensions(rightX + 142, fieldsY + 30, 73, 18).tooltip(Tooltip.of(Text.literal("Добавляет шанс пустого дропа (когда спавнер остаётся пустым)"))).build());

        int bottomY = this.height - 24;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить профиль"), btn -> saveAndClose())
                .dimensions(this.width / 2 - 160, bottomY, 150, 19).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Отмена"), btn -> MinecraftClient.getInstance().setScreen(this.parentScreen))
                .dimensions(this.width / 2 + 10, bottomY, 150, 19).build());

        renderSuggestionWidgets();
    }

    private void onSearchQueryChanged(String query) {
        this.allMatchingSuggestions.clear();
        this.suggestPage = 0;

        String q = query.trim().toLowerCase();
        if (q.length() >= 1) {
            if ("ничего".contains(q) || "пусто".contains(q) || "пустота".contains(q) || "air".contains(q) || "empty".contains(q) || "none".contains(q)) {
                this.allMatchingSuggestions.add("minecraft:air");
            }

            for (Identifier id : Registries.ITEM.getIds()) {
                Item item = Registries.ITEM.get(id);
                String idStr = id.toString();
                String path = id.getPath();
                String transName = item.getName().getString().toLowerCase();

                if (idStr.contains(q) || path.contains(q) || transName.contains(q)) {
                    if (!this.allMatchingSuggestions.contains(idStr)) {
                        this.allMatchingSuggestions.add(idStr);
                    }
                }
            }
        }
        renderSuggestionWidgets();
    }

    private void renderSuggestionWidgets() {
        for (ClickableWidget widget : this.suggestionWidgets) {
            this.remove(widget);
        }
        this.suggestionWidgets.clear();

        if (this.allMatchingSuggestions.isEmpty()) {
            return;
        }

        int totalSuggestPages = Math.max(1, (int) Math.ceil((double) this.allMatchingSuggestions.size() / SUGGESTIONS_PER_PAGE));
        if (this.suggestPage >= totalSuggestPages) this.suggestPage = totalSuggestPages - 1;
        if (this.suggestPage < 0) this.suggestPage = 0;

        int rightX = this.width / 2 + 10;
        int rightWidth = 215;
        int searchY = 18 + 68;
        int suggestControlsY = searchY + 30;

        if (totalSuggestPages > 1) {
            ButtonWidget prevBtn = ButtonWidget.builder(Text.literal("◀"), btn -> {
                if (suggestPage > 0) {
                    suggestPage--;
                    renderSuggestionWidgets();
                }
            }).dimensions(rightX + rightWidth - 44, suggestControlsY, 20, 12).build();

            ButtonWidget nextBtn = ButtonWidget.builder(Text.literal("▶"), btn -> {
                if (suggestPage < totalSuggestPages - 1) {
                    suggestPage++;
                    renderSuggestionWidgets();
                }
            }).dimensions(rightX + rightWidth - 22, suggestControlsY, 20, 12).build();

            this.suggestionWidgets.add(prevBtn);
            this.suggestionWidgets.add(nextBtn);
            this.addDrawableChild(prevBtn);
            this.addDrawableChild(nextBtn);
        }

        int start = this.suggestPage * SUGGESTIONS_PER_PAGE;
        int end = Math.min(this.allMatchingSuggestions.size(), start + SUGGESTIONS_PER_PAGE);

        int btnY = suggestControlsY + 14;
        for (int i = start; i < end; i++) {
            String suggestId = this.allMatchingSuggestions.get(i);

            String displayName;
            String tooltipText;
            if (suggestId.equals("minecraft:air")) {
                displayName = "∅ Ничего (Пустота)";
                tooltipText = "Шанс, что ничего не выпадет (пустой дроп)\nID: minecraft:air";
            } else {
                Item item = Registries.ITEM.get(Identifier.tryParse(suggestId));
                displayName = item != null ? item.getName().getString() : suggestId;
                tooltipText = displayName + "\nID: " + suggestId;
            }

            String btnText = displayName;
            if (btnText.length() > 24) {
                btnText = btnText.substring(0, 22) + "..";
            }

            ButtonWidget itemBtn = ButtonWidget.builder(Text.literal("✦ " + btnText), b -> {
                if (suggestId.equals("minecraft:air")) {
                    addEmptyEntry();
                } else {
                    this.newItemIdField.setText(suggestId);
                    this.allMatchingSuggestions.clear();
                    renderSuggestionWidgets();
                }
            }).dimensions(rightX, btnY, rightWidth, 12).tooltip(Tooltip.of(Text.literal(tooltipText).formatted(Formatting.GRAY))).build();

            this.suggestionWidgets.add(itemBtn);
            this.addDrawableChild(itemBtn);
            btnY += 13;
        }
    }

    private void addHeldItem() {
        var player = MinecraftClient.getInstance().player;
        if (player != null && player.clientWorld != null) {
            ItemStack stack = player.getMainHandStack();
            if (!stack.isEmpty()) {
                String id = Registries.ITEM.getId(stack.getItem()).toString();
                int weight = parseIntSafe(newWeightField.getText(), 10);
                int count = Math.max(1, stack.getCount());

                String itemJson = "";
                try {
                    var ops = player.clientWorld.getRegistryManager().getOps(JsonOps.INSTANCE);
                    var result = ItemStack.CODEC.encodeStart(ops, stack);
                    itemJson = result.result().map(JsonElement::toString).orElse("");
                } catch (Exception e) {
                    e.printStackTrace();
                }

                String displayName = stack.getName().getString();
                if (stack.hasEnchantments()) {
                    displayName = "✨ " + displayName;
                }

                this.profile.getEntries().add(new LootEntry(id, weight, 1, count, itemJson, displayName));
                this.allMatchingSuggestions.clear();
                this.clearAndInit();
            }
        }
    }

    private void addEmptyEntry() {
        int weight = parseIntSafe(newWeightField.getText(), 20);
        this.profile.getEntries().add(new LootEntry("minecraft:air", weight, 1, 1, "", "∅ Ничего (Пустота)"));
        this.allMatchingSuggestions.clear();
        this.clearAndInit();
    }

    private void addItemFromFields() {
        String itemId = newItemIdField.getText().trim();
        if (itemId.isEmpty()) return;

        int weight = parseIntSafe(newWeightField.getText(), 10);
        int minCount = parseIntSafe(newMinCountField.getText(), 1);
        int maxCount = parseIntSafe(newMaxCountField.getText(), 1);

        this.profile.getEntries().add(new LootEntry(itemId, weight, minCount, maxCount));
        newItemIdField.setText("");
        this.allMatchingSuggestions.clear();
        this.clearAndInit();
    }

    private void saveAndClose() {
        this.profile.setId(this.idField.getText().trim().toLowerCase().replace(" ", "_"));
        this.profile.setDisplayName(this.nameField.getText().trim());

        long minutes = parseLongSafe(this.intervalField.getText(), 15L);
        this.profile.setCycleIntervalSeconds(Math.max(1, minutes * 60L));

        int color = parseColorSafe(this.colorField.getText(), 0xFF5555);
        this.profile.setColor(color);

        this.profile.setMinRolls(Math.max(0, parseIntSafe(this.rollsMinField.getText(), 1)));
        this.profile.setMaxRolls(parseIntSafe(this.rollsMaxField.getText(), 1));
        this.profile.setVanillaLootTableId(this.vanillaTableField.getText().trim());

        String json = GSON.toJson(this.profile);
        ClientPlayNetworking.send(new SaveProfilePayload(json));

        MinecraftClient.getInstance().setScreen(this.parentScreen);
    }

    private int parseColorSafe(String str, int def) {
        try {
            return Integer.parseInt(str.trim().replace("#", ""), 16);
        } catch (Exception e) {
            return def;
        }
    }

    private int parseIntSafe(String str, int def) {
        try {
            return Integer.parseInt(str.trim());
        } catch (Exception e) {
            return def;
        }
    }

    private long parseLongSafe(String str, long def) {
        try {
            return Long.parseLong(str.trim());
        } catch (Exception e) {
            return def;
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        int leftX = this.width / 2 - 220;
        int rightX = this.width / 2 + 10;
        int startY = 18;

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 6, 0xFFFFFF);

        context.drawTextWithShadow(this.textRenderer, "ID профиля:", leftX, startY, 0xAAAAAA);
        context.drawTextWithShadow(this.textRenderer, "Отображаемое имя:", leftX, startY + 28, 0xAAAAAA);
        context.drawTextWithShadow(this.textRenderer, "Интервал (мин):", leftX, startY + 56, 0xAAAAAA);
        context.drawTextWithShadow(this.textRenderer, "Цвет (HEX):", leftX + 103, startY + 56, 0xAAAAAA);
        context.drawTextWithShadow(this.textRenderer, "Мин. предм:", leftX, startY + 100, 0xAAAAAA);
        context.drawTextWithShadow(this.textRenderer, "Макс. предм:", leftX + 103, startY + 100, 0xAAAAAA);
        context.drawTextWithShadow(this.textRenderer, "Ванильная Loot Table (опция):", leftX, startY + 128, 0xAAAAAA);

        List<LootEntry> entries = this.profile.getEntries();
        int totalPages = Math.max(1, (int) Math.ceil((double) entries.size() / ITEMS_PER_PAGE));
        context.drawTextWithShadow(this.textRenderer, "Предметы в профиле (" + entries.size() + "):", rightX, startY, 0xFFDD33);

        int startIndex = this.currentPage * ITEMS_PER_PAGE;
        int endIndex = Math.min(entries.size(), startIndex + ITEMS_PER_PAGE);

        int totalWeight = 0;
        for (LootEntry e : entries) {
            totalWeight += e.getWeight();
        }

        int itemRowY = startY + 11;
        for (int i = startIndex; i < endIndex; i++) {
            LootEntry entry = entries.get(i);
            String name = entry.getCustomDisplayName();
            if (entry.isEmptyOrAir()) {
                name = "∅ Ничего (Пустота)";
            } else if (name == null || name.isEmpty()) {
                name = entry.getItemId().replace("minecraft:", "");
            }
            if (name.length() > 16) name = name.substring(0, 14) + "..";
            double pct = totalWeight > 0 ? ((double) entry.getWeight() / totalWeight) * 100.0 : 0;
            String label = entry.isEmptyOrAir()
                    ? String.format("• %s (~%.0f%%)", name, pct)
                    : String.format("• %s (~%.0f%%, %d-%d)", name, pct, entry.getMinCount(), entry.getMaxCount());
            int color = entry.isEmptyOrAir() ? 0x88CCEE : (entry.hasCustomData() ? 0xFFAA00 : 0xDDDDDD);
            context.drawTextWithShadow(this.textRenderer, label, rightX, itemRowY, color);
            itemRowY += 12;
        }

        String pageInfo = String.format("Стр. %d / %d", this.currentPage + 1, totalPages);
        context.drawCenteredTextWithShadow(this.textRenderer, pageInfo, rightX + 107, startY + 51, 0xAAAAAA);

        int searchY = startY + 68;
        context.drawTextWithShadow(this.textRenderer, "Поиск / Добавление предмета:", rightX, searchY, 0xAAAAAA);

        if (!this.allMatchingSuggestions.isEmpty()) {
            int totalSuggestPages = Math.max(1, (int) Math.ceil((double) this.allMatchingSuggestions.size() / SUGGESTIONS_PER_PAGE));
            String suggestInfo = String.format("Найдено (%d) Стр. %d/%d", this.allMatchingSuggestions.size(), this.suggestPage + 1, totalSuggestPages);
            context.drawTextWithShadow(this.textRenderer, suggestInfo, rightX, searchY + 32, 0x55FF55);
        }

        int fieldsY = searchY + 84;
        context.drawTextWithShadow(this.textRenderer, "Вес", rightX, fieldsY, 0x888888);
        context.drawTextWithShadow(this.textRenderer, "Мин", rightX + 75, fieldsY, 0x888888);
        context.drawTextWithShadow(this.textRenderer, "Макс", rightX + 150, fieldsY, 0x888888);
    }
}

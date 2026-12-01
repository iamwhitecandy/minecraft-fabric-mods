package com.servercandy.coins.kit;

import com.servercandy.coins.util.LuckPermsHelper;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class CandyKitScreenHandler extends GenericContainerScreenHandler {
    private final ServerPlayerEntity player;
    private final Inventory inventory;

    private static final int[] KIT_SLOTS = {11, 12, 13, 14, 15};
    private static final String[] KIT_IDS = {"starter", "medic", "vip", "premium", "deluxe"};

    public CandyKitScreenHandler(int syncId, PlayerInventory playerInventory, ServerPlayerEntity player) {
        this(syncId, playerInventory, new SimpleInventory(27), player);
    }

    public CandyKitScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory, ServerPlayerEntity player) {
        super(ScreenHandlerType.GENERIC_9X3, syncId, playerInventory, inventory, 3);
        this.player = player;
        this.inventory = inventory;

        updateSlots();
    }

    public static void open(ServerPlayerEntity player) {
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, playerInventory, p) -> new CandyKitScreenHandler(syncId, playerInventory, player),
                Text.literal("§6§lНаборы выжившего (Kits)")
        ));
        player.playSoundToPlayer(SoundEvents.BLOCK_CHEST_OPEN, SoundCategory.PLAYERS, 0.7f, 1.2f);
    }

    private void updateSlots() {
        ItemStack filler = createNamedItem(Items.GRAY_STAINED_GLASS_PANE, 1, " ", List.of());
        for (int i = 0; i < 27; i++) {
            inventory.setStack(i, filler.copy());
        }

        CandyKitManager km = CandyKitManager.getInstance();

        for (int i = 0; i < KIT_IDS.length; i++) {
            String kitId = KIT_IDS[i];
            int slot = KIT_SLOTS[i];
            CandyKit kit = km.getKit(kitId);
            if (kit == null) continue;

            long remaining = km.getRemainingCooldownSeconds(player.getUuid(), kitId);
            boolean hasPerm = kit.getPermission() == null || kit.getPermission().isBlank() ||
                    LuckPermsHelper.hasPermission(player, kit.getPermission());

            List<String> lore = new ArrayList<>(kit.getDescription());
            lore.add(" ");

            String statusLine;
            if (!hasPerm) {
                statusLine = "§c✖ Требуется статус доната (Купить в /donate)";
            } else if (remaining > 0) {
                statusLine = "§c⏳ Перезарядка: §e" + CandyKitManager.formatDuration(remaining);
            } else {
                statusLine = "§a✔ ДОСТУПЕН К ВЫДАЧЕ! (Нажмите ЛКМ)";
            }
            lore.add(statusLine);

            ItemStack icon = kit.getIcon();
            icon.set(DataComponentTypes.CUSTOM_NAME, Text.literal(kit.getName()));
            List<Text> textLore = lore.stream().<Text>map(Text::literal).toList();
            icon.set(DataComponentTypes.LORE, new LoreComponent(textLore));

            if (hasPerm && remaining <= 0) {
                icon.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
            }

            inventory.setStack(slot, icon);
        }

        ItemStack infoBook = createNamedItem(
                Items.BOOK,
                1,
                "§e§lИнформация о наборах",
                List.of(
                        "§7Наборы обновляются каждые 24 часа (Новичок: 1ч).",
                        "§7Доступ к VIP и Premium наборам открывается",
                        "§7при покупке соответствующего статуса в донат-магазине.",
                        " ",
                        "§fКоманда быстрого получения: §b/kit <имя>",
                        "§fДонат магазин: §e/donate"
                )
        );
        inventory.setStack(22, infoBook);
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return true;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity clickPlayer) {
        if (slotIndex >= 0 && slotIndex < 27) {
            for (int i = 0; i < KIT_SLOTS.length; i++) {
                if (slotIndex == KIT_SLOTS[i]) {
                    String kitId = KIT_IDS[i];
                    handleClaimKit(kitId);
                    updateSlots();
                    sendContentUpdates();
                    return;
                }
            }
            sendContentUpdates();
            return;
        }

        if (actionType == SlotActionType.QUICK_MOVE) {
            return;
        }

        super.onSlotClick(slotIndex, button, actionType, clickPlayer);
    }

    private void handleClaimKit(String kitId) {
        CandyKitManager km = CandyKitManager.getInstance();
        CandyKit kit = km.getKit(kitId);
        if (kit == null) return;

        CandyKitManager.ClaimResult result = km.claimKit(player, kitId);
        switch (result) {
            case SUCCESS -> {
                player.sendMessage(Text.literal("§a✔ Вы успешно получили " + kit.getName() + "§a!"), false);
            }
            case ON_COOLDOWN -> {
                player.playSoundToPlayer(SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.7f, 1.2f);
                long rem = km.getRemainingCooldownSeconds(player.getUuid(), kitId);
                player.sendMessage(Text.literal("§c⏳ Этот набор еще на перезарядке! Осталось: §e" + CandyKitManager.formatDuration(rem)), true);
            }
            case NO_PERMISSION -> {
                player.playSoundToPlayer(SoundEvents.BLOCK_CHEST_LOCKED, SoundCategory.PLAYERS, 0.8f, 1.0f);
                player.sendMessage(Text.literal("§c✖ У вас нет прав на этот набор! Приобрести статус можно в меню §e/donate§c."), false);
            }
            case NOT_FOUND -> {
                player.sendMessage(Text.literal("§c✖ Набор не найден."), false);
            }
        }
    }

    private static ItemStack createNamedItem(Item item, int count, String name, List<String> lore) {
        ItemStack stack = new ItemStack(item, count);
        if (name != null) {
            stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal(name));
        }
        if (lore != null && !lore.isEmpty()) {
            List<Text> textLore = lore.stream().<Text>map(Text::literal).toList();
            stack.set(DataComponentTypes.LORE, new LoreComponent(textLore));
        }
        return stack;
    }
}

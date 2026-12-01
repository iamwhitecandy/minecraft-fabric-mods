package com.servercandy.coins.storage.vault;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.servercandy.coins.net.VaultScreenPayload;
import com.servercandy.coins.storage.config.CandyStorageConfigLoader;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;

import java.util.UUID;

public class CandyVaultScreenHandler extends ScreenHandler {
    public static ScreenHandlerType<CandyVaultScreenHandler> TYPE;

    private final Inventory vaultInventory;
    private final PlayerVaultData vaultData;
    private final boolean isAdmin;
    private final double openX, openY, openZ;
    private final String targetPlayerName;

    public CandyVaultScreenHandler(int syncId, PlayerInventory playerInventory, VaultScreenPayload payload) {
        this(syncId, playerInventory, new SimpleInventory(PlayerVaultData.TOTAL_SLOTS),
                parseClientVaultData(payload), payload.isAdmin(), payload.openX(), payload.openY(), payload.openZ(),
                payload.targetPlayerName());
    }

    public CandyVaultScreenHandler(int syncId, PlayerInventory playerInventory, Inventory vaultInventory,
                                   PlayerVaultData vaultData, boolean isAdmin,
                                   double openX, double openY, double openZ, String targetPlayerName) {
        super(TYPE, syncId);
        this.vaultInventory = vaultInventory;
        this.vaultData = vaultData;
        this.isAdmin = isAdmin;
        this.openX = openX;
        this.openY = openY;
        this.openZ = openZ;
        this.targetPlayerName = targetPlayerName;

        checkSize(vaultInventory, PlayerVaultData.TOTAL_SLOTS);
        vaultInventory.onOpen(playerInventory.player);

        int vaultStartY = 18;
        for (int r = 0; r < PlayerVaultData.TOTAL_ROWS; r++) {
            for (int c = 0; c < PlayerVaultData.SLOTS_PER_ROW; c++) {
                int index = r * PlayerVaultData.SLOTS_PER_ROW + c;
                this.addSlot(new VaultSlot(vaultInventory, index, 8 + c * 18, vaultStartY + r * 18, vaultData, isAdmin));
            }
        }

        int playerInvStartY = 120;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                this.addSlot(new Slot(playerInventory, c + r * 9 + 9, 8 + c * 18, playerInvStartY + r * 18));
            }
        }

        int hotbarStartY = playerInvStartY + 58;
        for (int c = 0; c < 9; c++) {
            this.addSlot(new Slot(playerInventory, c, 8 + c * 18, hotbarStartY));
        }
    }

    public PlayerVaultData getVaultData() {
        return vaultData;
    }

    public boolean isAdmin() {
        return isAdmin;
    }

    public String getTargetPlayerName() {
        return targetPlayerName;
    }

    public double getOpenX() { return openX; }
    public double getOpenY() { return openY; }
    public double getOpenZ() { return openZ; }

    @Override
    public boolean canUse(PlayerEntity player) {
        double maxDist = CandyStorageConfigLoader.get().vault.maxInteractionDistance;
        double dx = player.getX() - openX;
        double dy = player.getY() - openY;
        double dz = player.getZ() - openZ;
        return (dx * dx + dy * dy + dz * dz) <= (maxDist * maxDist);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int invSlot) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(invSlot);
        if (slot != null && slot.hasStack()) {
            ItemStack originalStack = slot.getStack();
            newStack = originalStack.copy();

            if (invSlot < PlayerVaultData.TOTAL_SLOTS) {
                if (!this.insertItem(originalStack, PlayerVaultData.TOTAL_SLOTS, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                // Moving from Player Inventory to Vault (respects slot.canInsert -> Freeze mode!)
                if (!this.insertItem(originalStack, 0, PlayerVaultData.TOTAL_SLOTS, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (originalStack.isEmpty()) {
                slot.setStack(ItemStack.EMPTY);
            } else {
                slot.markDirty();
            }
        }
        return newStack;
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        this.vaultInventory.onClose(player);
        if (!player.getWorld().isClient() && vaultData != null) {
            VaultStorageManager.saveVault(vaultData, player.getRegistryManager());
        }
    }

    private static PlayerVaultData parseClientVaultData(VaultScreenPayload payload) {
        PlayerVaultData data = new PlayerVaultData(UUID.randomUUID());
        if (payload.syncDataJson() != null && !payload.syncDataJson().isEmpty()) {
            try {
                JsonObject obj = JsonParser.parseString(payload.syncDataJson()).getAsJsonObject();
                if (obj.has("expiries") && obj.get("expiries").isJsonArray()) {
                    var arr = obj.getAsJsonArray("expiries");
                    for (int i = 0; i < arr.size() && i < PlayerVaultData.TOTAL_ROWS; i++) {
                        data.setRowExpiry(i, arr.get(i).getAsLong());
                    }
                }
            } catch (Exception ignored) {}
        }
        return data;
    }
}

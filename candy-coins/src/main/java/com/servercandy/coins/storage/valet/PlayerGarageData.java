package com.servercandy.coins.storage.valet;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PlayerGarageData {
    public static final int TOTAL_SLOTS = 3;

    private final UUID playerUuid;
    private final List<ParkedVehicleRecord> slots;
    private boolean dirty = false;

    public PlayerGarageData(UUID playerUuid) {
        this.playerUuid = playerUuid;
        this.slots = new ArrayList<>(TOTAL_SLOTS);
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            this.slots.add(new ParkedVehicleRecord(i));
        }
    }

    public UUID getPlayerUuid() {
        return playerUuid;
    }

    public List<ParkedVehicleRecord> getSlots() {
        return slots;
    }

    public ParkedVehicleRecord getSlot(int index) {
        if (index < 0 || index >= TOTAL_SLOTS) return null;
        return slots.get(index);
    }

    public boolean isDirty() {
        return dirty;
    }

    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    public void markDirty() {
        this.dirty = true;
    }

    public void extendSlot(int slotIndex, int durationDays) {
        ParkedVehicleRecord rec = getSlot(slotIndex);
        if (rec == null || slotIndex == 0) return;

        long now = System.currentTimeMillis();
        long addMillis = (long) durationDays * 24L * 60L * 60L * 1000L;
        if (rec.getExpiryTimestamp() > now) {
            rec.setExpiryTimestamp(rec.getExpiryTimestamp() + addMillis);
        } else {
            rec.setExpiryTimestamp(now + addMillis);
        }
        markDirty();
    }

    public NbtCompound toNbt() {
        NbtCompound tag = new NbtCompound();
        tag.putUuid("PlayerUuid", playerUuid);
        NbtList list = new NbtList();
        for (ParkedVehicleRecord rec : slots) {
            list.add(rec.toNbt());
        }
        tag.put("Slots", list);
        return tag;
    }

    public void fromNbt(NbtCompound tag) {
        if (tag.contains("Slots", NbtElement.LIST_TYPE)) {
            NbtList list = tag.getList("Slots", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size() && i < TOTAL_SLOTS; i++) {
                slots.get(i).fromNbt(list.getCompound(i));
            }
        }
        dirty = false;
    }
}

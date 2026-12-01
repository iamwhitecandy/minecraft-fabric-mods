package com.servercandy.coins.storage;

import com.servercandy.coins.storage.config.CandyStorageConfig;
import com.servercandy.coins.storage.valet.DayzCarHelper;
import com.servercandy.coins.storage.valet.ParkedVehicleRecord;
import com.servercandy.coins.storage.valet.PlayerGarageData;
import com.servercandy.coins.storage.vault.PlayerVaultData;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class StorageLogicTest {

    @Test
    public void testPlayerVaultDataDefaultsAndFreezeMode() {
        UUID uuid = UUID.randomUUID();
        PlayerVaultData vault = new PlayerVaultData(uuid);

        assertEquals(uuid, vault.getPlayerUuid());

        assertTrue(vault.isRowUnlocked(0), "Row 0 must be unlocked by default");
        assertFalse(vault.isRowFrozen(0), "Row 0 must never be frozen");

        for (int r = 1; r < 5; r++) {
            assertFalse(vault.isRowUnlocked(r), "Row " + r + " must be locked by default");
            assertTrue(vault.isRowFrozen(r), "Row " + r + " must be frozen by default");
        }

        vault.extendRow(1, 7);
        assertTrue(vault.isRowUnlocked(1), "Row 1 must be unlocked after extension");
        assertFalse(vault.isRowFrozen(1), "Row 1 must not be frozen after extension");
        assertTrue(vault.getRowExpiry(1) > System.currentTimeMillis() + 6L * 24L * 3600L * 1000L);

        vault.setRowExpiry(1, System.currentTimeMillis() - 1000L); // expired 1s ago
        assertFalse(vault.isRowUnlocked(1), "Row 1 must be locked when timestamp is in past");
        assertTrue(vault.isRowFrozen(1), "Row 1 must be frozen (Freeze Mode) when expired");
    }

    @Test
    public void testPlayerGarageDataDefaultsAndFreezeMode() {
        UUID uuid = UUID.randomUUID();
        PlayerGarageData garage = new PlayerGarageData(uuid);

        assertEquals(uuid, garage.getPlayerUuid());
        assertEquals(3, garage.getSlots().size());

        ParkedVehicleRecord slot0 = garage.getSlot(0);
        assertNotNull(slot0);
        assertTrue(slot0.isUnlocked(), "Slot 0 must be unlocked by default");
        assertFalse(slot0.isFrozen(), "Slot 0 must not be frozen");
        assertFalse(slot0.hasVehicle());

        // Slots 1 and 2 are locked/frozen by default
        for (int i = 1; i < 3; i++) {
            ParkedVehicleRecord slot = garage.getSlot(i);
            assertNotNull(slot);
            assertFalse(slot.isUnlocked(), "Slot " + i + " must be locked by default");
            assertTrue(slot.isFrozen(), "Slot " + i + " must be frozen by default");
        }

        garage.extendSlot(1, 7);
        ParkedVehicleRecord slot1 = garage.getSlot(1);
        assertTrue(slot1.isUnlocked(), "Slot 1 must be unlocked after extension");
        assertFalse(slot1.isFrozen(), "Slot 1 must not be frozen after extension");

        slot1.setHasVehicle(true);
        slot1.setVehicleName("Хэтчбек (DayZ)");
        slot1.setCarType("hatchback");
        slot1.setHealth(85.5f);
        slot1.setFuel(42);
        slot1.setLocked(true);

        assertTrue(slot1.hasVehicle());
        assertEquals("Хэтчбек (DayZ)", slot1.getVehicleName());
        assertEquals(85.5f, slot1.getHealth(), 0.01f);
        assertEquals(42, slot1.getFuel());
        assertTrue(slot1.isLocked());

        slot1.setParkedPos(123.45, 64.0, -987.65, 90.0f);
        assertTrue(slot1.hasParkedPos());
        assertEquals(123.45, slot1.getParkedX(), 0.001);
        assertEquals(64.0, slot1.getParkedY(), 0.001);
        assertEquals(-987.65, slot1.getParkedZ(), 0.001);
        assertEquals(90.0f, slot1.getParkedYaw(), 0.001);

        net.minecraft.nbt.NbtCompound tag = slot1.toNbt();
        ParkedVehicleRecord restored = new ParkedVehicleRecord(1);
        restored.fromNbt(tag);
        assertTrue(restored.hasVehicle());
        assertTrue(restored.hasParkedPos());
        assertEquals(123.45, restored.getParkedX(), 0.001);
        assertEquals(64.0, restored.getParkedY(), 0.001);
        assertEquals(-987.65, restored.getParkedZ(), 0.001);
        assertEquals(90.0f, restored.getParkedYaw(), 0.001);

        slot1.clearVehicle();
        assertFalse(slot1.hasVehicle());
        assertFalse(slot1.hasParkedPos());
        assertEquals("", slot1.getVehicleName());
    }

    @Test
    public void testDayzCarHelperTranslationsAndNullSafety() {
        assertEquals("Хэтчбек (DayZ)", DayzCarHelper.translateCarType("hatchback"));
        assertEquals("Седан (DayZ)", DayzCarHelper.translateCarType("sedan"));
        assertEquals("Пикап (DayZ)", DayzCarHelper.translateCarType("pickup"));
        assertEquals("Внедорожник (DayZ)", DayzCarHelper.translateCarType("offroader"));
        assertEquals("Автомобиль", DayzCarHelper.translateCarType(null));

        assertTrue(DayzCarHelper.isTrunkEmpty(null));
        assertFalse(DayzCarHelper.isCarEntity(null));
        assertEquals("", DayzCarHelper.getOwnerUuid(null));
        assertEquals("", DayzCarHelper.getOwnerName(null));
    }

    @Test
    public void testStorageConfigDefaults() {
        CandyStorageConfig config = new CandyStorageConfig();
        assertEquals(6.0, config.vault.maxInteractionDistance);
        assertEquals(1, config.vault.freeRows);
        assertEquals(5, config.vault.totalRows);
        assertEquals(9, config.vault.slotsPerRow);

        CandyStorageConfig.RowRentalConfig row1 = config.vault.getRowConfig(1);
        assertNotNull(row1);
        assertEquals("silver", row1.coin);
        assertEquals(50, row1.price);
        assertEquals(7, row1.durationDays);

        CandyStorageConfig.RowRentalConfig row3 = config.vault.getRowConfig(3);
        assertNotNull(row3);
        assertEquals("gold", row3.coin);
        assertEquals(25, row3.price);

        assertEquals(10.0, config.valet.maxInteractionDistance);
        assertEquals(15.0, config.valet.maxCarSearchDistance);
        assertEquals(1, config.valet.freeSlots);
        assertEquals(3, config.valet.totalSlots);

        CandyStorageConfig.SlotRentalConfig valetSlot1 = config.valet.getSlotConfig(1);
        assertNotNull(valetSlot1);
        assertEquals("silver", valetSlot1.coin);
        assertEquals(100, valetSlot1.price);
        assertEquals(7, valetSlot1.durationDays);
    }
}

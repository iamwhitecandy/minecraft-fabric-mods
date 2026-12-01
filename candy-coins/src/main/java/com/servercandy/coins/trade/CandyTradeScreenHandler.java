package com.servercandy.coins.trade;

import com.servercandy.coins.trade.net.TradeScreenPayload;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;

public class CandyTradeScreenHandler extends ScreenHandler {
    public static ScreenHandlerType<CandyTradeScreenHandler> TYPE;

    public static final int OFFER_SLOTS = 20; // 5 columns x 4 rows
    public static final int TOTAL_OFFER_SLOTS = OFFER_SLOTS * 2;

    private final TradeSession session;
    private final boolean isPlayer1;
    private final Inventory myOfferInv;
    private final Inventory partnerOfferInv;
    private final String partnerName;
    private int myCoins;
    private int partnerCoins;
    private boolean myReady;
    private boolean partnerReady;
    private int countdownSeconds = -1;

    public CandyTradeScreenHandler(int syncId, PlayerInventory playerInventory, TradeScreenPayload payload) {
        this(syncId, playerInventory, null, true, new SimpleInventory(OFFER_SLOTS), new SimpleInventory(OFFER_SLOTS),
                payload.partnerName(), payload.initialSelfCoins(), payload.initialPartnerCoins());
    }

    public CandyTradeScreenHandler(int syncId, PlayerInventory playerInventory, TradeSession session, boolean isPlayer1) {
        this(syncId, playerInventory, session, isPlayer1,
                isPlayer1 ? session.getInventory1() : session.getInventory2(),
                isPlayer1 ? session.getInventory2() : session.getInventory1(),
                isPlayer1 ? session.getPlayer2Name() : session.getPlayer1Name(),
                isPlayer1 ? session.getCoins1() : session.getCoins2(),
                isPlayer1 ? session.getCoins2() : session.getCoins1());
    }

    private CandyTradeScreenHandler(int syncId, PlayerInventory playerInventory, TradeSession session, boolean isPlayer1,
                                    Inventory myOfferInv, Inventory partnerOfferInv,
                                    String partnerName, int myCoins, int partnerCoins) {
        super(TYPE, syncId);
        this.session = session;
        this.isPlayer1 = isPlayer1;
        this.myOfferInv = myOfferInv;
        this.partnerOfferInv = partnerOfferInv;
        this.partnerName = partnerName;
        this.myCoins = myCoins;
        this.partnerCoins = partnerCoins;

        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 5; c++) {
                int index = r * 5 + c;
                this.addSlot(new Slot(myOfferInv, index, 10 + c * 18, 20 + r * 18) {
                    @Override
                    public void markDirty() {
                        super.markDirty();
                        if (session != null) {
                            session.onOfferModified();
                        }
                    }
                });
            }
        }

        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 5; c++) {
                int index = r * 5 + c;
                this.addSlot(new ReadOnlyTradeSlot(partnerOfferInv, index, 156 + c * 18, 20 + r * 18));
            }
        }

        int invStartX = 47;
        int invStartY = 126;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                this.addSlot(new Slot(playerInventory, c + r * 9 + 9, invStartX + c * 18, invStartY + r * 18));
            }
        }

        int hotbarStartY = 186;
        for (int c = 0; c < 9; c++) {
            this.addSlot(new Slot(playerInventory, c, invStartX + c * 18, hotbarStartY));
        }
    }

    public TradeSession getSession() { return session; }
    public boolean isPlayer1() { return isPlayer1; }
    public String getPartnerName() { return partnerName; }
    public int getMyCoins() { return myCoins; }
    public int getPartnerCoins() { return partnerCoins; }
    public boolean isMyReady() { return myReady; }
    public boolean isPartnerReady() { return partnerReady; }
    public int getCountdownSeconds() { return countdownSeconds; }

    public void updateSync(boolean myReady, boolean partnerReady, int myCoins, int partnerCoins, int countdownSeconds) {
        this.myReady = myReady;
        this.partnerReady = partnerReady;
        this.myCoins = myCoins;
        this.partnerCoins = partnerCoins;
        this.countdownSeconds = countdownSeconds;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        if (session != null) {
            return session.isActive();
        }
        return true;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);

        if (slot != null && slot.hasStack()) {
            ItemStack originalStack = slot.getStack();
            newStack = originalStack.copy();

            // From My Offer (0..11) -> Player Inventory (24..59)
            if (slotIndex < OFFER_SLOTS) {
                if (!this.insertItem(originalStack, TOTAL_OFFER_SLOTS, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            }
            // From Partner Offer (12..23) -> Cannot touch!
            else if (slotIndex < TOTAL_OFFER_SLOTS) {
                return ItemStack.EMPTY;
            }
            // From Player Inventory (24..59) -> My Offer (0..11)
            else {
                if (!this.insertItem(originalStack, 0, OFFER_SLOTS, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (originalStack.isEmpty()) {
                slot.setStack(ItemStack.EMPTY);
            } else {
                slot.markDirty();
            }

            if (session != null) {
                session.onOfferModified();
            }
        }

        return newStack;
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        if (session != null && !player.getWorld().isClient() && player instanceof ServerPlayerEntity serverPlayer) {
            TradeManager.getInstance().cancelSession(serverPlayer, "Игрок " + serverPlayer.getName().getString() + " закрыл окно обмена.");
        }
    }

    public static class ReadOnlyTradeSlot extends Slot {
        public ReadOnlyTradeSlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean canInsert(ItemStack stack) {
            return false;
        }

        @Override
        public boolean canTakeItems(PlayerEntity playerEntity) {
            return false;
        }
    }
}

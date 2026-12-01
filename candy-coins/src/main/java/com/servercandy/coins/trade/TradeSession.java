package com.servercandy.coins.trade;

import com.servercandy.coins.api.CandyApiClient;
import com.servercandy.coins.trade.net.TradeSyncPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.UUID;

public class TradeSession {
    public static final double MAX_DISTANCE_SQ = 64.0; // 8.0 blocks max distance (range 5-9 blocks)
    public static final int COUNTDOWN_INITIAL_TICKS = 100;

    private final UUID sessionId;
    private final ServerPlayerEntity player1;
    private final ServerPlayerEntity player2;
    private final String player1Name;
    private final String player2Name;

    private final Inventory inventory1 = new SimpleInventory(CandyTradeScreenHandler.OFFER_SLOTS);
    private final Inventory inventory2 = new SimpleInventory(CandyTradeScreenHandler.OFFER_SLOTS);

    private int coins1 = 0;
    private int coins2 = 0;

    private boolean ready1 = false;
    private boolean ready2 = false;

    private int countdownTicks = -1;
    private boolean active = true;

    public TradeSession(ServerPlayerEntity player1, ServerPlayerEntity player2) {
        this.sessionId = UUID.randomUUID();
        this.player1 = player1;
        this.player2 = player2;
        this.player1Name = player1.getName().getString();
        this.player2Name = player2.getName().getString();
    }

    public UUID getSessionId() { return sessionId; }
    public ServerPlayerEntity getPlayer1() { return player1; }
    public ServerPlayerEntity getPlayer2() { return player2; }
    public String getPlayer1Name() { return player1Name; }
    public String getPlayer2Name() { return player2Name; }
    public Inventory getInventory1() { return inventory1; }
    public Inventory getInventory2() { return inventory2; }
    public int getCoins1() { return coins1; }
    public int getCoins2() { return coins2; }
    public boolean isActive() { return active; }

    public boolean involves(ServerPlayerEntity player) {
        return player == player1 || player == player2;
    }

    public void onOfferModified() {
        if (!active) return;

        boolean wasCounting = (countdownTicks >= 0 || ready1 || ready2);
        ready1 = false;
        ready2 = false;
        countdownTicks = -1;

        if (wasCounting) {
            playWarning(player1, "§e[ОБМЕН] ⚠ Предложение изменено! Готовность сброшена.");
            playWarning(player2, "§e[ОБМЕН] ⚠ Предложение изменено! Готовность сброшена.");
        }

        if (player1.currentScreenHandler instanceof CandyTradeScreenHandler h1) {
            h1.sendContentUpdates();
        }
        if (player2.currentScreenHandler instanceof CandyTradeScreenHandler h2) {
            h2.sendContentUpdates();
        }

        syncState();
    }

    public void setCoins(ServerPlayerEntity player, int amount) {
        if (!active || amount < 0) return;

        final int targetAmount = Math.min(amount, 50000);
        String username = player.getName().getString();

        CandyApiClient.getInstance().getBalanceAsync(username).thenAccept(res -> {
            player.getServer().execute(() -> {
                if (!active || player.isDisconnected()) return;

                int actualCoins = targetAmount;
                if (!res.success || res.balance < targetAmount) {
                    int maxAffordable = res.success ? Math.max(0, res.balance) : 0;
                    actualCoins = maxAffordable;
                    player.sendMessage(Text.literal("§c[ОБМЕН] Недостаточно средств на балансе! Доступно: §e" + maxAffordable + " §6🍬"), false);
                    player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                }

                if (player == player1) {
                    coins1 = actualCoins;
                } else if (player == player2) {
                    coins2 = actualCoins;
                }

                onOfferModified();
            });
        });
    }

    public void setReady(ServerPlayerEntity player, boolean ready) {
        if (!active) return;

        if (player == player1) {
            ready1 = ready;
        } else if (player == player2) {
            ready2 = ready;
        }

        if (ready1 && ready2) {
            // Both are ready! Initiate 5-second anti-scam countdown!
            countdownTicks = COUNTDOWN_INITIAL_TICKS;
            player1.sendMessage(Text.literal("§8[§2ОБМЕН§8] §7Сделка подтверждена. Завершение через §f5 сек§7..."), true);
            player2.sendMessage(Text.literal("§8[§2ОБМЕН§8] §7Сделка подтверждена. Завершение через §f5 сек§7..."), true);
            player1.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.PLAYERS, 1.0f, 1.0f);
            player2.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.PLAYERS, 1.0f, 1.0f);
        } else {
            countdownTicks = -1;
            player.playSoundToPlayer(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.8f, 1.2f);
        }

        syncState();
    }

    public void tick() {
        if (!active) return;

        if (player1.isDisconnected() || player2.isDisconnected()) {
            cancel("Один из игроков отключился от сервера.");
            return;
        }

        if (player1.squaredDistanceTo(player2) > MAX_DISTANCE_SQ) {
            cancel("Игроки отошли слишком далеко друг от друга (макс. 8 блоков)!");
            return;
        }

        if (countdownTicks > 0) {
            countdownTicks--;

            // Tick sound and action bar every 20 ticks (1 second)
            if (countdownTicks % 20 == 0) {
                int secondsLeft = countdownTicks / 20;
                if (secondsLeft > 0) {
                    float pitch = 1.0f + (5 - secondsLeft) * 0.2f;
                    player1.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), SoundCategory.PLAYERS, 1.0f, pitch);
                    player2.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), SoundCategory.PLAYERS, 1.0f, pitch);

                    player1.sendMessage(Text.literal("§7[§6ОБМЕН§7] §fПодтверждение: §e§l" + secondsLeft + " §fсек..."), true);
                    player2.sendMessage(Text.literal("§7[§6ОБМЕН§7] §fПодтверждение: §e§l" + secondsLeft + " §fсек..."), true);
                }
                syncState();
            }

            if (countdownTicks == 0) {
                executeTrade();
            }
        }
    }

    private void executeTrade() {
        if (!active) return;
        active = false;

        if (coins1 > 0) {
            String txId1 = "tx_tr_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
            CandyApiClient.getInstance().transferAsync(player1Name, player2Name, coins1, txId1);
        }
        if (coins2 > 0) {
            String txId2 = "tx_tr_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
            CandyApiClient.getInstance().transferAsync(player2Name, player1Name, coins2, txId2);
        }

        for (int i = 0; i < inventory2.size(); i++) {
            ItemStack stack = inventory2.getStack(i);
            if (!stack.isEmpty()) {
                player1.getInventory().offerOrDrop(stack.copy());
                inventory2.setStack(i, ItemStack.EMPTY);
            }
        }

        for (int i = 0; i < inventory1.size(); i++) {
            ItemStack stack = inventory1.getStack(i);
            if (!stack.isEmpty()) {
                player2.getInventory().offerOrDrop(stack.copy());
                inventory1.setStack(i, ItemStack.EMPTY);
            }
        }

        player1.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.0f);
        player2.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.0f);

        String coinsMsg1 = (coins1 > 0 ? " §8(передано: §f" + coins1 + " 🍬§8)" : "") + (coins2 > 0 ? " §8(получено: §f+" + coins2 + " 🍬§8)" : "");
        String coinsMsg2 = (coins2 > 0 ? " §8(передано: §f" + coins2 + " 🍬§8)" : "") + (coins1 > 0 ? " §8(получено: §f+" + coins1 + " 🍬§8)" : "");

        player1.sendMessage(Text.literal("§8----------------------------------------"), false);
        player1.sendMessage(Text.literal("§8[§2ОБМЕН§8] §7Сделка с выжившим §f" + player2Name + " §7успешно завершена." + coinsMsg1), false);
        player1.sendMessage(Text.literal("§8----------------------------------------"), false);

        player2.sendMessage(Text.literal("§8----------------------------------------"), false);
        player2.sendMessage(Text.literal("§8[§2ОБМЕН§8] §7Сделка с выжившим §f" + player1Name + " §7успешно завершена." + coinsMsg2), false);
        player2.sendMessage(Text.literal("§8----------------------------------------"), false);

        player1.closeHandledScreen();
        player2.closeHandledScreen();

        TradeManager.getInstance().removeSession(this);
    }

    public void cancel(String reason) {
        if (!active) return;
        active = false;

        for (int i = 0; i < inventory1.size(); i++) {
            ItemStack stack = inventory1.getStack(i);
            if (!stack.isEmpty()) {
                player1.getInventory().offerOrDrop(stack.copy());
                inventory1.setStack(i, ItemStack.EMPTY);
            }
        }

        for (int i = 0; i < inventory2.size(); i++) {
            ItemStack stack = inventory2.getStack(i);
            if (!stack.isEmpty()) {
                player2.getInventory().offerOrDrop(stack.copy());
                inventory2.setStack(i, ItemStack.EMPTY);
            }
        }

        if (!player1.isDisconnected()) {
            player1.playSoundToPlayer(SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.7f, 1.0f);
            player1.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Сделка отменена: " + reason), false);
            player1.closeHandledScreen();
        }

        if (!player2.isDisconnected()) {
            player2.playSoundToPlayer(SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.7f, 1.0f);
            player2.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Сделка отменена: " + reason), false);
            player2.closeHandledScreen();
        }

        TradeManager.getInstance().removeSession(this);
    }

    private void playWarning(ServerPlayerEntity player, String message) {
        if (player != null && !player.isDisconnected()) {
            player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.7f);
            player.sendMessage(Text.literal(message), true);
        }
    }

    public void syncState() {
        int seconds = (countdownTicks > 0) ? (countdownTicks / 20) : -1;

        if (!player1.isDisconnected()) {
            ServerPlayNetworking.send(player1, new TradeSyncPayload(ready1, ready2, coins1, coins2, seconds));
            if (player1.currentScreenHandler instanceof CandyTradeScreenHandler h1) {
                h1.updateSync(ready1, ready2, coins1, coins2, seconds);
            }
        }

        if (!player2.isDisconnected()) {
            ServerPlayNetworking.send(player2, new TradeSyncPayload(ready2, ready1, coins2, coins1, seconds));
            if (player2.currentScreenHandler instanceof CandyTradeScreenHandler h2) {
                h2.updateSync(ready2, ready1, coins2, coins1, seconds);
            }
        }
    }
}

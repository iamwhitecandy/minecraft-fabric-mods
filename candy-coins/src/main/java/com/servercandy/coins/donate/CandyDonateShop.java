package com.servercandy.coins.donate;

import com.servercandy.coins.api.CandyApiClient;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

public class CandyDonateShop {
    public static void open(ServerPlayerEntity player) {
        String username = player.getName().getString();
        player.sendMessage(Text.literal("§7[ServerCandy] Загрузка донат-магазина..."), true);

        CandyApiClient.getInstance().getBalanceAsync(username).thenAccept(balanceRes -> {
            player.getServer().execute(() -> {
                if (player.isDisconnected()) return;

                int balance = balanceRes.success ? balanceRes.balance : 0;
                if (!balanceRes.success) {
                    player.sendMessage(Text.literal("§e[ServerCandy] Внимание: Не удалось получить баланс с сервера (" + balanceRes.error + ")."), false);
                }

                openWithBalance(player, balance);
            });
        });
    }

    public static void openWithBalance(ServerPlayerEntity player, int balance) {
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, playerInventory, p) -> new CandyDonateScreenHandler(syncId, playerInventory, player, balance),
                Text.literal("§6§lДонат §8| §fБаланс: §e§l" + balance + " §6🍬")
        ));

        player.playSoundToPlayer(SoundEvents.BLOCK_CHEST_OPEN, SoundCategory.PLAYERS, 0.7f, 1.2f);
    }
}

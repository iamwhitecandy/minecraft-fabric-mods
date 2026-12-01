package com.servercandy.coins.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.servercandy.coins.CandyCoinsMod;
import com.servercandy.coins.api.CandyApiClient;
import com.servercandy.coins.api.CandyApiConfigLoader;
import com.servercandy.coins.database.CandyDatabaseConfigLoader;
import com.servercandy.coins.database.CandyDatabaseManager;
import com.servercandy.coins.donate.CandyDonateShop;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.UUID;

public class CandyDonateCommand {
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        var donateCmd = CommandManager.literal("donate")
                .requires(src -> true)
                .executes(ctx -> {
                    ServerCommandSource source = ctx.getSource();
                    ServerPlayerEntity player = source.getPlayer();
                    if (player == null) {
                        source.sendFeedback(() -> Text.literal("§cЭту команду может использовать только игрок."), false);
                        return 0;
                    }
                    CandyDonateShop.open(player);
                    return 1;
                })
                .then(CommandManager.literal("menu")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            if (player == null) {
                                ctx.getSource().sendFeedback(() -> Text.literal("§cЭту команду может использовать только игрок."), false);
                                return 0;
                            }
                            CandyDonateShop.open(player);
                            return 1;
                        })
                )
                .then(CommandManager.literal("balance")
                        .executes(ctx -> {
                            ServerCommandSource source = ctx.getSource();
                            ServerPlayerEntity player = source.getPlayer();
                            if (player == null) {
                                source.sendFeedback(() -> Text.literal("§cЭту команду может использовать только игрок."), false);
                                return 0;
                            }
                            sendBalance(source, player.getName().getString());
                            return 1;
                        })
                )
                .then(CommandManager.literal("transfer")
                        .then(CommandManager.argument("target", StringArgumentType.word())
                                .suggests((ctx, builder) -> CommandSource.suggestMatching(ctx.getSource().getServer().getPlayerNames(), builder))
                                .then(CommandManager.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> {
                                            ServerCommandSource source = ctx.getSource();
                                            ServerPlayerEntity sender = source.getPlayer();
                                            if (sender == null) {
                                                source.sendFeedback(() -> Text.literal("§cПеревод монет доступен только в игре."), false);
                                                return 0;
                                            }

                                            String targetName = StringArgumentType.getString(ctx, "target");
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");

                                            executeTransfer(source, sender, targetName, amount);
                                            return 1;
                                        })
                                )
                        )
                )
                .then(CommandManager.literal("givebalance")
                        .requires(src -> src.hasPermissionLevel(2))
                        .then(CommandManager.argument("player", StringArgumentType.word())
                                .suggests((ctx, builder) -> CommandSource.suggestMatching(ctx.getSource().getServer().getPlayerNames(), builder))
                                .then(CommandManager.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> executeGiveBalance(ctx.getSource(), StringArgumentType.getString(ctx, "player"), IntegerArgumentType.getInteger(ctx, "amount")))
                                )
                        )
                )
                .then(CommandManager.literal("give")
                        .requires(src -> src.hasPermissionLevel(2))
                        .then(CommandManager.argument("player", StringArgumentType.word())
                                .suggests((ctx, builder) -> CommandSource.suggestMatching(ctx.getSource().getServer().getPlayerNames(), builder))
                                .then(CommandManager.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> executeGiveBalance(ctx.getSource(), StringArgumentType.getString(ctx, "player"), IntegerArgumentType.getInteger(ctx, "amount")))
                                )
                        )
                )
                .then(CommandManager.literal("add")
                        .requires(src -> src.hasPermissionLevel(2))
                        .then(CommandManager.argument("player", StringArgumentType.word())
                                .suggests((ctx, builder) -> CommandSource.suggestMatching(ctx.getSource().getServer().getPlayerNames(), builder))
                                .then(CommandManager.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> executeGiveBalance(ctx.getSource(), StringArgumentType.getString(ctx, "player"), IntegerArgumentType.getInteger(ctx, "amount")))
                                )
                        )
                )
                .then(CommandManager.literal("setbalance")
                        .requires(src -> src.hasPermissionLevel(2))
                        .then(CommandManager.argument("player", StringArgumentType.word())
                                .suggests((ctx, builder) -> CommandSource.suggestMatching(ctx.getSource().getServer().getPlayerNames(), builder))
                                .then(CommandManager.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(ctx -> executeSetBalance(ctx.getSource(), StringArgumentType.getString(ctx, "player"), IntegerArgumentType.getInteger(ctx, "amount")))
                                )
                        )
                )
                .then(CommandManager.literal("set")
                        .requires(src -> src.hasPermissionLevel(2))
                        .then(CommandManager.argument("player", StringArgumentType.word())
                                .suggests((ctx, builder) -> CommandSource.suggestMatching(ctx.getSource().getServer().getPlayerNames(), builder))
                                .then(CommandManager.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(ctx -> executeSetBalance(ctx.getSource(), StringArgumentType.getString(ctx, "player"), IntegerArgumentType.getInteger(ctx, "amount")))
                                )
                        )
                )
                .then(CommandManager.literal("reload")
                        .requires(src -> src.hasPermissionLevel(2))
                        .executes(ctx -> {
                            CandyApiConfigLoader.loadFromConfig();
                            CandyDatabaseConfigLoader.loadFromConfig();
                            CandyDatabaseManager.getInstance().initOnServer();
                            ctx.getSource().sendFeedback(
                                    () -> Text.literal("§a[ServerCandy] Конфигурации API и базы данных сайта перезагружены!"),
                                    true
                            );
                            return 1;
                        })
                );

        dispatcher.register(donateCmd);

        // Alias: /transfer <target> <amount>
        dispatcher.register(
                CommandManager.literal("transfer")
                        .requires(src -> true)
                        .then(CommandManager.argument("target", StringArgumentType.word())
                                .suggests((ctx, builder) -> CommandSource.suggestMatching(ctx.getSource().getServer().getPlayerNames(), builder))
                                .then(CommandManager.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> {
                                            ServerCommandSource source = ctx.getSource();
                                            ServerPlayerEntity sender = source.getPlayer();
                                            if (sender == null) {
                                                source.sendFeedback(() -> Text.literal("§cПеревод монет доступен только в игре."), false);
                                                return 0;
                                            }

                                            String targetName = StringArgumentType.getString(ctx, "target");
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");

                                            executeTransfer(source, sender, targetName, amount);
                                            return 1;
                                        })
                                )
                        )
        );
    }

    private static void executeTransfer(ServerCommandSource source, ServerPlayerEntity sender, String targetName, int amount) {
        String senderName = sender.getName().getString();

        if (targetName.equalsIgnoreCase(senderName)) {
            source.sendFeedback(() -> Text.literal("§c[ServerCandy] Нельзя переводить монеты самому себе!"), false);
            return;
        }

        if (amount <= 0) {
            source.sendFeedback(() -> Text.literal("§c[ServerCandy] Сумма перевода должна быть больше 0!"), false);
            return;
        }

        sender.sendMessage(Text.literal("§7[БАНК] Выполняется перевод " + amount + " 🍬 игроку " + targetName + "..."), true);

        String txId = "tx_tf_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);

        CandyApiClient.getInstance().transferAsync(senderName, targetName, amount, txId).thenAccept(res -> {
            source.getServer().execute(() -> {
                if (res.success) {
                    sender.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.0f);
                    sender.sendMessage(Text.literal("§8========================================"), false);
                    sender.sendMessage(Text.literal("§a✔ Вы успешно перевели §e§l" + amount + " §6🍬 §aигроку §b" + targetName + "§a!"), false);
                    sender.sendMessage(Text.literal("§fВаш остаток на балансе: §e§l" + res.senderNewBalance + " §6🍬"), false);
                    sender.sendMessage(Text.literal("§8========================================"), false);

                    ServerPlayerEntity recipient = source.getServer().getPlayerManager().getPlayer(targetName);
                    if (recipient != null && !recipient.isDisconnected()) {
                        recipient.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 1.0f, 1.2f);
                        recipient.sendMessage(Text.literal("§8========================================"), false);
                        recipient.sendMessage(Text.literal("§a✔ Игрок §b" + senderName + " §aперевел вам §e§l" + amount + " §6🍬!"), false);
                        recipient.sendMessage(Text.literal("§7Проверить баланс: §b/balance §7или §b/donate"), false);
                        recipient.sendMessage(Text.literal("§8========================================"), false);
                    }
                } else {
                    sender.playSoundToPlayer(SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.8f, 1.0f);
                    if ("insufficient_funds".equalsIgnoreCase(res.error)) {
                        sender.sendMessage(Text.literal("§c✖ Ошибка перевода: У вас недостаточно средств для отправки " + amount + " 🍬!"), false);
                    } else if ("user_not_found".equalsIgnoreCase(res.error)) {
                        sender.sendMessage(Text.literal("§c✖ Ошибка: Игрок '" + targetName + "' не найден в базе данных проекта."), false);
                    } else {
                        sender.sendMessage(Text.literal("§c✖ Ошибка перевода: " + res.error), false);
                    }
                }
            });
        });
    }

    private static int executeGiveBalance(ServerCommandSource source, String target, int amount) {
        source.sendFeedback(() -> Text.literal("§7[ServerCandy] Отправка запроса на начисление " + amount + " 🍬 игроку " + target + " в БД сайта..."), false);
        CandyApiClient.getInstance().addBalanceAsync(target, amount).thenAccept(res -> {
            source.getServer().execute(() -> {
                if (res.success) {
                    source.sendFeedback(
                            () -> Text.literal("§a[ServerCandy] Игроку §b" + target + " §aуспешно начислено §e" + amount + " §6🍬 §aв базу сайта! Новый баланс: §e" + res.balance + " §6🍬"),
                            true
                    );
                    ServerPlayerEntity onlineTarget = source.getServer().getPlayerManager().getPlayer(target);
                    if (onlineTarget != null && !onlineTarget.isDisconnected()) {
                        onlineTarget.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.0f);
                        onlineTarget.sendMessage(Text.literal("§a✔ Вам начислено §e" + amount + " §6🍬 §a(Candy Coins)! Текущий баланс в БД: §e" + res.balance + " §6🍬"), false);
                    }
                } else {
                    source.sendFeedback(() -> Text.literal("§c[ServerCandy] Ошибка начисления баланса в БД сайта: " + res.error), false);
                }
            });
        });
        return 1;
    }

    private static int executeSetBalance(ServerCommandSource source, String target, int amount) {
        source.sendFeedback(() -> Text.literal("§7[ServerCandy] Отправка запроса на установку баланса игрока " + target + " (" + amount + " 🍬) в БД сайта..."), false);
        CandyApiClient.getInstance().setBalanceAsync(target, amount).thenAccept(res -> {
            source.getServer().execute(() -> {
                if (res.success) {
                    source.sendFeedback(
                            () -> Text.literal("§a[ServerCandy] Баланс игрока §b" + target + " §aв базе данных сайта установлен на §e" + res.balance + " §6🍬"),
                            true
                    );
                    ServerPlayerEntity onlineTarget = source.getServer().getPlayerManager().getPlayer(target);
                    if (onlineTarget != null && !onlineTarget.isDisconnected()) {
                        onlineTarget.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.0f);
                        onlineTarget.sendMessage(Text.literal("§a✔ Ваш баланс в базе данных сайта установлен на §e" + res.balance + " §6🍬"), false);
                    }
                } else {
                    source.sendFeedback(() -> Text.literal("§c[ServerCandy] Ошибка установки баланса в БД сайта: " + res.error), false);
                }
            });
        });
        return 1;
    }

    private static void sendBalance(ServerCommandSource source, String username) {
        source.sendFeedback(() -> Text.literal("§7[ServerCandy] Запрос баланса из базы данных проекта..."), false);

        CandyApiClient.getInstance().getBalanceAsync(username).thenAccept(res -> {
            source.getServer().execute(() -> {
                if (!res.success) {
                    source.sendFeedback(() -> Text.literal("§c[ServerCandy] Ошибка загрузки баланса с сайта: " + res.error), false);
                    return;
                }

                String botRaw = CandyDatabaseConfigLoader.get().telegramBotUsername;
                final String bot = (botRaw == null || botRaw.isBlank()) ? "YOUR_TELEGRAM_BOT" : botRaw;

                source.sendFeedback(() -> Text.literal("§8========================================"), false);
                source.sendFeedback(() -> Text.literal("§7[§6БАЛАНС§7] §fВаш счёт на сайте: §e§l" + res.balance + " §6🍬"), false);
                source.sendFeedback(() -> Text.literal("§7Пополнить баланс в Telegram: §a@" + bot), false);
                source.sendFeedback(() -> Text.literal("§7Открыть магазин в игре: §b/donate"), false);
                source.sendFeedback(() -> Text.literal("§8========================================"), false);
            });
        });
    }
}

package com.servercandy.coins.command;

import com.mojang.brigadier.CommandDispatcher;
import com.servercandy.coins.database.CandyDatabaseConfig;
import com.servercandy.coins.database.CandyDatabaseConfigLoader;
import com.servercandy.coins.database.CandyDatabaseManager;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public class CandyBalanceCommand {
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
            CommandManager.literal("balance")
                .requires(src -> true) // Available for all players
                .executes(ctx -> {
                    ServerCommandSource source = ctx.getSource();
                    ServerPlayerEntity player = source.getPlayer();
                    if (player == null) {
                        source.sendFeedback(() -> Text.literal("§cЭту команду может использовать только игрок. Используйте /balance <игрок> в консоли."), false);
                        return 0;
                    }

                    String username = player.getName().getString();
                    queryAndSendBalance(source, player, username, true);
                    return 1;
                })
                .then(CommandManager.literal("reload")
                    .requires(src -> src.hasPermissionLevel(2))
                    .executes(ctx -> {
                        com.servercandy.coins.api.CandyApiConfigLoader.loadFromConfig();
                        CandyDatabaseConfigLoader.loadFromConfig();
                        CandyDatabaseManager.getInstance().initOnServer();
                        ctx.getSource().sendFeedback(
                            () -> Text.literal("§a[ServerCandy] Конфигурации API и базы данных сайта перезагружены!"),
                            true
                        );
                        return 1;
                    })
                )
                .then(CommandManager.literal("give")
                    .requires(src -> src.hasPermissionLevel(2))
                    .then(CommandManager.argument("target", com.mojang.brigadier.arguments.StringArgumentType.word())
                        .then(CommandManager.argument("amount", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
                            .executes(ctx -> {
                                String targetName = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "target");
                                int amount = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "amount");
                                ctx.getSource().sendFeedback(() -> Text.literal("§7[ServerCandy] Отправка начисления " + amount + " 🍬 игроку " + targetName + " в БД сайта..."), false);
                                com.servercandy.coins.api.CandyApiClient.getInstance().addBalanceAsync(targetName, amount).thenAccept(res -> {
                                    ctx.getSource().getServer().execute(() -> {
                                        if (res.success) {
                                            ctx.getSource().sendFeedback(() -> Text.literal("§a[ServerCandy] Игроку §b" + targetName + " §aвыдано §e" + amount + " §6🍬 §aв базу сайта! Новый баланс: §e" + res.balance + " §6🍬"), true);
                                            ServerPlayerEntity online = ctx.getSource().getServer().getPlayerManager().getPlayer(targetName);
                                            if (online != null && !online.isDisconnected()) {
                                                online.playSoundToPlayer(net.minecraft.sound.SoundEvents.ENTITY_PLAYER_LEVELUP, net.minecraft.sound.SoundCategory.PLAYERS, 1.0f, 1.0f);
                                                online.sendMessage(Text.literal("§a✔ Вам начислено §e" + amount + " §6🍬 §a(Candy Coins)! Текущий баланс в БД: §e" + res.balance + " §6🍬"), false);
                                            }
                                        } else {
                                            ctx.getSource().sendFeedback(() -> Text.literal("§c[ServerCandy] Ошибка начисления в БД сайта: " + res.error), false);
                                        }
                                    });
                                });
                                return 1;
                            })
                        )
                    )
                )
                .then(CommandManager.literal("add")
                    .requires(src -> src.hasPermissionLevel(2))
                    .then(CommandManager.argument("target", com.mojang.brigadier.arguments.StringArgumentType.word())
                        .then(CommandManager.argument("amount", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
                            .executes(ctx -> {
                                String targetName = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "target");
                                int amount = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "amount");
                                ctx.getSource().sendFeedback(() -> Text.literal("§7[ServerCandy] Отправка добавления " + amount + " 🍬 игроку " + targetName + " в БД сайта..."), false);
                                com.servercandy.coins.api.CandyApiClient.getInstance().addBalanceAsync(targetName, amount).thenAccept(res -> {
                                    ctx.getSource().getServer().execute(() -> {
                                        if (res.success) {
                                            ctx.getSource().sendFeedback(() -> Text.literal("§a[ServerCandy] Игроку §b" + targetName + " §aдобавлено §e" + amount + " §6🍬 §aв базу сайта! Новый баланс: §e" + res.balance + " §6🍬"), true);
                                            ServerPlayerEntity online = ctx.getSource().getServer().getPlayerManager().getPlayer(targetName);
                                            if (online != null && !online.isDisconnected()) {
                                                online.playSoundToPlayer(net.minecraft.sound.SoundEvents.ENTITY_PLAYER_LEVELUP, net.minecraft.sound.SoundCategory.PLAYERS, 1.0f, 1.0f);
                                                online.sendMessage(Text.literal("§a✔ Вам начислено §e" + amount + " §6🍬 §a(Candy Coins)! Текущий баланс в БД: §e" + res.balance + " §6🍬"), false);
                                            }
                                        } else {
                                            ctx.getSource().sendFeedback(() -> Text.literal("§c[ServerCandy] Ошибка начисления в БД сайта: " + res.error), false);
                                        }
                                    });
                                });
                                return 1;
                            })
                        )
                    )
                )
                .then(CommandManager.literal("set")
                    .requires(src -> src.hasPermissionLevel(2))
                    .then(CommandManager.argument("target", com.mojang.brigadier.arguments.StringArgumentType.word())
                        .then(CommandManager.argument("amount", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0))
                            .executes(ctx -> {
                                String targetName = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "target");
                                int amount = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "amount");
                                ctx.getSource().sendFeedback(() -> Text.literal("§7[ServerCandy] Отправка установки баланса игрока " + targetName + " на " + amount + " 🍬 в БД сайта..."), false);
                                com.servercandy.coins.api.CandyApiClient.getInstance().setBalanceAsync(targetName, amount).thenAccept(res -> {
                                    ctx.getSource().getServer().execute(() -> {
                                        if (res.success) {
                                            ctx.getSource().sendFeedback(() -> Text.literal("§a[ServerCandy] Баланс игрока §b" + targetName + " §aв базе данных сайта установлен на §e" + res.balance + " §6🍬"), true);
                                            ServerPlayerEntity online = ctx.getSource().getServer().getPlayerManager().getPlayer(targetName);
                                            if (online != null && !online.isDisconnected()) {
                                                online.playSoundToPlayer(net.minecraft.sound.SoundEvents.ENTITY_PLAYER_LEVELUP, net.minecraft.sound.SoundCategory.PLAYERS, 1.0f, 1.0f);
                                                online.sendMessage(Text.literal("§a✔ Ваш баланс в базе данных сайта установлен на §e" + res.balance + " §6🍬"), false);
                                            }
                                        } else {
                                            ctx.getSource().sendFeedback(() -> Text.literal("§c[ServerCandy] Ошибка установки баланса в БД сайта: " + res.error), false);
                                        }
                                    });
                                });
                                return 1;
                            })
                        )
                    )
                )
                .then(CommandManager.argument("target", EntityArgumentType.player())
                    .requires(src -> src.hasPermissionLevel(2))
                    .executes(ctx -> {
                        ServerCommandSource source = ctx.getSource();
                        ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "target");
                        queryAndSendBalance(source, target, target.getName().getString(), false);
                        return 1;
                    })
                )
        );
    }

    private static void queryAndSendBalance(ServerCommandSource source, ServerPlayerEntity target, String targetUsername, boolean isSelf) {
        if (com.servercandy.coins.api.CandyApiConfigLoader.get().enabled) {
            com.servercandy.coins.api.CandyApiClient.getInstance().getBalanceAsync(targetUsername).thenAccept(res -> {
                source.getServer().execute(() -> {
                    if (!res.success) {
                        source.sendFeedback(() -> Text.literal("§c[ServerCandy] Ошибка: Не удалось загрузить баланс: " + res.error), false);
                        return;
                    }
                    displayBalance(source, targetUsername, res.balance, isSelf);
                });
            });
            return;
        }

        CandyDatabaseManager.getInstance().getBalanceAsync(targetUsername).thenAccept(balance -> {
            source.getServer().execute(() -> {
                if (balance < 0) {
                    source.sendFeedback(() -> Text.literal("§c[ServerCandy] Ошибка: Не удалось загрузить баланс из базы данных. Попробуйте позже."), false);
                    if (source.hasPermissionLevel(2)) {
                        String err = CandyDatabaseManager.getInstance().getLastErrorMessage();
                        source.sendFeedback(() -> Text.literal("§e[ПРИЧИНА] §c" + err), false);
                        CandyDatabaseConfig cfg = CandyDatabaseConfigLoader.get();
                        source.sendFeedback(() -> Text.literal("§7[Подключение] " + cfg.user + "@" + cfg.host + ":" + cfg.port + "/" + cfg.database), false);
                    }
                    return;
                }
                displayBalance(source, targetUsername, balance, isSelf);
            });
        });
    }

    private static void displayBalance(ServerCommandSource source, String targetUsername, int balance, boolean isSelf) {
        if (isSelf) {
            source.sendFeedback(() -> Text.literal("§8========================================"), false);
            source.sendFeedback(() -> Text.literal("§7[§6БАЛАНС§7] §fВаш счёт: §e§l" + balance + " §6🍬"), false);
            String bot = CandyDatabaseConfigLoader.get().telegramBotUsername;
            if (bot != null && !bot.isBlank()) {
                source.sendFeedback(() -> Text.literal("§7Пополнить баланс в Telegram: §a@" + bot), false);
            }
            source.sendFeedback(() -> Text.literal("§7Магазин снабжения в игре: §b/donate"), false);
            source.sendFeedback(() -> Text.literal("§8========================================"), false);
        } else {
            source.sendFeedback(() -> Text.literal("§7[§6БАЛАНС§7] §fБаланс игрока §e" + targetUsername + "§f: §e§l" + balance + " §6🍬"), false);
        }
    }
}

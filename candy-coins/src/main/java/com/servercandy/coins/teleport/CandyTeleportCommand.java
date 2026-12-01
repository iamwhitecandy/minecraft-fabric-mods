package com.servercandy.coins.teleport;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.Set;
import java.util.UUID;

public class CandyTeleportCommand {
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        var mgr = CandyTeleportManager.getInstance();

        dispatcher.register(CommandManager.literal("warp")
                .requires(src -> true)
                .executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                    if (player == null) return 0;
                    Set<String> warps = mgr.getWarpNames();
                    if (warps.isEmpty()) {
                        ctx.getSource().sendFeedback(() -> Text.literal("§7[Варпы] Доступных варпов пока нет."), false);
                        return 1;
                    }
                    ctx.getSource().sendFeedback(() -> Text.literal("§6§lДоступные варпы: §e" + String.join("§7, §e", warps)), false);
                    ctx.getSource().sendFeedback(() -> Text.literal("§7Используйте: §b/warp <название> §7(например, §b/warp safezone§7)"), false);
                    return 1;
                })
                .then(CommandManager.argument("name", StringArgumentType.word())
                        .suggests((ctx, b) -> CommandSource.suggestMatching(mgr.getWarpNames(), b))
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            if (player == null) return 0;
                            String name = StringArgumentType.getString(ctx, "name");
                            CandyTeleportManager.LocationData loc = mgr.getWarp(name);
                            if (loc == null) {
                                ctx.getSource().sendError(Text.literal("§c[Варп] Точка '" + name + "' не найдена."));
                                return 0;
                            }
                            mgr.requestTeleport(player, loc, "на варп §e" + name);
                            return 1;
                        })
                )
        );

        dispatcher.register(CommandManager.literal("warps")
                .requires(src -> true)
                .executes(ctx -> {
                    Set<String> warps = mgr.getWarpNames();
                    if (warps.isEmpty()) {
                        ctx.getSource().sendFeedback(() -> Text.literal("§7[Варпы] Доступных варпов пока нет."), false);
                    } else {
                        ctx.getSource().sendFeedback(() -> Text.literal("§6§lДоступные варпы: §e" + String.join("§7, §e", warps)), false);
                    }
                    return 1;
                })
        );

        dispatcher.register(CommandManager.literal("setwarp")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("name", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            if (player == null) return 0;
                            String name = StringArgumentType.getString(ctx, "name");
                            mgr.setWarp(name, player);
                            ctx.getSource().sendFeedback(() -> Text.literal("§a✔ Варп §e" + name + " §aуспешно установлен на вашей позиции!"), true);
                            return 1;
                        })
                )
        );

        dispatcher.register(CommandManager.literal("delwarp")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("name", StringArgumentType.word())
                        .suggests((ctx, b) -> CommandSource.suggestMatching(mgr.getWarpNames(), b))
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "name");
                            if (mgr.deleteWarp(name)) {
                                ctx.getSource().sendFeedback(() -> Text.literal("§a✔ Варп §e" + name + " §aудален."), true);
                                return 1;
                            } else {
                                ctx.getSource().sendError(Text.literal("§cВарп §e" + name + " §cне найден."));
                                return 0;
                            }
                        })
                )
        );

        dispatcher.register(CommandManager.literal("sethome")
                .requires(src -> true)
                .executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                    if (player == null) return 0;
                    int max = mgr.getMaxHomes(player);
                    if (max <= 0) {
                        ctx.getSource().sendError(Text.literal("§cУстановка точек дома доступна только с привилегией VIP и выше. Подробнее: §b/donate"));
                        return 0;
                    }
                    if (mgr.setHome(player, "home")) {
                        ctx.getSource().sendFeedback(() -> Text.literal("§a✔ Точка дома установлена! Используйте §b/home §aдля телепортации."), false);
                        return 1;
                    } else {
                        ctx.getSource().sendError(Text.literal("§cВы достигли лимита точек дома (максимум " + max + "). Удалите старую через /delhome <имя>."));
                        return 0;
                    }
                })
                .then(CommandManager.argument("name", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            if (player == null) return 0;
                            String name = StringArgumentType.getString(ctx, "name");
                            int max = mgr.getMaxHomes(player);
                            if (max <= 0) {
                                ctx.getSource().sendError(Text.literal("§cУстановка точек дома доступна только с привилегией VIP и выше. Подробнее: §b/donate"));
                                return 0;
                            }
                            if (mgr.setHome(player, name)) {
                                ctx.getSource().sendFeedback(() -> Text.literal("§a✔ Точка дома §e" + name + " §aустановлена!"), false);
                                return 1;
                            } else {
                                ctx.getSource().sendError(Text.literal("§cВы достигли лимита точек дома (максимум " + max + "). Удалите старую через /delhome <имя>."));
                                return 0;
                            }
                        })
                )
        );

        dispatcher.register(CommandManager.literal("home")
                .requires(src -> true)
                .executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                    if (player == null) return 0;
                    CandyTeleportManager.LocationData loc = mgr.getHome(player, "home");
                    if (loc == null) {
                        Set<String> homes = mgr.getHomes(player);
                        if (homes.isEmpty()) {
                            ctx.getSource().sendError(Text.literal("§cУ вас нет сохраненных точек дома. Установите через §b/sethome§c."));
                            return 0;
                        }
                        ctx.getSource().sendFeedback(() -> Text.literal("§6Ваши дома: §e" + String.join("§7, §e", homes)), false);
                        ctx.getSource().sendFeedback(() -> Text.literal("§7Используйте: §b/home <название>"), false);
                        return 1;
                    }
                    mgr.requestTeleport(player, loc, "домой");
                    return 1;
                })
                .then(CommandManager.argument("name", StringArgumentType.word())
                        .suggests((ctx, b) -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            if (player != null) {
                                return CommandSource.suggestMatching(mgr.getHomes(player), b);
                            }
                            return b.buildFuture();
                        })
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            if (player == null) return 0;
                            String name = StringArgumentType.getString(ctx, "name");
                            CandyTeleportManager.LocationData loc = mgr.getHome(player, name);
                            if (loc == null) {
                                ctx.getSource().sendError(Text.literal("§cТочка дома '" + name + "' не найдена."));
                                return 0;
                            }
                            mgr.requestTeleport(player, loc, "в дом §e" + name);
                            return 1;
                        })
                )
        );

        dispatcher.register(CommandManager.literal("delhome")
                .requires(src -> true)
                .executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                    if (player == null) return 0;
                    if (mgr.deleteHome(player, "home")) {
                        ctx.getSource().sendFeedback(() -> Text.literal("§a✔ Точка дома удалена."), false);
                        return 1;
                    }
                    ctx.getSource().sendError(Text.literal("§cТочка дома по умолчанию не найдена."));
                    return 0;
                })
                .then(CommandManager.argument("name", StringArgumentType.word())
                        .suggests((ctx, b) -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            if (player != null) {
                                return CommandSource.suggestMatching(mgr.getHomes(player), b);
                            }
                            return b.buildFuture();
                        })
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            if (player == null) return 0;
                            String name = StringArgumentType.getString(ctx, "name");
                            if (mgr.deleteHome(player, name)) {
                                ctx.getSource().sendFeedback(() -> Text.literal("§a✔ Точка дома §e" + name + " §aудалена."), false);
                                return 1;
                            }
                            ctx.getSource().sendError(Text.literal("§cТочка дома '" + name + "' не найдена."));
                            return 0;
                        })
                )
        );

        dispatcher.register(CommandManager.literal("homes")
                .requires(src -> true)
                .executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                    if (player == null) return 0;
                    Set<String> homes = mgr.getHomes(player);
                    if (homes.isEmpty()) {
                        ctx.getSource().sendFeedback(() -> Text.literal("§7У вас пока нет точек дома. Создайте: §b/sethome"), false);
                    } else {
                        ctx.getSource().sendFeedback(() -> Text.literal("§6§lВаши дома: §e" + String.join("§7, §e", homes)), false);
                    }
                    return 1;
                })
        );

        dispatcher.register(CommandManager.literal("tpa")
                .requires(src -> true)
                .then(CommandManager.argument("target", StringArgumentType.word())
                        .suggests((ctx, b) -> CommandSource.suggestMatching(ctx.getSource().getServer().getPlayerNames(), b))
                        .executes(ctx -> {
                            ServerPlayerEntity sender = ctx.getSource().getPlayer();
                            if (sender == null) return 0;
                            String targetName = StringArgumentType.getString(ctx, "target");
                            ServerPlayerEntity target = ctx.getSource().getServer().getPlayerManager().getPlayer(targetName);
                            if (target == null || target.isDisconnected()) {
                                ctx.getSource().sendError(Text.literal("§cИгрок '" + targetName + "' не в сети."));
                                return 0;
                            }
                            if (target.getUuid().equals(sender.getUuid())) {
                                ctx.getSource().sendError(Text.literal("§cНельзя отправить запрос на телепортацию самому себе."));
                                return 0;
                            }

                            mgr.sendTpaRequest(sender, target);
                            sender.sendMessage(Text.literal("§a[TPA] Запрос на телепортацию отправлен игроку §b" + target.getName().getString() + "§a (истекает через 60 сек)."), false);

                            target.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.PLAYERS, 1.0f, 1.5f);
                            target.sendMessage(Text.literal("§8========================================"), false);
                            target.sendMessage(Text.literal("§e§l[TPA] §fИгрок §b" + sender.getName().getString() + " §fхочет телепортироваться к вам!"), false);
                            target.sendMessage(Text.literal("§aПринять: §b/tpaccept  §8|  §cОтклонить: §b/tpdeny"), false);
                            target.sendMessage(Text.literal("§8========================================"), false);
                            return 1;
                        })
                )
        );

        dispatcher.register(CommandManager.literal("tpaccept")
                .requires(src -> true)
                .executes(ctx -> {
                    ServerPlayerEntity target = ctx.getSource().getPlayer();
                    if (target == null) return 0;
                    CandyTeleportManager.TpaRequest req = mgr.getPendingTpa(target.getUuid());
                    if (req == null) {
                        ctx.getSource().sendError(Text.literal("§cУ вас нет активных запросов на телепортацию."));
                        return 0;
                    }

                    ServerPlayerEntity sender = ctx.getSource().getServer().getPlayerManager().getPlayer(req.senderUuid());
                    mgr.removePendingTpa(target.getUuid());

                    if (sender == null || sender.isDisconnected()) {
                        ctx.getSource().sendError(Text.literal("§cИгрок, отправивший запрос, вышел из игры."));
                        return 0;
                    }

                    target.sendMessage(Text.literal("§a✔ Вы приняли запрос игрока §b" + sender.getName().getString() + "§a."), false);
                    target.sendMessage(Text.literal("§7Телепортация начнется через 15 секунд (если игрок не сдвинется с места)."), false);

                    mgr.requestTeleport(sender, new CandyTeleportManager.LocationData(target), target.getUuid(), "к игроку §b" + target.getName().getString());
                    return 1;
                })
        );

        dispatcher.register(CommandManager.literal("tpdeny")
                .requires(src -> true)
                .executes(ctx -> {
                    ServerPlayerEntity target = ctx.getSource().getPlayer();
                    if (target == null) return 0;
                    CandyTeleportManager.TpaRequest req = mgr.getPendingTpa(target.getUuid());
                    if (req == null) {
                        ctx.getSource().sendError(Text.literal("§cУ вас нет активных запросов на телепортацию."));
                        return 0;
                    }

                    mgr.removePendingTpa(target.getUuid());
                    ServerPlayerEntity sender = ctx.getSource().getServer().getPlayerManager().getPlayer(req.senderUuid());
                    if (sender != null && !sender.isDisconnected()) {
                        sender.sendMessage(Text.literal("§c✖ Игрок §b" + target.getName().getString() + " §cотклонил ваш запрос на телепортацию."), false);
                    }
                    target.sendMessage(Text.literal("§eЗапрос на телепортацию отклонен."), false);
                    return 1;
                })
        );
    }
}

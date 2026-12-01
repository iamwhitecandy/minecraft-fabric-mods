package com.servercandy.coins.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.servercandy.coins.kit.CandyKit;
import com.servercandy.coins.kit.CandyKitManager;
import com.servercandy.coins.kit.CandyKitScreenHandler;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

public class CandyKitCommand {
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        var kitCmd = CommandManager.literal("kit")
                .requires(src -> true)
                .executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                    if (player == null) {
                        ctx.getSource().sendFeedback(() -> Text.literal("§cЭту команду может использовать только игрок."), false);
                        return 0;
                    }
                    CandyKitScreenHandler.open(player);
                    return 1;
                })
                .then(CommandManager.literal("reset")
                        .requires(src -> src.hasPermissionLevel(2))
                        .then(CommandManager.argument("player", StringArgumentType.word())
                                .suggests((ctx, builder) -> CommandSource.suggestMatching(ctx.getSource().getServer().getPlayerNames(), builder))
                                .executes(ctx -> {
                                    String playerName = StringArgumentType.getString(ctx, "player");
                                    ServerPlayerEntity target = ctx.getSource().getServer().getPlayerManager().getPlayer(playerName);
                                    if (target == null) {
                                        ctx.getSource().sendError(Text.literal("§cИгрок " + playerName + " не найден в сети."));
                                        return 0;
                                    }
                                    CandyKitManager.getInstance().resetCooldown(target.getUuid(), null);
                                    ctx.getSource().sendFeedback(() -> Text.literal("§a[CandyKits] Перезарядка всех наборов для " + playerName + " сброшена!"), true);
                                    return 1;
                                })
                                .then(CommandManager.argument("kit", StringArgumentType.word())
                                        .suggests((ctx, builder) -> CommandSource.suggestMatching(
                                                CandyKitManager.getInstance().getAllKits().stream().map(CandyKit::getId), builder))
                                        .executes(ctx -> {
                                            String playerName = StringArgumentType.getString(ctx, "player");
                                            String kitId = StringArgumentType.getString(ctx, "kit");
                                            ServerPlayerEntity target = ctx.getSource().getServer().getPlayerManager().getPlayer(playerName);
                                            if (target == null) {
                                                ctx.getSource().sendError(Text.literal("§cИгрок " + playerName + " не найден в сети."));
                                                return 0;
                                            }
                                            CandyKitManager.getInstance().resetCooldown(target.getUuid(), kitId);
                                            ctx.getSource().sendFeedback(() -> Text.literal("§a[CandyKits] Перезарядка кита " + kitId + " для " + playerName + " сброшена!"), true);
                                            return 1;
                                        })
                                )
                        )
                )
                .then(CommandManager.argument("name", StringArgumentType.word())
                        .suggests((ctx, builder) -> CommandSource.suggestMatching(
                                CandyKitManager.getInstance().getAllKits().stream().map(CandyKit::getId), builder))
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            if (player == null) {
                                ctx.getSource().sendFeedback(() -> Text.literal("§cЭту команду может использовать только игрок."), false);
                                return 0;
                            }
                            String kitId = StringArgumentType.getString(ctx, "name");
                            claimDirect(ctx.getSource(), player, kitId);
                            return 1;
                        })
                );

        dispatcher.register(kitCmd);

        dispatcher.register(CommandManager.literal("kits")
                .requires(src -> true)
                .executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                    if (player == null) {
                        ctx.getSource().sendFeedback(() -> Text.literal("§cЭту команду может использовать только игрок."), false);
                        return 0;
                    }
                    CandyKitScreenHandler.open(player);
                    return 1;
                })
        );
    }

    private static void claimDirect(ServerCommandSource source, ServerPlayerEntity player, String kitId) {
        CandyKitManager km = CandyKitManager.getInstance();
        CandyKit kit = km.getKit(kitId);
        if (kit == null) {
            source.sendError(Text.literal("§c[CandyKits] Кит '" + kitId + "' не существует! Используйте /kit для просмотра списка."));
            return;
        }

        CandyKitManager.ClaimResult result = km.claimKit(player, kitId);
        switch (result) {
            case SUCCESS -> {
                source.sendFeedback(() -> Text.literal("§a✔ Вы успешно получили " + kit.getName() + "§a!"), false);
            }
            case ON_COOLDOWN -> {
                player.playSoundToPlayer(SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.7f, 1.2f);
                long rem = km.getRemainingCooldownSeconds(player.getUuid(), kitId);
                source.sendFeedback(() -> Text.literal("§c⏳ Этот набор еще на перезарядке! Осталось: §e" + CandyKitManager.formatDuration(rem)), false);
            }
            case NO_PERMISSION -> {
                player.playSoundToPlayer(SoundEvents.BLOCK_CHEST_LOCKED, SoundCategory.PLAYERS, 0.8f, 1.0f);
                source.sendFeedback(() -> Text.literal("§c✖ У вас нет прав на этот набор! Приобрести статус можно в меню §e/donate§c."), false);
            }
            case NOT_FOUND -> {
                source.sendError(Text.literal("§c[CandyKits] Кит не найден."));
            }
        }
    }
}

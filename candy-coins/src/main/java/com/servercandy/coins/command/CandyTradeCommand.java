package com.servercandy.coins.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.servercandy.coins.trade.TradeManager;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public class CandyTradeCommand {
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
                CommandManager.literal("trade")
                        .requires(src -> true)
                        .then(CommandManager.literal("accept")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                                    if (player == null) {
                                        ctx.getSource().sendFeedback(() -> Text.literal("§cТолько игроки могут совершать обмен."), false);
                                        return 0;
                                    }
                                    TradeManager.getInstance().acceptRequest(player, null);
                                    return 1;
                                })
                                .then(CommandManager.argument("player", StringArgumentType.word())
                                        .suggests((ctx, builder) -> CommandSource.suggestMatching(ctx.getSource().getServer().getPlayerNames(), builder))
                                        .executes(ctx -> {
                                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                                            if (player == null) return 0;
                                            String senderName = StringArgumentType.getString(ctx, "player");
                                            TradeManager.getInstance().acceptRequest(player, senderName);
                                            return 1;
                                        })
                                )
                        )
                        .then(CommandManager.literal("deny")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                                    if (player == null) return 0;
                                    TradeManager.getInstance().denyRequest(player, null);
                                    return 1;
                                })
                                .then(CommandManager.argument("player", StringArgumentType.word())
                                        .suggests((ctx, builder) -> CommandSource.suggestMatching(ctx.getSource().getServer().getPlayerNames(), builder))
                                        .executes(ctx -> {
                                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                                            if (player == null) return 0;
                                            String senderName = StringArgumentType.getString(ctx, "player");
                                            TradeManager.getInstance().denyRequest(player, senderName);
                                            return 1;
                                        })
                                )
                        )
                        .then(CommandManager.literal("cancel")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                                    if (player == null) return 0;
                                    TradeManager.getInstance().cancelSession(player, "Игрок отменил обмен.");
                                    return 1;
                                })
                        )
                        .then(CommandManager.argument("target", EntityArgumentType.player())
                                .executes(ctx -> {
                                    ServerPlayerEntity sender = ctx.getSource().getPlayer();
                                    if (sender == null) {
                                        ctx.getSource().sendFeedback(() -> Text.literal("§cТолько игроки могут совершать обмен."), false);
                                        return 0;
                                    }
                                    ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "target");
                                    TradeManager.getInstance().sendRequest(sender, target);
                                    return 1;
                                })
                        )
                        .executes(ctx -> {
                            ctx.getSource().sendFeedback(() -> Text.literal("§6[ServerCandy Trade] §fИспользование: §b/trade <игрок>§f, §b/trade accept [игрок]§f, §b/trade deny [игрок]§f, §b/trade cancel"), false);
                            return 1;
                        })
        );
    }
}

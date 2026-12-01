package com.servercandy.coins.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.servercandy.coins.net.ShopNetworking;
import com.servercandy.coins.shop.ShopRegistry;
import com.servercandy.coins.util.NpcCheckHelper;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public class CandyShopCommand {
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
            CommandManager.literal("candyshop")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("open")
                    .then(CommandManager.argument("category", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            boolean isConsole = ctx.getSource().getEntity() == null;
                            if (!isConsole && !NpcCheckHelper.isNearNpc(player, NpcCheckHelper.DEFAULT_NPC_RADIUS)) {
                                ctx.getSource().sendError(Text.literal("§cПоблизости не найден торговец!"));
                                return 0;
                            }
                            String cat = StringArgumentType.getString(ctx, "category");
                            ShopNetworking.openShopFor(player, cat, null);
                            return 1;
                        })
                        .then(CommandManager.argument("target", EntityArgumentType.player())
                            .executes(ctx -> {
                                ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "target");
                                boolean isConsole = ctx.getSource().getEntity() == null;
                                if (!isConsole && !NpcCheckHelper.isNearNpc(target, NpcCheckHelper.DEFAULT_NPC_RADIUS)) {
                                    ctx.getSource().sendError(Text.literal("§cИгрок " + target.getName().getString() + " находится слишком далеко от торговца!"));
                                    return 0;
                                }
                                String cat = StringArgumentType.getString(ctx, "category");
                                ShopNetworking.openShopFor(target, cat, null);
                                return 1;
                            })
                        )
                    )
                    .executes(ctx -> {
                        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                        boolean isConsole = ctx.getSource().getEntity() == null;
                        if (!isConsole && !NpcCheckHelper.isNearNpc(player, NpcCheckHelper.DEFAULT_NPC_RADIUS)) {
                            ctx.getSource().sendError(Text.literal("§cПоблизости не найден торговец!"));
                            return 0;
                        }
                        ShopNetworking.openShopFor(player, "ALL", null);
                        return 1;
                    })
                )
                .then(CommandManager.literal("reload")
                    .requires(source -> source.hasPermissionLevel(2))
                    .executes(ctx -> {
                        int count = ShopRegistry.reload();
                        ctx.getSource().sendFeedback(
                            () -> Text.literal("§aМагазин перезагружен! Загружено " + count + " товаров."),
                            true
                        );
                        return count;
                    })
                )
                .executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                    boolean isConsole = ctx.getSource().getEntity() == null;
                    if (!isConsole && !NpcCheckHelper.isNearNpc(player, NpcCheckHelper.DEFAULT_NPC_RADIUS)) {
                        ctx.getSource().sendError(Text.literal("§cПоблизости не найден торговец!"));
                        return 0;
                    }
                    ShopNetworking.openShopFor(player, "ALL", null);
                    return 1;
                })
        );
    }
}

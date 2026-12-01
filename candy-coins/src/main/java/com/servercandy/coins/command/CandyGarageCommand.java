package com.servercandy.coins.command;

import com.mojang.brigadier.CommandDispatcher;
import com.servercandy.coins.net.StorageNetworking;
import com.servercandy.coins.util.NpcCheckHelper;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public class CandyGarageCommand {
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
            CommandManager.literal("candygarage")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.literal("open")
                    .executes(ctx -> {
                        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                        boolean isConsole = ctx.getSource().getEntity() == null;
                        if (!isConsole && !NpcCheckHelper.isNearNpc(player, NpcCheckHelper.DEFAULT_NPC_RADIUS)) {
                            ctx.getSource().sendError(Text.literal("§cПоблизости не найден парковщик!"));
                            return 0;
                        }
                        StorageNetworking.openValet(player, player, false);
                        return 1;
                    })
                    .then(CommandManager.argument("target", EntityArgumentType.player())
                        .executes(ctx -> {
                            ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "target");
                            boolean isConsole = ctx.getSource().getEntity() == null;
                            if (!isConsole && !NpcCheckHelper.isNearNpc(target, NpcCheckHelper.DEFAULT_NPC_RADIUS)) {
                                ctx.getSource().sendError(Text.literal("§cИгрок " + target.getName().getString() + " находится слишком далеко от парковщика!"));
                                return 0;
                            }
                            StorageNetworking.openValet(target, target, false);
                            return 1;
                        })
                    )
                )
                .then(CommandManager.literal("admin")
                    .requires(src -> src.hasPermissionLevel(2))
                    .then(CommandManager.literal("view")
                        .then(CommandManager.argument("target", EntityArgumentType.player())
                            .executes(ctx -> {
                                ServerPlayerEntity admin = ctx.getSource().getPlayerOrThrow();
                                ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "target");
                                StorageNetworking.openValet(admin, target, true);
                                admin.sendMessage(Text.literal("§6[ADMIN] Открыт гараж игрока: §e" + target.getName().getString()), false);
                                return 1;
                            })
                        )
                    )
                )
                .executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                    boolean isConsole = ctx.getSource().getEntity() == null;
                    if (!isConsole && !NpcCheckHelper.isNearNpc(player, NpcCheckHelper.DEFAULT_NPC_RADIUS)) {
                        ctx.getSource().sendError(Text.literal("§cПоблизости не найден парковщик!"));
                        return 0;
                    }
                    StorageNetworking.openValet(player, player, false);
                    return 1;
                })
        );
    }
}

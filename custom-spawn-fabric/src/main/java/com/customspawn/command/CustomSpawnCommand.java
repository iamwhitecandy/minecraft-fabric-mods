package com.customspawn.command;

import com.customspawn.config.ConfigManager;
import com.customspawn.config.ModConfig;
import com.customspawn.logic.SpawnManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public class CustomSpawnCommand {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("customspawn")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("reload")
                        .executes(CustomSpawnCommand::executeReload))
                .then(CommandManager.literal("list")
                        .executes(CustomSpawnCommand::executeList))
                .then(CommandManager.literal("add")
                        .executes(ctx -> executeAdd(ctx, 15, "Spawn #" + (ConfigManager.getConfig().spawnPoints.size() + 1)))
                        .then(CommandManager.argument("radius", IntegerArgumentType.integer(0))
                                .executes(ctx -> executeAdd(ctx, IntegerArgumentType.getInteger(ctx, "radius"), "Spawn #" + (ConfigManager.getConfig().spawnPoints.size() + 1)))
                                .then(CommandManager.argument("name", StringArgumentType.greedyString())
                                        .executes(ctx -> executeAdd(ctx, IntegerArgumentType.getInteger(ctx, "radius"), StringArgumentType.getString(ctx, "name"))))))
                .then(CommandManager.literal("remove")
                        .then(CommandManager.argument("index", IntegerArgumentType.integer(1))
                                .executes(CustomSpawnCommand::executeRemove)))
                .then(CommandManager.literal("test")
                        .executes(CustomSpawnCommand::executeTest))
                .then(CommandManager.literal("toggle")
                        .executes(CustomSpawnCommand::executeToggle))
                .then(CommandManager.literal("knockback")
                        .executes(CustomSpawnCommand::executeToggleKnockback))
        );
    }

    private static int executeReload(CommandContext<ServerCommandSource> context) {
        ConfigManager.loadConfig();
        ModConfig config = ConfigManager.getConfig();
        context.getSource().sendFeedback(() -> Text.literal("CustomSpawn configuration reloaded! Active points: " + config.spawnPoints.size())
                .formatted(Formatting.GREEN), true);
        return 1;
    }

    private static int executeToggle(CommandContext<ServerCommandSource> context) {
        ModConfig config = ConfigManager.getConfig();
        config.enabled = !config.enabled;
        ConfigManager.saveConfig();
        boolean enabled = config.enabled;
        context.getSource().sendFeedback(() -> Text.literal("CustomSpawn is now: " + (enabled ? "ENABLED" : "DISABLED"))
                .formatted(enabled ? Formatting.GREEN : Formatting.RED), true);
        return 1;
    }

    private static int executeToggleKnockback(CommandContext<ServerCommandSource> context) {
        ModConfig config = ConfigManager.getConfig();
        config.disablePlayerKnockback = !config.disablePlayerKnockback;
        ConfigManager.saveConfig();
        boolean disabled = config.disablePlayerKnockback;
        context.getSource().sendFeedback(() -> Text.literal("Player knockback is now: " + (disabled ? "DISABLED (no knockback)" : "ENABLED (vanilla knockback)"))
                .formatted(disabled ? Formatting.GREEN : Formatting.YELLOW), true);
        return 1;
    }

    private static int executeList(CommandContext<ServerCommandSource> context) {
        ModConfig config = ConfigManager.getConfig();
        List<ModConfig.SpawnPoint> points = config.spawnPoints;

        if (points.isEmpty()) {
            context.getSource().sendFeedback(() -> Text.literal("No spawn points configured. Use /customspawn add [radius] [name]")
                    .formatted(Formatting.YELLOW), false);
            return 1;
        }

        context.getSource().sendFeedback(() -> Text.literal("--- Configured Spawn Points (" + points.size() + ") ---")
                .formatted(Formatting.GOLD), false);

        for (int i = 0; i < points.size(); i++) {
            ModConfig.SpawnPoint pt = points.get(i);
            int index = i + 1;
            MutableText text = Text.literal("[" + index + "] " + pt.name + " ")
                    .formatted(pt.enabled ? Formatting.GREEN : Formatting.GRAY)
                    .append(Text.literal(String.format("(%.0f, %.0f, %.0f, r=%d) in %s", pt.x, pt.y, pt.z, pt.radius, pt.dimension))
                            .formatted(Formatting.AQUA));

            MutableText removeBtn = Text.literal(" [X]")
                    .styled(style -> style
                            .withColor(Formatting.RED)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/customspawn remove " + index))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal("Click to delete"))));

            text.append(removeBtn);
            context.getSource().sendFeedback(() -> text, false);
        }
        return 1;
    }

    private static int executeAdd(CommandContext<ServerCommandSource> context, int radius, String name) {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("This command must be executed by a player."));
            return 0;
        }

        ModConfig.SpawnPoint pt = new ModConfig.SpawnPoint(
                name,
                player.getServerWorld().getRegistryKey().getValue().toString(),
                player.getX(),
                player.getY(),
                player.getZ(),
                radius,
                player.getYaw(),
                player.getPitch()
        );

        ModConfig config = ConfigManager.getConfig();
        config.spawnPoints.add(pt);
        ConfigManager.saveConfig();

        source.sendFeedback(() -> Text.literal("Added spawn point '" + name + "' at (" +
                String.format("%.1f", pt.x) + ", " +
                String.format("%.1f", pt.y) + ", " +
                String.format("%.1f", pt.z) + ") with radius " + radius + " in " + pt.dimension)
                .formatted(Formatting.GREEN), true);
        return 1;
    }

    private static int executeRemove(CommandContext<ServerCommandSource> context) {
        int index = IntegerArgumentType.getInteger(context, "index");
        ModConfig config = ConfigManager.getConfig();
        if (index < 1 || index > config.spawnPoints.size()) {
            context.getSource().sendError(Text.literal("Invalid spawn point index: " + index));
            return 0;
        }

        ModConfig.SpawnPoint removed = config.spawnPoints.remove(index - 1);
        ConfigManager.saveConfig();

        context.getSource().sendFeedback(() -> Text.literal("Removed spawn point: " + removed.name)
                .formatted(Formatting.YELLOW), true);
        return 1;
    }

    private static int executeTest(CommandContext<ServerCommandSource> context) {
        ServerPlayerEntity player = context.getSource().getPlayer();
        if (player == null) {
            context.getSource().sendError(Text.literal("Only players can test spawn points."));
            return 0;
        }

        boolean success = SpawnManager.teleportToCustomSpawn(player);
        if (success) {
            context.getSource().sendFeedback(() -> Text.literal("Teleported to test spawn location!")
                    .formatted(Formatting.GREEN), false);
            return 1;
        } else {
            context.getSource().sendError(Text.literal("Failed to calculate spawn location. Check config."));
            return 0;
        }
    }
}

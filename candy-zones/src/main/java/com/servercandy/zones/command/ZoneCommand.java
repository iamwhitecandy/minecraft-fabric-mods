package com.servercandy.zones.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.geometry.CircleZone;
import com.servercandy.zones.geometry.RectangleZone;
import com.servercandy.zones.model.Zone;
import com.servercandy.zones.model.ZoneFlags;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/**
 * Admin management commands for CandyZones:
 * - /zone list
 * - /zone info <id>
 * - /zone pos1
 * - /zone pos2
 * - /zone create <id> circle <radius>
 * - /zone create <id> rect
 * - /zone flag <id> <flag> <true|false>
 * - /zone remove <id>
 * - /zone reload
 */
public class ZoneCommand {

    private static final Map<UUID, BlockPos> pos1Map = new ConcurrentHashMap<>();
    private static final Map<UUID, BlockPos> pos2Map = new ConcurrentHashMap<>();

    public static void register() {
        CommandRegistrationCallback.EVENT.register(ZoneCommand::registerCommands);
    }

    public static void registerCommands(CommandDispatcher<ServerCommandSource> dispatcher,
                                         CommandRegistryAccess registryAccess,
                                         CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(literal("zone")
                .requires(source -> source.hasPermissionLevel(2))

                .then(literal("list")
                        .executes(ZoneCommand::executeList))

                .then(literal("reload")
                        .executes(ZoneCommand::executeReload))

                .then(literal("pos1")
                        .executes(ZoneCommand::executePos1))

                .then(literal("pos2")
                        .executes(ZoneCommand::executePos2))

                .then(literal("info")
                        .then(argument("id", StringArgumentType.word())
                                .suggests((ctx, builder) -> CommandSource.suggestMatching(
                                        ZoneManager.getInstance().getAllZones().stream().map(Zone::getId), builder))
                                .executes(ZoneCommand::executeInfo)))

                .then(literal("remove")
                        .then(argument("id", StringArgumentType.word())
                                .suggests((ctx, builder) -> CommandSource.suggestMatching(
                                        ZoneManager.getInstance().getAllZones().stream().map(Zone::getId), builder))
                                .executes(ZoneCommand::executeRemove)))

                .then(literal("flag")
                        .then(argument("id", StringArgumentType.word())
                                .suggests((ctx, builder) -> CommandSource.suggestMatching(
                                        ZoneManager.getInstance().getAllZones().stream().map(Zone::getId), builder))
                                .then(argument("flag", StringArgumentType.word())
                                        .suggests((ctx, builder) -> CommandSource.suggestMatching(ZoneFlags.ALL_FLAGS, builder))
                                        .then(argument("value", BoolArgumentType.bool())
                                                .executes(ZoneCommand::executeFlag)))))

                .then(literal("create")
                        .then(argument("id", StringArgumentType.word())
                                .then(literal("circle")
                                        .then(argument("radius", DoubleArgumentType.doubleArg(1.0))
                                                .executes(ZoneCommand::executeCreateCircle)))
                                .then(literal("rect")
                                        .executes(ZoneCommand::executeCreateRect))))
        );
    }

    private static int executeList(CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        Collection<Zone> zones = ZoneManager.getInstance().getAllZones();

        source.sendFeedback(() -> Text.literal("§6§l=== Registered Zones (" + zones.size() + ") ==="), false);
        if (zones.isEmpty()) {
            source.sendFeedback(() -> Text.literal("§7No zones configured."), false);
            return 1;
        }

        for (Zone z : zones) {
            String shapeType = z.getShape() != null ? z.getShape().getType() : "UNKNOWN";
            source.sendFeedback(() -> Text.literal(
                    String.format("§e- §f%s §7[%s] Dim: §b%s §7Prio: §a%d §7Status: %s",
                            z.getId(), shapeType, z.getDimension(), z.getPriority(),
                            z.isEnabled() ? "§aEnabled" : "§cDisabled")), false);
        }
        return 1;
    }

    private static int executeInfo(CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        String id = StringArgumentType.getString(ctx, "id");
        Zone z = ZoneManager.getInstance().getZoneById(id);

        if (z == null) {
            source.sendError(Text.literal("§c[CandyZones] Zone not found: " + id));
            return 0;
        }

        source.sendFeedback(() -> Text.literal("§6§l=== Zone Details: " + z.getId() + " ==="), false);
        source.sendFeedback(() -> Text.literal("§7Name: §f" + z.getName()), false);
        source.sendFeedback(() -> Text.literal("§7Dimension: §b" + z.getDimension() + " §7| Priority: §a" + z.getPriority() + " §7| Enabled: " + (z.isEnabled() ? "§aYes" : "§cNo")), false);

        if (z.getShape() != null) {
            source.sendFeedback(() -> Text.literal("§7Shape: §e" + z.getShape().getType() + " §7(" + z.getShape().toString() + ")"), false);
        }

        StringBuilder flagsSb = new StringBuilder("§7Flags: ");
        for (String flag : ZoneFlags.ALL_FLAGS) {
            boolean allowed = z.isFlagAllowed(flag);
            flagsSb.append("§f").append(flag).append(": ").append(allowed ? "§atrue " : "§cfalse ");
        }
        source.sendFeedback(() -> Text.literal(flagsSb.toString()), false);

        if (!z.getEnterActionBar().isEmpty() || !z.getEnterTitle().isEmpty()) {
            source.sendFeedback(() -> Text.literal("§7Enter Actionbar: §r" + z.getEnterActionBar()), false);
            source.sendFeedback(() -> Text.literal("§7Enter Title: §r" + z.getEnterTitle()), false);
        }
        if (!z.getExitActionBar().isEmpty() || !z.getExitTitle().isEmpty()) {
            source.sendFeedback(() -> Text.literal("§7Exit Actionbar: §r" + z.getExitActionBar()), false);
            source.sendFeedback(() -> Text.literal("§7Exit Title: §r" + z.getExitTitle()), false);
        }

        return 1;
    }

    private static int executeReload(CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        boolean success = ZoneManager.getInstance().reload();
        if (success) {
            int count = ZoneManager.getInstance().getAllZones().size();
            source.sendFeedback(() -> Text.literal("§a[CandyZones] Successfully reloaded config/candy_zones.json (" + count + " zones loaded)."), true);
            return 1;
        } else {
            source.sendError(Text.literal("§c[CandyZones] Failed to reload config/candy_zones.json. Check server logs."));
            return 0;
        }
    }

    private static int executePos1(CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("§c[CandyZones] This command must be executed by a player."));
            return 0;
        }

        BlockPos pos = player.getBlockPos();
        pos1Map.put(player.getUuid(), pos);
        source.sendFeedback(() -> Text.literal(String.format("§a[CandyZones] Pos1 set to (%d, %d, %d)", pos.getX(), pos.getY(), pos.getZ())), false);
        return 1;
    }

    private static int executePos2(CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("§c[CandyZones] This command must be executed by a player."));
            return 0;
        }

        BlockPos pos = player.getBlockPos();
        pos2Map.put(player.getUuid(), pos);
        source.sendFeedback(() -> Text.literal(String.format("§a[CandyZones] Pos2 set to (%d, %d, %d)", pos.getX(), pos.getY(), pos.getZ())), false);
        return 1;
    }

    private static int executeCreateCircle(CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("§c[CandyZones] This command must be executed by a player."));
            return 0;
        }

        String id = StringArgumentType.getString(ctx, "id");
        double radius = DoubleArgumentType.getDouble(ctx, "radius");

        if (ZoneManager.getInstance().getZoneById(id) != null) {
            source.sendError(Text.literal("§c[CandyZones] Zone with ID '" + id + "' already exists! Use /zone remove " + id + " first."));
            return 0;
        }

        Vec3d pos = player.getPos();
        String dimension = player.getWorld().getRegistryKey().getValue().toString();

        CircleZone circle = new CircleZone(pos.x, pos.z, radius);
        Zone zone = new Zone(id, id, circle);
        zone.setDimension(dimension);
        zone.setPriority(10);

        for (String flag : ZoneFlags.ALL_FLAGS) {
            zone.setFlag(flag, false);
        }

        zone.setEnterTitle("§a§l[ БЕЗОПАСНАЯ ЗОНА ]");
        zone.setEnterSubtitle("§fДобро пожаловать в " + id);
        zone.setEnterActionBar("§a[✔] Вы вошли в безопасную зону " + id);

        zone.setExitTitle("§c§l[ ОПАСНАЯ ЗОНА ]");
        zone.setExitSubtitle("§cВнимание! PvP и урон включены!");
        zone.setExitActionBar("§c[⚠] Вы покинули безопасную зону (PvP включен)");

        ZoneManager.getInstance().addZone(zone);
        source.sendFeedback(() -> Text.literal(String.format("§a[CandyZones] Successfully created circular zone '%s' at (%.1f, %.1f) with radius %.1f",
                id, pos.x, pos.z, radius)), true);
        return 1;
    }

    private static int executeCreateRect(CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("§c[CandyZones] This command must be executed by a player."));
            return 0;
        }

        String id = StringArgumentType.getString(ctx, "id");

        if (ZoneManager.getInstance().getZoneById(id) != null) {
            source.sendError(Text.literal("§c[CandyZones] Zone with ID '" + id + "' already exists! Use /zone remove " + id + " first."));
            return 0;
        }

        BlockPos p1 = pos1Map.get(player.getUuid());
        BlockPos p2 = pos2Map.get(player.getUuid());

        if (p1 == null || p2 == null) {
            source.sendError(Text.literal("§c[CandyZones] Please set both /zone pos1 and /zone pos2 before creating a rectangular zone!"));
            return 0;
        }

        String dimension = player.getWorld().getRegistryKey().getValue().toString();

        RectangleZone rect = new RectangleZone(
                (double) p1.getX(), (double) p2.getX(),
                (double) p1.getZ(), (double) p2.getZ(),
                (double) Math.min(p1.getY(), p2.getY()),
                (double) Math.max(p1.getY(), p2.getY())
        );

        Zone zone = new Zone(id, id, rect);
        zone.setDimension(dimension);
        zone.setPriority(10);

        for (String flag : ZoneFlags.ALL_FLAGS) {
            zone.setFlag(flag, false);
        }

        zone.setEnterTitle("§a§l[ БЕЗОПАСНАЯ ЗОНА ]");
        zone.setEnterSubtitle("§fДобро пожаловать в " + id);
        zone.setEnterActionBar("§a[✔] Вы вошли в зону " + id);

        zone.setExitTitle("§c§l[ ОПАСНАЯ ЗОНА ]");
        zone.setExitSubtitle("§cВнимание! PvP и урон включены!");
        zone.setExitActionBar("§c[⚠] Вы покинули зону " + id);

        ZoneManager.getInstance().addZone(zone);
        source.sendFeedback(() -> Text.literal(String.format("§a[CandyZones] Successfully created rectangular zone '%s' between (%d, %d) and (%d, %d)",
                id, p1.getX(), p1.getZ(), p2.getX(), p2.getZ())), true);
        return 1;
    }

    private static int executeFlag(CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        String id = StringArgumentType.getString(ctx, "id");
        String flag = StringArgumentType.getString(ctx, "flag").toLowerCase();
        boolean value = BoolArgumentType.getBool(ctx, "value");

        if (!ZoneFlags.isValid(flag)) {
            source.sendError(Text.literal("§c[CandyZones] Invalid flag '" + flag + "'. Valid flags: " + String.join(", ", ZoneFlags.ALL_FLAGS)));
            return 0;
        }

        boolean updated = ZoneManager.getInstance().setFlag(id, flag, value);
        if (updated) {
            source.sendFeedback(() -> Text.literal("§a[CandyZones] Zone '" + id + "' flag '" + flag + "' set to " + value), true);
            return 1;
        } else {
            source.sendError(Text.literal("§c[CandyZones] Zone not found: " + id));
            return 0;
        }
    }

    private static int executeRemove(CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        String id = StringArgumentType.getString(ctx, "id");

        boolean removed = ZoneManager.getInstance().removeZone(id);
        if (removed) {
            source.sendFeedback(() -> Text.literal("§a[CandyZones] Successfully removed zone: " + id), true);
            return 1;
        } else {
            source.sendError(Text.literal("§c[CandyZones] Zone not found: " + id));
            return 0;
        }
    }

    public static BlockPos getPos1(UUID uuid) {
        return pos1Map.get(uuid);
    }

    public static BlockPos getPos2(UUID uuid) {
        return pos2Map.get(uuid);
    }

    public static void clearPositions() {
        pos1Map.clear();
        pos2Map.clear();
    }
}

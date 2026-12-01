package com.servercandy.coins.trade;

import com.servercandy.coins.trade.net.TradeActionPayload;
import com.servercandy.coins.trade.net.TradePromptPayload;
import com.servercandy.coins.trade.net.TradeScreenPayload;
import com.servercandy.coins.trade.net.TradeSyncPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class TradeManager {
    private static final TradeManager INSTANCE = new TradeManager();

    public static class QuickOffer {
        private final UUID senderUuid;
        private final String senderName;
        private final long expireTime;

        public QuickOffer(UUID senderUuid, String senderName, long expireTime) {
            this.senderUuid = senderUuid;
            this.senderName = senderName;
            this.expireTime = expireTime;
        }

        public UUID getSenderUuid() { return senderUuid; }
        public String getSenderName() { return senderName; }
        public boolean isExpired() {
            return System.currentTimeMillis() > expireTime;
        }
    }

    private final Map<UUID, List<TradeRequest>> pendingRequests = new ConcurrentHashMap<>();
    private final Map<UUID, Map<UUID, QuickOffer>> quickOffersByTarget = new ConcurrentHashMap<>();
    private final Map<UUID, TradeSession> activeSessions = new ConcurrentHashMap<>();

    public static TradeManager getInstance() {
        return INSTANCE;
    }

    private TradeManager() {}

    public void init() {
        CandyTradeScreenHandler.TYPE = Registry.register(
                Registries.SCREEN_HANDLER,
                Identifier.of("candy_coins", "candy_trade"),
                new ExtendedScreenHandlerType<>(CandyTradeScreenHandler::new, TradeScreenPayload.CODEC)
        );

        PayloadTypeRegistry.playS2C().register(TradeScreenPayload.ID, TradeScreenPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(TradeActionPayload.ID, TradeActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(TradeSyncPayload.ID, TradeSyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(TradePromptPayload.ID, TradePromptPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(com.servercandy.coins.trade.net.TradeInteractPayload.ID, com.servercandy.coins.trade.net.TradeInteractPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(TradeActionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> handleClientAction(player, payload));
        });

        ServerPlayNetworking.registerGlobalReceiver(com.servercandy.coins.trade.net.TradeInteractPayload.ID, (payload, context) -> {
            ServerPlayerEntity sender = context.player();
            context.server().execute(() -> {
                net.minecraft.entity.Entity targetEntity = sender.getServerWorld().getEntityById(payload.targetEntityId());
                if (targetEntity instanceof ServerPlayerEntity targetPlayer) {
                    handlePlayerInteract(sender, targetPlayer);
                } else {
                    for (ServerPlayerEntity p : sender.server.getPlayerManager().getPlayerList()) {
                        if (p.getId() == payload.targetEntityId()) {
                            handlePlayerInteract(sender, p);
                            break;
                        }
                    }
                }
            });
        });

        ServerTickEvents.END_SERVER_TICK.register(this::tick);

        net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClient() && hand == net.minecraft.util.Hand.MAIN_HAND && entity instanceof ServerPlayerEntity targetPlayer) {
                if (player instanceof ServerPlayerEntity serverSender) {
                    if (!com.servercandy.coins.trade.config.CandyTradeConfig.getInstance().isAllowRightClickTrade()) {
                        return net.minecraft.util.ActionResult.PASS;
                    }

                    // Do not intercept if holding a gun without sneaking (to allow scoping/aiming)
                    ItemStack mainStack = serverSender.getMainHandStack();
                    if (com.servercandy.coins.util.PointBlankGunHelper.isPointBlankGun(mainStack) && !player.isSneaking()) {
                        return net.minecraft.util.ActionResult.PASS;
                    }

                    handlePlayerInteract(serverSender, targetPlayer);
                    return net.minecraft.util.ActionResult.SUCCESS;
                }
            }
            return net.minecraft.util.ActionResult.PASS;
        });
    }

    public void handlePlayerInteract(ServerPlayerEntity sender, ServerPlayerEntity target) {
        if (sender == target) return;

        if (sender.hasVehicle() || target.hasVehicle()) {
            return;
        }

        if (activeSessions.containsKey(sender.getUuid())) {
            sender.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Вы уже находитесь в процессе обмена."), true);
            return;
        }

        if (activeSessions.containsKey(target.getUuid())) {
            sender.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Выживший " + target.getName().getString() + " уже совершает обмен."), true);
            return;
        }

        if (sender.squaredDistanceTo(target) > TradeSession.MAX_DISTANCE_SQ) {
            sender.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Выживший находится слишком далеко (макс. 8м)."), true);
            return;
        }

        cleanExpiredRequests();

        long now = System.currentTimeMillis();

        Map<UUID, QuickOffer> offersForSender = quickOffersByTarget.get(sender.getUuid());
        QuickOffer pendingForSender = (offersForSender != null) ? offersForSender.get(target.getUuid()) : null;

        if (pendingForSender != null && !pendingForSender.isExpired()) {
            // Mutual interaction confirmed within 1 second!
            offersForSender.remove(target.getUuid());
            if (offersForSender.isEmpty()) {
                quickOffersByTarget.remove(sender.getUuid());
            }

            Map<UUID, QuickOffer> offersForTarget = quickOffersByTarget.get(target.getUuid());
            if (offersForTarget != null) {
                offersForTarget.remove(sender.getUuid());
                if (offersForTarget.isEmpty()) {
                    quickOffersByTarget.remove(target.getUuid());
                }
            }

            ServerPlayNetworking.send(sender, new TradePromptPayload(target.getName().getString(), 0));
            ServerPlayNetworking.send(target, new TradePromptPayload(sender.getName().getString(), 0));

            startTradeSession(target, sender);
            return;
        }

        // Otherwise: SENDER offers trade to TARGET with a 1-second window to respond
        quickOffersByTarget.computeIfAbsent(target.getUuid(), k -> new ConcurrentHashMap<>())
                .put(sender.getUuid(), new QuickOffer(sender.getUuid(), sender.getName().getString(), now + 1300L));

        ServerPlayNetworking.send(target, new TradePromptPayload(sender.getName().getString(), 1200));

        sender.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8f, 1.4f);
        sender.sendMessage(Text.literal("§8[§2СВЯЗЬ§8] §7Запрос отправлен выжившему §f" + target.getName().getString() + "§7..."), true);

        target.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.PLAYERS, 1.0f, 1.3f);
        target.sendMessage(Text.literal("§8[§2СВЯЗЬ§8] §f" + sender.getName().getString() + " §7предлагает обмен. §8[§2F§8] §7- подтвердить"), true);
    }

    public void handleClientAction(ServerPlayerEntity player, TradeActionPayload payload) {
        TradeSession session = activeSessions.get(player.getUuid());
        if (session == null || !session.isActive()) return;

        switch (payload.action()) {
            case TradeActionPayload.ACTION_SET_COINS -> session.setCoins(player, payload.coins());
            case TradeActionPayload.ACTION_SET_READY -> session.setReady(player, payload.ready());
            case TradeActionPayload.ACTION_CANCEL -> session.cancel("Игрок " + player.getName().getString() + " отменил сделку.");
        }
    }

    public void sendRequest(ServerPlayerEntity sender, ServerPlayerEntity target) {
        if (sender == target) {
            sender.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Нельзя отправлять запрос самому себе."), false);
            return;
        }

        if (activeSessions.containsKey(sender.getUuid())) {
            sender.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Вы уже находитесь в процессе обмена."), false);
            return;
        }

        if (activeSessions.containsKey(target.getUuid())) {
            sender.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Выживший " + target.getName().getString() + " уже совершает обмен."), false);
            return;
        }

        if (sender.squaredDistanceTo(target) > TradeSession.MAX_DISTANCE_SQ) {
            sender.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Выживший находится слишком далеко (макс. 8м)."), false);
            return;
        }

        cleanExpiredRequests();

        List<TradeRequest> requests = pendingRequests.computeIfAbsent(target.getUuid(), k -> new ArrayList<>());
        for (TradeRequest req : requests) {
            if (req.getSenderUuid().equals(sender.getUuid()) && !req.isExpired()) {
                sender.sendMessage(Text.literal("§8[§6ОБМЕН§8] §7Запрос уже отправлен. Ожидайте ответа (60 сек)."), false);
                return;
            }
        }

        requests.add(new TradeRequest(sender.getUuid(), sender.getName().getString(), target.getUuid(), target.getName().getString()));

        sender.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8f, 1.2f);
        sender.sendMessage(Text.literal("§8[§2ОБМЕН§8] §7Запрос отправлен выжившему §f" + target.getName().getString() + "§7 (действует 60 сек)."), false);

        target.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.PLAYERS, 1.0f, 1.0f);
        target.sendMessage(Text.literal("§8----------------------------------------"), false);
        target.sendMessage(Text.literal("§8[§2ОБМЕН§8] §7Выживший §f" + sender.getName().getString() + " §7предлагает защищённый обмен."), false);

        MutableText acceptButton = Text.literal("§2[✔ ПРИНЯТЬ]")
                .styled(style -> style
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/trade accept " + sender.getName().getString()))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal("§7Нажмите, чтобы начать обмен")))
                );

        MutableText denyButton = Text.literal("§4[✖ ОТКЛОНИТЬ]")
                .styled(style -> style
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/trade deny " + sender.getName().getString()))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal("§7Нажмите, чтобы отклонить запрос")))
                );

        target.sendMessage(Text.literal("  ").append(acceptButton).append("     ").append(denyButton), false);
        target.sendMessage(Text.literal("§8(Запрос действует в течение 60 секунд)"), false);
        target.sendMessage(Text.literal("§8----------------------------------------"), false);
    }

    public void acceptRequest(ServerPlayerEntity target, String specificSender) {
        cleanExpiredRequests();

        List<TradeRequest> list = pendingRequests.get(target.getUuid());
        if (list == null || list.isEmpty()) {
            target.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7У вас нет активных предложений обмена."), false);
            return;
        }

        TradeRequest found = null;
        if (specificSender != null && !specificSender.isBlank()) {
            for (TradeRequest req : list) {
                if (req.getSenderName().equalsIgnoreCase(specificSender) && !req.isExpired()) {
                    found = req;
                    break;
                }
            }
        } else {
            for (int i = list.size() - 1; i >= 0; i--) {
                if (!list.get(i).isExpired()) {
                    found = list.get(i);
                    break;
                }
            }
        }

        if (found == null) {
            target.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Предложение обмена не найдено или истекло."), false);
            return;
        }

        list.remove(found);

        ServerPlayerEntity sender = target.getServer().getPlayerManager().getPlayer(found.getSenderUuid());
        if (sender == null || sender.isDisconnected()) {
            target.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Выживший " + found.getSenderName() + " покинул сервер."), false);
            return;
        }

        if (activeSessions.containsKey(sender.getUuid()) || activeSessions.containsKey(target.getUuid())) {
            target.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Один из участников уже находится в процессе обмена."), false);
            return;
        }

        if (target.squaredDistanceTo(sender) > TradeSession.MAX_DISTANCE_SQ) {
            target.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Выжившие находятся слишком далеко друг от друга."), false);
            return;
        }

        startTradeSession(sender, target);
    }

    public void startTradeSession(ServerPlayerEntity p1, ServerPlayerEntity p2) {
        if (activeSessions.containsKey(p1.getUuid()) || activeSessions.containsKey(p2.getUuid())) {
            p1.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Один из участников уже находится в процессе обмена."), false);
            p2.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Один из участников уже находится в процессе обмена."), false);
            return;
        }

        if (p1.squaredDistanceTo(p2) > TradeSession.MAX_DISTANCE_SQ) {
            p1.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Выжившие находятся слишком далеко друг от друга."), false);
            p2.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Выжившие находятся слишком далеко друг от друга."), false);
            return;
        }

        TradeSession session = new TradeSession(p1, p2);
        activeSessions.put(p1.getUuid(), session);
        activeSessions.put(p2.getUuid(), session);

        openTradeScreen(p1, session, true);
        openTradeScreen(p2, session, false);
    }

    public void denyRequest(ServerPlayerEntity target, String specificSender) {
        cleanExpiredRequests();
        List<TradeRequest> list = pendingRequests.get(target.getUuid());
        if (list == null || list.isEmpty()) {
            target.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7У вас нет активных предложений обмена."), false);
            return;
        }

        TradeRequest found = null;
        for (TradeRequest req : list) {
            if (specificSender == null || req.getSenderName().equalsIgnoreCase(specificSender)) {
                found = req;
                break;
            }
        }

        if (found != null) {
            list.remove(found);
            target.sendMessage(Text.literal("§8[§6ОБМЕН§8] §7Вы отклонили предложение обмена от §f" + found.getSenderName() + "§7."), false);
            ServerPlayerEntity sender = target.getServer().getPlayerManager().getPlayer(found.getSenderUuid());
            if (sender != null && !sender.isDisconnected()) {
                sender.sendMessage(Text.literal("§8[§6ОБМЕН§8] §7Выживший " + target.getName().getString() + " отклонил предложение обмена."), false);
            }
        }
    }

    public void cancelSession(ServerPlayerEntity player, String reason) {
        TradeSession session = activeSessions.get(player.getUuid());
        if (session != null) {
            session.cancel(reason);
        }
    }

    public void removeSession(TradeSession session) {
        activeSessions.remove(session.getPlayer1().getUuid());
        activeSessions.remove(session.getPlayer2().getUuid());
    }

    private void openTradeScreen(ServerPlayerEntity player, TradeSession session, boolean isPlayer1) {
        String partnerName = isPlayer1 ? session.getPlayer2Name() : session.getPlayer1Name();

        player.openHandledScreen(new ExtendedScreenHandlerFactory<TradeScreenPayload>() {
            @Override
            public TradeScreenPayload getScreenOpeningData(ServerPlayerEntity p) {
                return new TradeScreenPayload(
                        session.getSessionId().toString(),
                        partnerName,
                        0,
                        0
                );
            }

            @Override
            public Text getDisplayName() {
                return Text.literal("§6§lОбмен §8| §f" + partnerName);
            }

            @Override
            public ScreenHandler createMenu(int syncId, PlayerInventory inv, PlayerEntity p) {
                return new CandyTradeScreenHandler(syncId, inv, session, isPlayer1);
            }
        });

        player.playSoundToPlayer(SoundEvents.BLOCK_CHEST_OPEN, SoundCategory.PLAYERS, 0.8f, 1.2f);
    }

    public void tick(MinecraftServer server) {
        Set<TradeSession> uniqueSessions = new HashSet<>(activeSessions.values());
        for (TradeSession s : uniqueSessions) {
            s.tick();
        }
    }

    private void cleanExpiredRequests() {
        for (List<TradeRequest> list : pendingRequests.values()) {
            list.removeIf(TradeRequest::isExpired);
        }
        for (Map<UUID, QuickOffer> map : quickOffersByTarget.values()) {
            map.values().removeIf(QuickOffer::isExpired);
        }
        quickOffersByTarget.entrySet().removeIf(entry -> entry.getValue().isEmpty());
    }
}

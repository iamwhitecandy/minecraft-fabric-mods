package com.servercandy.coins.trade;

import java.util.UUID;

public class TradeRequest {
    public static final long TIMEOUT_MS = 60_000L;

    private final UUID senderUuid;
    private final String senderName;
    private final UUID targetUuid;
    private final String targetName;
    private final long createdAt;

    public TradeRequest(UUID senderUuid, String senderName, UUID targetUuid, String targetName) {
        this.senderUuid = senderUuid;
        this.senderName = senderName;
        this.targetUuid = targetUuid;
        this.targetName = targetName;
        this.createdAt = System.currentTimeMillis();
    }

    public UUID getSenderUuid() { return senderUuid; }
    public String getSenderName() { return senderName; }
    public UUID getTargetUuid() { return targetUuid; }
    public String getTargetName() { return targetName; }
    public long getCreatedAt() { return createdAt; }

    public boolean isExpired() {
        return (System.currentTimeMillis() - createdAt) > TIMEOUT_MS;
    }
}

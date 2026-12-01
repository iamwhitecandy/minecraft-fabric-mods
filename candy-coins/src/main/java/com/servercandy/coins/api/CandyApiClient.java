package com.servercandy.coins.api;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/**
 * CandyApiClient connects directly to the ServerCandy Web Portal API (MySQL/MariaDB database).
 * The database on the site is the SINGLE SOURCE OF TRUTH for all donate balances and transactions.
 * No local virtual balances or offline mock data are stored or accepted.
 */
public class CandyApiClient {
    private static final Logger LOGGER = LoggerFactory.getLogger("CandyApiClient");
    private static final CandyApiClient INSTANCE = new CandyApiClient();
    private static final Gson GSON = new Gson();

    private final HttpClient httpClient;

    public static CandyApiClient getInstance() {
        return INSTANCE;
    }

    private CandyApiClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public static class BalanceResult {
        public final boolean success;
        public final int balance;
        public final String error;

        public BalanceResult(boolean success, int balance, String error) {
            this.success = success;
            this.balance = balance;
            this.error = error;
        }
    }

    public static class PurchaseResult {
        public final boolean success;
        public final int newBalance;
        public final String error;

        public PurchaseResult(boolean success, int newBalance, String error) {
            this.success = success;
            this.newBalance = newBalance;
            this.error = error;
        }
    }

    public static class TransferResult {
        public final boolean success;
        public final int senderNewBalance;
        public final String error;

        public TransferResult(boolean success, int senderNewBalance, String error) {
            this.success = success;
            this.senderNewBalance = senderNewBalance;
            this.error = error;
        }
    }

    public CompletableFuture<BalanceResult> getBalanceAsync(String username) {
        CandyApiConfig config = CandyApiConfigLoader.get();
        if (!config.enabled) {
            return CompletableFuture.completedFuture(new BalanceResult(false, 0, "API отключен в candy_api.json"));
        }

        try {
            String encodedName = URLEncoder.encode(username.trim(), StandardCharsets.UTF_8);
            String url = config.apiUrl.replaceAll("/+$", "") + "/api/server/balance?username=" + encodedName;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(config.timeoutSeconds))
                    .header("Authorization", "Bearer " + config.apiKey)
                    .GET()
                    .build();

            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    .thenApply(response -> {
                        int status = response.statusCode();
                        String body = response.body();

                        if (status == 200) {
                            try {
                                JsonObject json = JsonParser.parseString(body).getAsJsonObject();
                                if (json.has("ok") && json.get("ok").getAsBoolean()) {
                                    int remoteBal = json.has("balance") ? json.get("balance").getAsInt() : 0;
                                    return new BalanceResult(true, remoteBal, null);
                                }
                            } catch (Exception e) {
                                return new BalanceResult(false, 0, "Ошибка чтения ответа API: " + e.getMessage());
                            }
                        }

                        try {
                            JsonObject json = JsonParser.parseString(body).getAsJsonObject();
                            String msg = json.has("message") ? json.get("message").getAsString() :
                                    (json.has("error") ? json.get("error").getAsString() : ("HTTP " + status));
                            return new BalanceResult(false, 0, msg);
                        } catch (Exception ignored) {
                            return new BalanceResult(false, 0, "HTTP " + status + ": " + body);
                        }
                    })
                    .exceptionally(ex -> {
                        LOGGER.error("[CandyApiClient] Failed to fetch balance for {}: {}", username, ex.getMessage());
                        return new BalanceResult(false, 0, "Сайт недоступен: " + ex.getMessage());
                    });
        } catch (Exception e) {
            LOGGER.error("[CandyApiClient] Failed to build balance request: {}", e.getMessage());
            return CompletableFuture.completedFuture(new BalanceResult(false, 0, e.getMessage()));
        }
    }

    public CompletableFuture<BalanceResult> addBalanceAsync(String username, int amount) {
        CandyApiConfig config = CandyApiConfigLoader.get();
        if (!config.enabled) {
            return CompletableFuture.completedFuture(new BalanceResult(false, 0, "API отключен в candy_api.json"));
        }

        try {
            String url = config.apiUrl.replaceAll("/+$", "") + "/api/server/add-balance";
            JsonObject bodyJson = new JsonObject();
            bodyJson.addProperty("username", username.trim());
            bodyJson.addProperty("amount", amount);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(config.timeoutSeconds))
                    .header("Authorization", "Bearer " + config.apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(bodyJson.toString(), StandardCharsets.UTF_8))
                    .build();

            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    .thenApply(response -> {
                        int status = response.statusCode();
                        String body = response.body();

                        try {
                            JsonObject json = JsonParser.parseString(body).getAsJsonObject();
                            if (status == 200 && json.has("ok") && json.get("ok").getAsBoolean()) {
                                int newBalance = json.has("new_balance") ? json.get("new_balance").getAsInt() : 0;
                                return new BalanceResult(true, newBalance, null);
                            }

                            String msg = json.has("message") ? json.get("message").getAsString() :
                                    (json.has("error") ? json.get("error").getAsString() : ("HTTP " + status));
                            return new BalanceResult(false, 0, msg);
                        } catch (Exception e) {
                            return new BalanceResult(false, 0, "HTTP " + status + ": " + body);
                        }
                    })
                    .exceptionally(ex -> {
                        LOGGER.error("[CandyApiClient] Failed to add balance for {}: {}", username, ex.getMessage());
                        return new BalanceResult(false, 0, "Сайт недоступен: " + ex.getMessage());
                    });
        } catch (Exception e) {
            LOGGER.error("[CandyApiClient] Failed to build addBalance request: {}", e.getMessage());
            return CompletableFuture.completedFuture(new BalanceResult(false, 0, e.getMessage()));
        }
    }

    public CompletableFuture<BalanceResult> setBalanceAsync(String username, int balance) {
        CandyApiConfig config = CandyApiConfigLoader.get();
        if (!config.enabled) {
            return CompletableFuture.completedFuture(new BalanceResult(false, 0, "API отключен в candy_api.json"));
        }

        try {
            String url = config.apiUrl.replaceAll("/+$", "") + "/api/server/set-balance";
            JsonObject bodyJson = new JsonObject();
            bodyJson.addProperty("username", username.trim());
            bodyJson.addProperty("balance", Math.max(0, balance));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(config.timeoutSeconds))
                    .header("Authorization", "Bearer " + config.apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(bodyJson.toString(), StandardCharsets.UTF_8))
                    .build();

            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    .thenApply(response -> {
                        int status = response.statusCode();
                        String body = response.body();

                        try {
                            JsonObject json = JsonParser.parseString(body).getAsJsonObject();
                            if (status == 200 && json.has("ok") && json.get("ok").getAsBoolean()) {
                                int newBalance = json.has("new_balance") ? json.get("new_balance").getAsInt() : balance;
                                return new BalanceResult(true, newBalance, null);
                            }

                            String msg = json.has("message") ? json.get("message").getAsString() :
                                    (json.has("error") ? json.get("error").getAsString() : ("HTTP " + status));
                            return new BalanceResult(false, 0, msg);
                        } catch (Exception e) {
                            return new BalanceResult(false, 0, "HTTP " + status + ": " + body);
                        }
                    })
                    .exceptionally(ex -> {
                        LOGGER.error("[CandyApiClient] Failed to set balance for {}: {}", username, ex.getMessage());
                        return new BalanceResult(false, 0, "Сайт недоступен: " + ex.getMessage());
                    });
        } catch (Exception e) {
            LOGGER.error("[CandyApiClient] Failed to build setBalance request: {}", e.getMessage());
            return CompletableFuture.completedFuture(new BalanceResult(false, 0, e.getMessage()));
        }
    }

    public CompletableFuture<PurchaseResult> purchaseAsync(String username, String itemId, int cost, String txId) {
        CandyApiConfig config = CandyApiConfigLoader.get();
        if (!config.enabled) {
            return CompletableFuture.completedFuture(new PurchaseResult(false, 0, "API отключен в candy_api.json"));
        }

        try {
            String url = config.apiUrl.replaceAll("/+$", "") + "/api/server/purchase";

            JsonObject bodyJson = new JsonObject();
            bodyJson.addProperty("username", username.trim());
            bodyJson.addProperty("item_id", itemId);
            bodyJson.addProperty("cost", cost);
            bodyJson.addProperty("tx_id", txId);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(config.timeoutSeconds))
                    .header("Authorization", "Bearer " + config.apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(bodyJson.toString(), StandardCharsets.UTF_8))
                    .build();

            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    .thenApply(response -> {
                        int status = response.statusCode();
                        String body = response.body();

                        try {
                            JsonObject json = JsonParser.parseString(body).getAsJsonObject();
                            if (status == 200 && json.has("ok") && json.get("ok").getAsBoolean()) {
                                int newBalance = json.has("new_balance") ? json.get("new_balance").getAsInt() : 0;
                                return new PurchaseResult(true, newBalance, null);
                            }

                            if (json.has("error") && "insufficient_funds".equals(json.get("error").getAsString())) {
                                return new PurchaseResult(false, 0, "insufficient_funds");
                            }

                            String msg = json.has("message") ? json.get("message").getAsString() :
                                    (json.has("error") ? json.get("error").getAsString() : ("HTTP " + status));
                            return new PurchaseResult(false, 0, msg);
                        } catch (Exception e) {
                            return new PurchaseResult(false, 0, "HTTP " + status + ": " + body);
                        }
                    })
                    .exceptionally(ex -> {
                        LOGGER.error("[CandyApiClient] Purchase error for {}: {}", username, ex.getMessage());
                        return new PurchaseResult(false, 0, "Ошибка соединения с сайтом: " + ex.getMessage());
                    });
        } catch (Exception e) {
            LOGGER.error("[CandyApiClient] Failed to build purchase request: {}", e.getMessage());
            return CompletableFuture.completedFuture(new PurchaseResult(false, 0, e.getMessage()));
        }
    }

    public CompletableFuture<TransferResult> transferAsync(String fromUser, String toUser, int amount, String txId) {
        CandyApiConfig config = CandyApiConfigLoader.get();
        if (!config.enabled) {
            return CompletableFuture.completedFuture(new TransferResult(false, 0, "API отключен в candy_api.json"));
        }

        try {
            String url = config.apiUrl.replaceAll("/+$", "") + "/api/server/transfer";

            JsonObject bodyJson = new JsonObject();
            bodyJson.addProperty("from_username", fromUser.trim());
            bodyJson.addProperty("to_username", toUser.trim());
            bodyJson.addProperty("amount", amount);
            bodyJson.addProperty("tx_id", txId);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(config.timeoutSeconds))
                    .header("Authorization", "Bearer " + config.apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(bodyJson.toString(), StandardCharsets.UTF_8))
                    .build();

            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    .thenApply(response -> {
                        int status = response.statusCode();
                        String body = response.body();

                        try {
                            JsonObject json = JsonParser.parseString(body).getAsJsonObject();
                            if (status == 200 && json.has("ok") && json.get("ok").getAsBoolean()) {
                                int newBal = json.has("sender_new_balance") ? json.get("sender_new_balance").getAsInt() : 0;
                                return new TransferResult(true, newBal, null);
                            }

                            String msg = json.has("message") ? json.get("message").getAsString() :
                                    (json.has("error") ? json.get("error").getAsString() : ("HTTP " + status));
                            return new TransferResult(false, 0, msg);
                        } catch (Exception e) {
                            return new TransferResult(false, 0, "HTTP " + status + ": " + body);
                        }
                    })
                    .exceptionally(ex -> {
                        LOGGER.error("[CandyApiClient] Transfer error: {}", ex.getMessage());
                        return new TransferResult(false, 0, "Ошибка соединения с сайтом: " + ex.getMessage());
                    });
        } catch (Exception e) {
            LOGGER.error("[CandyApiClient] Failed to build transfer request: {}", e.getMessage());
            return CompletableFuture.completedFuture(new TransferResult(false, 0, e.getMessage()));
        }
    }
}

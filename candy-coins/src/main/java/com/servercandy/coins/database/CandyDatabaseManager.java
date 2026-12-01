package com.servercandy.coins.database;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class CandyDatabaseManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("CandyDatabase");
    private static final CandyDatabaseManager INSTANCE = new CandyDatabaseManager();
    private volatile String lastErrorMessage = "Нет ошибок";

    private final ExecutorService executor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "CandyDatabase-Worker");
        t.setDaemon(true);
        return t;
    });

    public static CandyDatabaseManager getInstance() {
        return INSTANCE;
    }

    public String getLastErrorMessage() {
        return lastErrorMessage;
    }

    private CandyDatabaseManager() {
        try {
            Class.forName("org.mariadb.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            lastErrorMessage = "Драйвер MariaDB JDBC не найден: " + e.getMessage();
            LOGGER.error("[CandyDatabase] MariaDB JDBC Driver not found: {}", e.getMessage());
        }
    }

    private Connection createConnection() throws SQLException {
        CandyDatabaseConfig config = CandyDatabaseConfigLoader.get();
        String url = String.format(
                "jdbc:mariadb://%s:%d/%s?connectTimeout=%d&socketTimeout=5000&autoReconnect=true&characterEncoding=UTF-8&sslMode=disable&allowPublicKeyRetrieval=true&permitMysqlScheme=true",
                config.host,
                config.port,
                config.database,
                config.connectionTimeoutSeconds * 1000
        );
        return DriverManager.getConnection(url, config.user, config.password);
    }

    public void initOnServer() {
        CandyDatabaseConfig config = CandyDatabaseConfigLoader.get();
        if (!config.enabled) return;

        executor.submit(() -> {
            LOGGER.info("[CandyDatabase] Connecting to MariaDB at {}:{} (database: {})...", config.host, config.port, config.database);
            try (Connection conn = createConnection();
                 java.sql.Statement stmt = conn.createStatement()) {

                stmt.execute("ALTER TABLE " + config.tableName + " ADD COLUMN IF NOT EXISTS " + config.balanceColumn + " INT NOT NULL DEFAULT 0;");

                stmt.execute("ALTER TABLE " + config.tableName + " ADD COLUMN IF NOT EXISTS telegram_id BIGINT DEFAULT NULL UNIQUE;");

                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS donate_transactions (
                        id INT AUTO_INCREMENT PRIMARY KEY,
                        username VARCHAR(64) NOT NULL,
                        amount INT NOT NULL,
                        stars_amount INT NOT NULL DEFAULT 0,
                        telegram_payment_id VARCHAR(255) NOT NULL UNIQUE,
                        telegram_id BIGINT DEFAULT NULL,
                        status VARCHAR(32) NOT NULL DEFAULT 'COMPLETED',
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        INDEX idx_username (username),
                        INDEX idx_telegram_id (telegram_id)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
                """);

                lastErrorMessage = "Нет ошибок";
                LOGGER.info("[CandyDatabase] Successfully connected to MariaDB and verified schema! /balance is ready.");
            } catch (Exception e) {
                lastErrorMessage = e.getClass().getSimpleName() + ": " + e.getMessage();
                LOGGER.error("[CandyDatabase] Failed to connect/initialize database: {}", lastErrorMessage);
            }
        });
    }

    /**
     * Asynchronously queries the user's donate balance.
     * Returns:
     *   balance (>= 0) on success
     *   -1 on database error or connection failure
     */
    public CompletableFuture<Integer> getBalanceAsync(String username) {
        CandyDatabaseConfig config = CandyDatabaseConfigLoader.get();
        if (!config.enabled) {
            lastErrorMessage = "База данных отключена в config/candy_database.json (enabled: false)";
            return CompletableFuture.completedFuture(-1);
        }

        return CompletableFuture.supplyAsync(() -> {
            String query = String.format(
                    "SELECT %s FROM %s WHERE LOWER(%s) = LOWER(?) LIMIT 1;",
                    config.balanceColumn,
                    config.tableName,
                    config.usernameColumn
            );

            try (Connection conn = createConnection();
                 PreparedStatement stmt = conn.prepareStatement(query)) {

                stmt.setString(1, username.trim());
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(config.balanceColumn);
                    } else {
                        return 0;
                    }
                }
            } catch (Exception e) {
                lastErrorMessage = e.getClass().getSimpleName() + ": " + e.getMessage();
                LOGGER.error("[CandyDatabase] Error fetching balance for {}: {}", username, lastErrorMessage);
                return -1;
            }
        }, executor);
    }

    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(2, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}

package com.servercandy.coins.database;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

public class CandyDatabaseConfigTest {

    @Test
    public void testDatabaseConfigDefaults() {
        CandyDatabaseConfig config = new CandyDatabaseConfig();
        assertTrue(config.enabled);
        assertEquals("127.0.0.1", config.host);
        assertEquals(3306, config.port);
        assertEquals("candy_coins", config.database);
        assertEquals("your_db_user", config.user);
        assertEquals("YOUR_DB_PASSWORD", config.password);
        assertEquals("users", config.tableName);
        assertEquals("username", config.usernameColumn);
        assertEquals("balance", config.balanceColumn);
        assertEquals("YOUR_TELEGRAM_BOT", config.telegramBotUsername);
        assertEquals(5, config.connectionTimeoutSeconds);
    }

    @Test
    public void testDatabaseConfigLoaderWithTempDir(@TempDir Path tempDir) {
        CandyDatabaseConfigLoader.setConfigDir(tempDir);
        assertFalse(CandyDatabaseConfigLoader.loadFromConfig());

        CandyDatabaseConfig config = CandyDatabaseConfigLoader.get();
        assertNotNull(config);
        assertEquals("127.0.0.1", config.host);

        config.host = "db.example.com";
        config.port = 3307;
        config.telegramBotUsername = "CustomBot";
        CandyDatabaseConfigLoader.saveConfig(tempDir.resolve("candy_database.json"), config);

        assertTrue(CandyDatabaseConfigLoader.loadFromConfig());
        CandyDatabaseConfig reloaded = CandyDatabaseConfigLoader.get();
        assertEquals("db.example.com", reloaded.host);
        assertEquals(3307, reloaded.port);
        assertEquals("CustomBot", reloaded.telegramBotUsername);
    }
}

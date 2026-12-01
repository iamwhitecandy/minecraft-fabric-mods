package com.servercandy.coins.database;

public class CandyDatabaseConfig {
    public boolean enabled = true;
    public String host = "127.0.0.1";
    public int port = 3306;
    public String database = "candy_coins";
    public String user = "your_db_user";
    public String password = "YOUR_DB_PASSWORD";
    public String tableName = "users";
    public String usernameColumn = "username";
    public String balanceColumn = "balance";
    public String telegramBotUsername = "YOUR_TELEGRAM_BOT";
    public int connectionTimeoutSeconds = 5;
}

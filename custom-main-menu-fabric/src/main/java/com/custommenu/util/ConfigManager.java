package com.custommenu.util;

import com.custommenu.CustomMenuMod;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

@Environment(EnvType.CLIENT)
public class ConfigManager {
    private static String windowTitle = "Minecraft 1.21.1";
    private static String serverAddress = "play.example.com";
    private static String connectButtonText = "Подключиться к серверу";
    private static String quitButtonText = "Выйти из игры";
    private static boolean loaded = false;

    public static void ensureLoaded() {
        if (loaded) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.runDirectory != null) {
            load(client.runDirectory);
        }
    }

    public static void load(File runDirectory) {
        File configDir = new File(runDirectory, "config/custommenu");
        if (!configDir.exists()) {
            configDir.mkdirs();
        }

        File configFile = new File(configDir, "config.properties");
        Properties props = new Properties();

        if (configFile.exists()) {
            try (InputStreamReader reader = new InputStreamReader(new FileInputStream(configFile), StandardCharsets.UTF_8)) {
                props.load(reader);
                windowTitle = props.getProperty("window_title", windowTitle);
                serverAddress = props.getProperty("server_address", serverAddress);
                connectButtonText = props.getProperty("connect_button_text", connectButtonText);
                quitButtonText = props.getProperty("quit_button_text", quitButtonText);
                loaded = true;
                CustomMenuMod.LOGGER.info("Config loaded: window_title = " + windowTitle);
            } catch (Exception e) {
                CustomMenuMod.LOGGER.error("Failed to load config.properties", e);
            }
        } else {
            props.setProperty("window_title", windowTitle);
            props.setProperty("server_address", serverAddress);
            props.setProperty("connect_button_text", connectButtonText);
            props.setProperty("quit_button_text", quitButtonText);

            try (OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(configFile), StandardCharsets.UTF_8)) {
                props.store(writer, "Custom Main Menu Configuration");
                loaded = true;
            } catch (Exception e) {
                CustomMenuMod.LOGGER.error("Failed to save default config.properties", e);
            }
        }

        File titleTxt = new File(configDir, "title.txt");
        if (titleTxt.exists()) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(titleTxt), StandardCharsets.UTF_8))) {
                String line = reader.readLine();
                if (line != null && !line.trim().isEmpty()) {
                    windowTitle = line.trim();
                }
            } catch (Exception e) {
                CustomMenuMod.LOGGER.error("Failed to load title.txt", e);
            }
        }
    }

    public static String getWindowTitle() {
        ensureLoaded();
        return windowTitle;
    }

    public static String getServerAddress() {
        ensureLoaded();
        return serverAddress;
    }

    public static String getConnectButtonText() {
        ensureLoaded();
        return connectButtonText;
    }

    public static String getQuitButtonText() {
        ensureLoaded();
        return quitButtonText;
    }
}

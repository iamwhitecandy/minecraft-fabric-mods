package com.custommenu.util;

import com.custommenu.CustomMenuMod;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Stream;

@Environment(EnvType.CLIENT)
public class BackgroundManager {
    private static final Identifier MENU_BG_ID = Identifier.of("custommenu", "menu_background");
    private static final Identifier LOADING_BG_ID = Identifier.of("custommenu", "loading_background");
    private static final Random RANDOM = new Random();

    private static NativeImageBackedTexture menuTexture = null;
    private static boolean hasMenuImage = false;

    private static NativeImageBackedTexture loadingTexture = null;
    private static boolean hasLoadingImage = false;

    public static void loadMenuBackground(MinecraftClient client) {
        if (client == null) return;
        List<ImageSource> sources = getMenuImageSources(client);
        if (!sources.isEmpty()) {
            ImageSource chosen = sources.get(RANDOM.nextInt(sources.size()));
            NativeImageBackedTexture texture = loadTexture(chosen);
            if (texture != null) {
                if (menuTexture != null) {
                    menuTexture.close();
                }
                menuTexture = texture;
                client.getTextureManager().registerTexture(MENU_BG_ID, menuTexture);
                hasMenuImage = true;
                CustomMenuMod.LOGGER.info("Loaded menu background: " + chosen.getName());
                return;
            }
        }
        hasMenuImage = false;
    }

    public static void loadLoadingBackground(MinecraftClient client) {
        if (client == null) return;
        List<ImageSource> sources = getLoadingImageSources(client);
        if (sources.isEmpty()) {
            sources = getMenuImageSources(client);
        }

        if (!sources.isEmpty()) {
            ImageSource chosen = sources.get(RANDOM.nextInt(sources.size()));
            NativeImageBackedTexture texture = loadTexture(chosen);
            if (texture != null) {
                if (loadingTexture != null) {
                    loadingTexture.close();
                }
                loadingTexture = texture;
                client.getTextureManager().registerTexture(LOADING_BG_ID, loadingTexture);
                hasLoadingImage = true;
                CustomMenuMod.LOGGER.info("Loaded loading background: " + chosen.getName());
                return;
            }
        }
        hasLoadingImage = false;
    }

    public static void renderMenuBackground(DrawContext context, int width, int height) {
        if (hasMenuImage) {
            context.drawTexture(MENU_BG_ID, 0, 0, 0.0F, 0.0F, width, height, width, height);
        } else {
            context.fill(0, 0, width, height, 0xFF000000);
        }
    }

    public static void renderLoadingBackground(DrawContext context, int width, int height) {
        if (hasLoadingImage) {
            context.drawTexture(LOADING_BG_ID, 0, 0, 0.0F, 0.0F, width, height, width, height);
        } else if (hasMenuImage) {
            context.drawTexture(MENU_BG_ID, 0, 0, 0.0F, 0.0F, width, height, width, height);
        } else {
            context.fill(0, 0, width, height, 0xFF000000);
        }
    }

    private static List<ImageSource> getMenuImageSources(MinecraftClient client) {
        List<ImageSource> result = new ArrayList<>();

        File menuDir = new File(client.runDirectory, "config/custommenu/images");
        if (!menuDir.exists()) {
            menuDir.mkdirs();
        }

        if (menuDir.exists() && menuDir.isDirectory()) {
            File[] files = menuDir.listFiles((d, name) -> isImageFile(name));
            if (files != null) {
                for (File f : files) {
                    if (f.isFile() && f.length() > 0) {
                        result.add(new FileImageSource(f));
                    }
                }
            }
        }

        List<ImageSource> jarSources = getJarImageSources("assets/custommenu/images");
        if (result.isEmpty()) {
            result.addAll(jarSources);
            for (ImageSource js : jarSources) {
                try {
                    File targetFile = new File(menuDir, js.getName());
                    if (!targetFile.exists()) {
                        try (InputStream is = js.openStream()) {
                            Files.copy(is, targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                        }
                    }
                } catch (Exception ignored) {}
            }
        }

        return result;
    }

    private static List<ImageSource> getLoadingImageSources(MinecraftClient client) {
        List<ImageSource> result = new ArrayList<>();

        File loadingDir = new File(client.runDirectory, "config/custommenu/loading_images");
        if (!loadingDir.exists()) {
            loadingDir.mkdirs();
        }

        if (loadingDir.exists() && loadingDir.isDirectory()) {
            File[] files = loadingDir.listFiles((d, name) -> isImageFile(name));
            if (files != null) {
                for (File f : files) {
                    if (f.isFile() && f.length() > 0) {
                        result.add(new FileImageSource(f));
                    }
                }
            }
        }

        List<ImageSource> jarSources = getJarImageSources("assets/custommenu/loading_images");
        result.addAll(jarSources);

        return result;
    }

    private static List<ImageSource> getJarImageSources(String subPath) {
        List<ImageSource> list = new ArrayList<>();
        try {
            Optional<ModContainer> mod = FabricLoader.getInstance().getModContainer(CustomMenuMod.MOD_ID);
            if (mod.isPresent()) {
                Optional<Path> dirPath = mod.get().findPath(subPath);
                if (dirPath.isPresent()) {
                    try (Stream<Path> stream = Files.walk(dirPath.get(), 1)) {
                        stream.filter(Files::isRegularFile).forEach(p -> {
                            String name = p.getFileName().toString();
                            if (isImageFile(name)) {
                                list.add(new PathImageSource(p, name));
                            }
                        });
                    }
                }
            }
        } catch (Exception e) {
            CustomMenuMod.LOGGER.error("Failed to read jar image sources for " + subPath, e);
        }
        return list;
    }

    private static boolean isImageFile(String name) {
        String lower = name.toLowerCase();
        return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".bmp");
    }

    private static NativeImageBackedTexture loadTexture(ImageSource source) {
        try (InputStream is = source.openStream()) {
            if (is == null) return null;
            BufferedImage bImage = ImageIO.read(is);
            if (bImage == null) return null;

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(bImage, "png", baos);
            byte[] pngBytes = baos.toByteArray();

            try (ByteArrayInputStream bais = new ByteArrayInputStream(pngBytes)) {
                NativeImage nativeImage = NativeImage.read(bais);
                return new NativeImageBackedTexture(nativeImage);
            }
        } catch (Exception e) {
            CustomMenuMod.LOGGER.error("Failed to load texture from source: " + source.getName(), e);
            return null;
        }
    }

    public interface ImageSource {
        String getName();
        InputStream openStream() throws Exception;
    }

    public static class FileImageSource implements ImageSource {
        private final File file;
        public FileImageSource(File file) { this.file = file; }
        @Override public String getName() { return file.getName(); }
        @Override public InputStream openStream() throws Exception { return Files.newInputStream(file.toPath()); }
    }

    public static class PathImageSource implements ImageSource {
        private final Path path;
        private final String name;
        public PathImageSource(Path path, String name) { this.path = path; this.name = name; }
        @Override public String getName() { return name; }
        @Override public InputStream openStream() throws Exception { return Files.newInputStream(path); }
    }
}

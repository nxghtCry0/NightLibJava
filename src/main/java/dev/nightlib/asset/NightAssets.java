// src/main/java/dev/nightlib/asset/NightAssets.java
package dev.nightlib.asset;

import net.minecraft.resources.Identifier;

import java.util.Objects;

public final class NightAssets {
    public static final String DEFAULT_NAMESPACE = "nightlib";

    private static volatile String namespace = DEFAULT_NAMESPACE;
    private static volatile String fontAtlasPath = "textures/gui/font/satoshi_atlas.png";
    private static volatile String fontMetricsResourcePath = "gui_data/satoshi_metrics.json";

    private NightAssets() {
    }

    public static String namespace() {
        return namespace;
    }

    public static void setNamespace(String newNamespace) {
        if (newNamespace != null && !newNamespace.isBlank()) {
            namespace = newNamespace.trim();
        }
    }

    public static void setFontPaths(String atlasTexturePath, String metricsDataPath) {
        if (atlasTexturePath != null && !atlasTexturePath.isBlank()) {
            fontAtlasPath = atlasTexturePath.trim();
        }
        if (metricsDataPath != null && !metricsDataPath.isBlank()) {
            fontMetricsResourcePath = metricsDataPath.trim();
        }
    }

    public static Identifier id(String path) {
        Objects.requireNonNull(path, "path");
        return Identifier.fromNamespaceAndPath(namespace, path);
    }

    public static Identifier fontAtlasTexture() {
        return id(fontAtlasPath);
    }

    public static String fontAtlasClasspath() {
        return "/assets/" + namespace + "/" + fontAtlasPath;
    }

    public static String fontMetricsClasspath() {
        return "/assets/" + namespace + "/" + fontMetricsResourcePath;
    }

    public static Identifier iconTexture(String fileName) {
        return id("textures/gui/icons/" + fileName + ".png");
    }
}

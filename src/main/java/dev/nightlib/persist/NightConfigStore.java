// src/main/java/dev/nightlib/persist/NightConfigStore.java
package dev.nightlib.persist;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.nightlib.bind.NightKeybindManager;
import dev.nightlib.hud.NightHudManager;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.screen.NightNavigationMemory;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

public final class NightConfigStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final String appId;
    private final Path mainConfigPath;
    private final Path profilesDir;

    private NightCatalog catalog;
    private NightKeybindManager keybinds;
    private NightHudManager hudManager;
    private NightNavigationMemory navMemory;
    private Consumer<NightCatalogSnapshot> onCaptureExtra;
    private Consumer<NightCatalogSnapshot> onApplyExtra;

    public NightConfigStore(String appId) {
        this.appId = (appId != null && !appId.isBlank()) ? appId.trim() : "nightlib-app";
        Path configDir = FabricLoader.getInstance().getConfigDir();
        this.mainConfigPath = configDir.resolve(this.appId + ".json");
        this.profilesDir = configDir.resolve(this.appId + "-profiles");
    }

    public NightConfigStore bind(
        NightCatalog catalog,
        NightKeybindManager keybinds,
        NightHudManager hudManager,
        NightNavigationMemory navMemory
    ) {
        this.catalog = catalog;
        this.keybinds = keybinds;
        this.hudManager = hudManager;
        this.navMemory = navMemory;
        return this;
    }

    public NightConfigStore onCaptureExtra(Consumer<NightCatalogSnapshot> hook) {
        this.onCaptureExtra = hook;
        return this;
    }

    public NightConfigStore onApplyExtra(Consumer<NightCatalogSnapshot> hook) {
        this.onApplyExtra = hook;
        return this;
    }

    public Path mainConfigPath() {
        return mainConfigPath;
    }

    public synchronized void save() {
        writeSnapshotToPath(mainConfigPath);
    }

    public synchronized boolean load() {
        return readSnapshotFromPath(mainConfigPath);
    }

    public synchronized boolean saveProfile(String profileName) {
        String clean = sanitizeProfileName(profileName);
        if (clean.isEmpty()) return false;
        return writeSnapshotToPath(profilesDir.resolve(clean + ".json"));
    }

    public synchronized boolean loadProfile(String profileName) {
        String clean = sanitizeProfileName(profileName);
        if (clean.isEmpty()) return false;
        boolean ok = readSnapshotFromPath(profilesDir.resolve(clean + ".json"));
        if (ok) {
            save();
        }
        return ok;
    }

    public synchronized boolean deleteProfile(String profileName) {
        String clean = sanitizeProfileName(profileName);
        if (clean.isEmpty()) return false;
        try {
            return Files.deleteIfExists(profilesDir.resolve(clean + ".json"));
        } catch (IOException ignored) {
            return false;
        }
    }

    public List<String> listProfiles() {
        if (!Files.isDirectory(profilesDir)) {
            return List.of();
        }
        List<String> names = new ArrayList<>();
        try (Stream<Path> stream = Files.list(profilesDir)) {
            stream.filter(p -> p.getFileName().toString().endsWith(".json"))
                .forEach(p -> {
                    String fn = p.getFileName().toString();
                    names.add(fn.substring(0, fn.length() - 5));
                });
        } catch (IOException ignored) {
        }
        Collections.sort(names);
        return names;
    }

    private boolean writeSnapshotToPath(Path target) {
        try {
            NightCatalogSnapshot snap = NightStatePersistence.capture(catalog, keybinds, hudManager, navMemory);
            if (onCaptureExtra != null) {
                onCaptureExtra.accept(snap);
            }
            if (target.getParent() != null) {
                Files.createDirectories(target.getParent());
            }
            Files.writeString(target, GSON.toJson(snap));
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private boolean readSnapshotFromPath(Path source) {
        try {
            if (!Files.exists(source)) {
                return false;
            }
            String raw = Files.readString(source);
            NightCatalogSnapshot snap = GSON.fromJson(raw, NightCatalogSnapshot.class);
            if (snap == null) {
                return false;
            }
            NightStatePersistence.apply(snap, catalog, keybinds, hudManager, navMemory);
            if (onApplyExtra != null) {
                onApplyExtra.accept(snap);
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String sanitizeProfileName(String name) {
        if (name == null) return "";
        return name.trim().replaceAll("[^a-zA-Z0-9_\\- ]", "").trim();
    }
}

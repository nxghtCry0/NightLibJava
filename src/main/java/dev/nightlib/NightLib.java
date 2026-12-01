// src/main/java/dev/nightlib/NightLib.java
package dev.nightlib;

import dev.nightlib.asset.NightAssets;
import dev.nightlib.audio.NightSounds;
import dev.nightlib.bind.NightKeybindManager;
import dev.nightlib.hud.NightHudManager;
import dev.nightlib.notify.NightNotificationOverlay;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class NightLib implements ModInitializer {
    public static final String MOD_ID = NightAssets.DEFAULT_NAMESPACE;
    public static final Logger LOGGER = LoggerFactory.getLogger("NightLib");

    private static final CopyOnWriteArrayList<NightApp> APPS = new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArrayList<NightKeybindManager> STANDALONE_KEYBINDS = new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArrayList<NightNotificationOverlay> STANDALONE_NOTIFICATIONS = new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArrayList<NightHudManager> STANDALONE_HUD_MANAGERS = new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArrayList<Runnable> APP_REGISTERED_HOOKS = new CopyOnWriteArrayList<>();

    @Override
    public void onInitialize() {
        NightSounds.init();
        LOGGER.info("NightLib initialized.");
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void registerApp(NightApp app) {
        if (app != null && APPS.addIfAbsent(app)) {
            for (Runnable hook : APP_REGISTERED_HOOKS) {
                hook.run();
            }
        }
    }

    public static List<NightApp> apps() {
        return Collections.unmodifiableList(APPS);
    }

    public static void registerKeybindManager(NightKeybindManager manager) {
        if (manager != null) {
            STANDALONE_KEYBINDS.addIfAbsent(manager);
        }
    }

    public static List<NightKeybindManager> standaloneKeybindManagers() {
        return Collections.unmodifiableList(STANDALONE_KEYBINDS);
    }

    public static void registerNotificationOverlay(NightNotificationOverlay overlay) {
        if (overlay != null) {
            STANDALONE_NOTIFICATIONS.addIfAbsent(overlay);
        }
    }

    public static List<NightNotificationOverlay> standaloneNotifications() {
        return Collections.unmodifiableList(STANDALONE_NOTIFICATIONS);
    }

    public static void registerHudManager(NightHudManager hudManager) {
        if (hudManager != null) {
            STANDALONE_HUD_MANAGERS.addIfAbsent(hudManager);
        }
    }

    public static List<NightHudManager> standaloneHudManagers() {
        return Collections.unmodifiableList(STANDALONE_HUD_MANAGERS);
    }

    public static void onAppRegistered(Runnable callback) {
        if (callback != null) {
            APP_REGISTERED_HOOKS.add(callback);
        }
    }
}

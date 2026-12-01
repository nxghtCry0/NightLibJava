// src/main/java/dev/nightlib/client/NightLibClient.java
package dev.nightlib.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.NightApp;
import dev.nightlib.NightLib;
import dev.nightlib.bind.NightKeybindManager;
import dev.nightlib.hud.NightHudManager;
import dev.nightlib.model.NightSessionTracker;
import dev.nightlib.notify.NightNotificationOverlay;
import dev.nightlib.render.BlockIconRenderer;
import dev.nightlib.screen.NightScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;

public final class NightLibClient implements ClientModInitializer {
    private static boolean checkedDevShowcase = false;

    @Override
    public void onInitializeClient() {
        PictureInPictureRendererRegistry.register(ctx -> new BlockIconRenderer.NightItemPipRenderer());
        BlockIconRenderer.markPipRegistered();
        ClientTickEvents.END_CLIENT_TICK.register(NightLibClient::onEndClientTick);
    }

    private static void onEndClientTick(Minecraft client) {
        if (!checkedDevShowcase) {
            checkedDevShowcase = true;
            if (FabricLoader.getInstance().isDevelopmentEnvironment() && NightLib.apps().isEmpty()) {
                NightDevShowcase.registerIfNoAppsPresent();
            }
        }

        NightSessionTracker.tick(client);

        for (NightApp app : NightLib.apps()) {
            app.keybinds().flushQueuedActions();
        }
        for (NightKeybindManager mgr : NightLib.standaloneKeybindManagers()) {
            mgr.flushQueuedActions();
        }
    }

    public static void renderHudOverlays(GuiGraphicsExtractor graphics) {
        BlockIconRenderer.beginGuiFrame();
        for (NightApp app : NightLib.apps()) {
            app.hudManager().renderHud(graphics);
            app.notifications().renderHud(graphics);
        }
        for (NightHudManager hud : NightLib.standaloneHudManagers()) {
            hud.renderHud(graphics);
        }
        for (NightNotificationOverlay overlay : NightLib.standaloneNotifications()) {
            overlay.renderHud(graphics);
        }
    }

    public static boolean onKeyInput(int action, KeyEvent event) {
        int keyCode = event.key();
        if (keyCode < 0) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        Screen activeScreen = mc.gui.screen();
        if (activeScreen instanceof NightScreen nightScreen) {
            if (action == InputConstants.PRESS) {
                return nightScreen.onRawKeyForBind(keyCode, event.modifiers());
            }
            return false;
        }

        if (activeScreen == null && action == InputConstants.PRESS) {
            for (NightApp app : NightLib.apps()) {
                if (keyCode == app.defaultOpenKeyCode()) {
                    app.openScreen();
                    return true;
                }
            }
        }

        if (mc.player == null || mc.level == null) {
            return false;
        }
        if (activeScreen != null && action != InputConstants.RELEASE) {
            return false;
        }

        for (NightApp app : NightLib.apps()) {
            app.keybinds().handleInGameInput(false, keyCode, action, event.modifiers());
        }
        for (NightKeybindManager mgr : NightLib.standaloneKeybindManagers()) {
            mgr.handleInGameInput(false, keyCode, action, event.modifiers());
        }
        return false;
    }

    public static boolean onMouseInput(int button, int action, int modifiers) {
        Minecraft mc = Minecraft.getInstance();
        Screen activeScreen = mc.gui.screen();
        if (activeScreen instanceof NightScreen nightScreen) {
            if (action == InputConstants.PRESS) {
                return nightScreen.onRawMouseButtonForBind(button);
            }
            return false;
        }

        if (mc.player == null || mc.level == null) {
            return false;
        }
        if (activeScreen != null && action != InputConstants.RELEASE) {
            return false;
        }

        for (NightApp app : NightLib.apps()) {
            app.keybinds().handleInGameInput(true, button, action, modifiers);
        }
        for (NightKeybindManager mgr : NightLib.standaloneKeybindManagers()) {
            mgr.handleInGameInput(true, button, action, modifiers);
        }
        return false;
    }
}

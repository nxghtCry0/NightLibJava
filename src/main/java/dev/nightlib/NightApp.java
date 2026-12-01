// src/main/java/dev/nightlib/NightApp.java
package dev.nightlib;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.audio.StudioSoundSink;
import dev.nightlib.bind.NightInputBind;
import dev.nightlib.bind.NightKeybindManager;
import dev.nightlib.hud.NightHudEditorScreen;
import dev.nightlib.hud.NightHudElement;
import dev.nightlib.hud.NightHudManager;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.model.NightCatalogBuilder;
import dev.nightlib.model.NightDashboardProvider;
import dev.nightlib.model.NightSessionTracker;
import dev.nightlib.notify.NightNotificationConfig;
import dev.nightlib.notify.NightNotificationOverlay;
import dev.nightlib.persist.NightConfigStore;
import dev.nightlib.screen.NightClientOverview;
import dev.nightlib.screen.NightNavigationMemory;
import dev.nightlib.screen.NightScreen;
import dev.nightlib.screen.NightUiConfig;
import dev.nightlib.theme.MutableNightTheme;
import dev.nightlib.theme.NightCardStyle;
import dev.nightlib.theme.NightLayoutStyle;
import dev.nightlib.theme.NightThemeContext;
import dev.nightlib.theme.NightThemeStudio;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public final class NightApp {
    private final String id;
    private final String title;
    private final int defaultOpenKeyCode;
    private final MutableNightTheme theme;
    private final StudioSoundSink sounds;
    private final NightThemeStudio.StudioBindingState studioState;
    private final NightCatalog catalog;
    private final NightKeybindManager keybinds;
    private final NightNotificationOverlay notifications;
    private final NightHudManager hudManager;
    private final NightConfigStore configStore;
    private final NightNavigationMemory navigationMemory;
    private final NightUiConfig uiConfig;

    private NightApp(Builder b) {
        this.id = b.id;
        this.title = b.title;
        this.defaultOpenKeyCode = b.openKeyCode;
        this.theme = b.theme != null ? b.theme : new MutableNightTheme();
        this.theme.configureDefaultLayout(b.layoutStyle, b.cardStyle);
        this.sounds = b.sounds != null ? b.sounds : new StudioSoundSink();
        this.studioState = new NightThemeStudio.StudioBindingState();
        this.navigationMemory = new NightNavigationMemory();
        this.configStore = new NightConfigStore(this.id);

        NightCatalog builtCatalog = b.catalogBuilder != null ? b.catalogBuilder.build() : b.catalog;
        if (builtCatalog == null) {
            builtCatalog = NightCatalog.builder().build();
        }
        this.catalog = builtCatalog;

        if (b.includeSettingsStudio) {
            this.catalog.appendCategory(NightThemeStudio.createSettingsCategory(
                "settings",
                this.theme,
                this.sounds,
                this.studioState,
                this.configStore,
                this.navigationMemory,
                this::onStudioSync,
                b.allowLayoutSwitch
            ));
        }

        this.keybinds = new NightKeybindManager(this.catalog);
        this.keybinds.setIgnoredKeyPredicate(k -> k == this.defaultOpenKeyCode);

        this.hudManager = new NightHudManager(() -> this.theme);
        for (NightHudElement elem : b.hudElements) {
            this.hudManager.register(elem);
        }

        this.notifications = new NightNotificationOverlay(new NightNotificationConfig(
            () -> this.studioState.notificationsEnabled,
            () -> this.studioState.notificationLayout,
            () -> this.studioState.notificationDuration,
            () -> this.theme,
            this.sounds,
            scr -> scr instanceof NightScreen
        ));

        this.configStore.bind(this.catalog, this.keybinds, this.hudManager, this.navigationMemory);
        this.keybinds.setOnChanged(() -> {
            if (this.studioState.autoSave) {
                this.configStore.save();
            }
        });

        this.catalog.setOnCardToggleListener((card, enabled, notify) -> {
            if (this.studioState.autoSave) {
                this.configStore.save();
            }
            if (notify) {
                this.sounds.playToggle(enabled);
                NightSessionTracker.recordEvent(
                    (enabled ? "Turned on " : "Turned off ") + card.title(),
                    enabled ? "Mod enabled" : "Mod disabled",
                    card.icon()
                );
                NightInputBind bind = this.keybinds.getBind(card.id());
                String suffix = bind.isBound() ? " • " + bind.formatLabel() : "";
                this.notifications.pushToggle(
                    card.title(),
                    (enabled ? "Enabled" : "Disabled") + suffix,
                    card.icon(),
                    enabled
                );
            }
        });

        NightDashboardProvider resolvedDashboard = b.dashboard != null
            ? b.dashboard
            : (b.includeOverview ? new NightClientOverview(this.catalog, this.configStore::save) : null);

        NightUiConfig.Builder cfgBuilder = NightUiConfig.builder(this.catalog)
            .title(Component.literal(this.title))
            .allowLayoutSwitch(b.allowLayoutSwitch)
            .panelSize(b.panelWidth, b.panelHeight)
            .draggableWindow(b.draggableWindow)
            .resizableWindow(b.resizableWindow)
            .pauseGame(b.pauseGame)
            .theme(this.theme)
            .sounds(this.sounds)
            .keybinds(this.keybinds)
            .dashboard(resolvedDashboard)
            .notifications(this.notifications)
            .hudManager(this.hudManager)
            .searchPrompts(b.searchPrompts)
            .smartEscape(() -> this.studioState.smartEscape)
            .showSaveButton(true)
            .onSave(this.configStore::save)
            .onAutoSave(() -> {
                if (this.studioState.autoSave) {
                    this.configStore.save();
                }
            })
            .isToggleCloseKey(ev -> ev.key() == this.defaultOpenKeyCode)
            .isCancelBindKey(code -> code == this.defaultOpenKeyCode)
            .navigationMemory(this.navigationMemory);

        if (b.sidebarBrandTitle != null) {
            cfgBuilder.sidebarBrandTitle(b.sidebarBrandTitle);
        }
        if (b.sidebarSubtitle != null) {
            cfgBuilder.sidebarSubtitle(b.sidebarSubtitle);
        }
        if (b.uiCustomizer != null) {
            b.uiCustomizer.accept(cfgBuilder);
        }
        this.uiConfig = cfgBuilder.build();

        NightThemeContext.setCurrent(this.theme);
        this.configStore.load();
    }

    private void onStudioSync() {
        NightThemeContext.setCurrent(this.theme);
        if (this.studioState.autoSave) {
            this.configStore.save();
        }
    }

    public static Builder builder(String id, String title) {
        return new Builder(id, title);
    }

    public String id() { return id; }
    public String title() { return title; }
    public int defaultOpenKeyCode() { return defaultOpenKeyCode; }
    public MutableNightTheme theme() { return theme; }
    public StudioSoundSink sounds() { return sounds; }
    public NightCatalog catalog() { return catalog; }
    public NightKeybindManager keybinds() { return keybinds; }
    public NightNotificationOverlay notifications() { return notifications; }
    public NightHudManager hudManager() { return hudManager; }
    public NightConfigStore configStore() { return configStore; }
    public NightNavigationMemory navigationMemory() { return navigationMemory; }
    public NightUiConfig uiConfig() { return uiConfig; }

    public NightScreen createScreen() {
        return new NightScreen(uiConfig);
    }

    public void openScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null) {
            mc.gui.setScreen(createScreen());
        }
    }

    public void openHudEditor() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null) {
            mc.gui.setScreen(new NightHudEditorScreen(hudManager, mc.gui.screen(), sounds, configStore::save));
        }
    }

    public static final class Builder {
        private final String id;
        private final String title;
        private int openKeyCode = InputConstants.KEY_RSHIFT;
        private float panelWidth = 668.0f;
        private float panelHeight = 432.0f;
        private boolean draggableWindow = true;
        private boolean resizableWindow = true;
        private boolean pauseGame = false;
        private boolean includeSettingsStudio = true;
        private boolean includeOverview = true;
        private boolean allowLayoutSwitch = true;
        private NightLayoutStyle layoutStyle;
        private NightCardStyle cardStyle;
        private String sidebarBrandTitle;
        private String sidebarSubtitle;
        private MutableNightTheme theme;
        private StudioSoundSink sounds;
        private NightCatalog catalog;
        private NightCatalogBuilder catalogBuilder;
        private NightDashboardProvider dashboard;
        private List<String> searchPrompts = List.of("Search...");
        private final List<NightHudElement> hudElements = new ArrayList<>();
        private Consumer<NightUiConfig.Builder> uiCustomizer;

        public Builder(String id, String title) {
            this.id = Objects.requireNonNull(id, "id");
            this.title = Objects.requireNonNull(title, "title");
        }

        public Builder openKey(int keyCode) { this.openKeyCode = keyCode; return this; }
        public Builder panelSize(float width, float height) { this.panelWidth = width; this.panelHeight = height; return this; }
        public Builder draggableWindow(boolean draggable) { this.draggableWindow = draggable; return this; }
        public Builder resizableWindow(boolean resizable) { this.resizableWindow = resizable; return this; }
        public Builder pauseGame(boolean pause) { this.pauseGame = pause; return this; }
        public Builder includeSettingsStudio(boolean include) { this.includeSettingsStudio = include; return this; }
        public Builder includeOverview(boolean include) { this.includeOverview = include; return this; }
        public Builder layoutStyle(NightLayoutStyle style) { this.layoutStyle = style; return this; }
        public Builder cardStyle(NightCardStyle style) { this.cardStyle = style; return this; }
        public Builder allowLayoutSwitch(boolean allow) { this.allowLayoutSwitch = allow; return this; }
        public Builder sidebarBrandTitle(String brandTitle) { this.sidebarBrandTitle = brandTitle; return this; }
        public Builder sidebarSubtitle(String subtitle) { this.sidebarSubtitle = subtitle; return this; }
        public Builder theme(MutableNightTheme theme) { this.theme = theme; return this; }
        public Builder sounds(StudioSoundSink sounds) { this.sounds = sounds; return this; }
        public Builder dashboard(NightDashboardProvider dashboard) { this.dashboard = dashboard; return this; }
        public Builder searchPrompts(List<String> prompts) { this.searchPrompts = prompts; return this; }
        public Builder hudElement(NightHudElement element) { if (element != null) this.hudElements.add(element); return this; }
        public Builder customizeUiConfig(Consumer<NightUiConfig.Builder> customizer) { this.uiCustomizer = customizer; return this; }

        public Builder catalog(NightCatalog catalog) {
            this.catalog = catalog;
            return this;
        }

        public Builder catalog(Consumer<NightCatalogBuilder> builderConsumer) {
            if (this.catalogBuilder == null) {
                this.catalogBuilder = NightCatalog.builder();
            }
            if (builderConsumer != null) {
                builderConsumer.accept(this.catalogBuilder);
            }
            return this;
        }

        public NightApp build() {
            return new NightApp(this);
        }

        public NightApp register() {
            NightApp app = build();
            NightLib.registerApp(app);
            return app;
        }
    }
}

// src/main/java/dev/nightlib/screen/NightUiConfig.java
package dev.nightlib.screen;

import dev.nightlib.audio.NightSoundSink;
import dev.nightlib.bind.NightKeybindProvider;
import dev.nightlib.hud.NightHudManager;
import dev.nightlib.model.NightCard;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.model.NightControl;
import dev.nightlib.model.NightDashboardProvider;
import dev.nightlib.model.NightScreenActions;
import dev.nightlib.notify.NightNotificationOverlay;
import dev.nightlib.theme.NightTheme;
import dev.nightlib.theme.NightThemeContext;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

public final class NightUiConfig {
    private final NightCatalog catalog;
    private final Component title;
    private final String sidebarBrandTitle;
    private final String sidebarSubtitle;
    private final boolean allowLayoutSwitch;
    private final float defaultPanelWidth;
    private final float defaultPanelHeight;
    private final float minPanelWidth;
    private final float maxPanelWidth;
    private final float minPanelHeight;
    private final float maxPanelHeight;
    private final boolean draggableWindow;
    private final boolean resizableWindow;
    private final boolean pauseGame;
    private final NightTheme theme;
    private final NightSoundSink sounds;
    private final NightKeybindProvider keybinds;
    private final NightDashboardProvider dashboard;
    private final NightNotificationOverlay notifications;
    private final NightHudManager hudManager;
    private final boolean searchEnabled;
    private final List<String> searchPrompts;
    private final String defaultFooterHint;
    private final BooleanSupplier smartEscape;
    private final boolean showSaveButton;
    private final String saveToastMessage;
    private final Runnable onSave;
    private final Runnable onAutoSave;
    private final Predicate<KeyEvent> isToggleCloseKey;
    private final IntPredicate isCancelBindKey;
    private final BiPredicate<KeyEvent, NightScreenActions> onUnhandledKeyPressed;
    private final BiConsumer<NightCard, Boolean> onCardToggle;
    private final BiConsumer<NightCard, Integer> onChoiceChange;
    private final Consumer<NightControl> onControlChange;
    private final NightNavigationMemory navigationMemory;

    private NightUiConfig(Builder b) {
        this.catalog = Objects.requireNonNull(b.catalog, "catalog");
        this.title = b.title != null ? b.title : Component.literal("NightLib");
        this.sidebarBrandTitle = (b.sidebarBrandTitle != null && !b.sidebarBrandTitle.isBlank())
            ? b.sidebarBrandTitle
            : this.title.getString().toUpperCase(Locale.ROOT);
        this.sidebarSubtitle = b.sidebarSubtitle != null ? b.sidebarSubtitle : "Fabric 1.21.11";
        this.allowLayoutSwitch = b.allowLayoutSwitch;
        this.defaultPanelWidth = b.defaultPanelWidth;
        this.defaultPanelHeight = b.defaultPanelHeight;
        this.minPanelWidth = b.minPanelWidth;
        this.maxPanelWidth = Math.max(b.minPanelWidth, b.maxPanelWidth);
        this.minPanelHeight = b.minPanelHeight;
        this.maxPanelHeight = Math.max(b.minPanelHeight, b.maxPanelHeight);
        this.draggableWindow = b.draggableWindow;
        this.resizableWindow = b.resizableWindow;
        this.pauseGame = b.pauseGame;
        this.theme = b.theme != null ? b.theme : NightThemeContext.current();
        this.sounds = b.sounds != null ? b.sounds : NightSoundSink.SILENT;
        this.keybinds = b.keybinds;
        this.dashboard = b.dashboard;
        this.notifications = b.notifications;
        this.hudManager = b.hudManager;
        this.searchEnabled = b.searchEnabled;
        this.searchPrompts = b.searchPrompts != null && !b.searchPrompts.isEmpty() ? List.copyOf(b.searchPrompts) : List.of("Search...");
        this.defaultFooterHint = b.defaultFooterHint;
        this.smartEscape = b.smartEscape != null ? b.smartEscape : () -> true;
        this.showSaveButton = b.showSaveButton;
        this.saveToastMessage = b.saveToastMessage != null ? b.saveToastMessage : "Settings saved";
        this.onSave = b.onSave;
        this.onAutoSave = b.onAutoSave;
        this.isToggleCloseKey = b.isToggleCloseKey != null ? b.isToggleCloseKey : e -> false;
        this.isCancelBindKey = b.isCancelBindKey != null ? b.isCancelBindKey : k -> false;
        this.onUnhandledKeyPressed = b.onUnhandledKeyPressed;
        this.onCardToggle = b.onCardToggle;
        this.onChoiceChange = b.onChoiceChange;
        this.onControlChange = b.onControlChange;
        this.navigationMemory = b.navigationMemory != null ? b.navigationMemory : new NightNavigationMemory();
    }

    public static Builder builder(NightCatalog catalog) {
        return new Builder(catalog);
    }

    public NightCatalog catalog() { return catalog; }
    public Component title() { return title; }
    public String sidebarBrandTitle() { return sidebarBrandTitle; }
    public String sidebarSubtitle() { return sidebarSubtitle; }
    public boolean allowLayoutSwitch() { return allowLayoutSwitch; }
    public float defaultPanelWidth() { return defaultPanelWidth; }
    public float defaultPanelHeight() { return defaultPanelHeight; }
    public float minPanelWidth() { return minPanelWidth; }
    public float maxPanelWidth() { return maxPanelWidth; }
    public float minPanelHeight() { return minPanelHeight; }
    public float maxPanelHeight() { return maxPanelHeight; }
    public boolean draggableWindow() { return draggableWindow; }
    public boolean resizableWindow() { return resizableWindow; }
    public boolean pauseGame() { return pauseGame; }
    public NightTheme theme() { return theme; }
    public NightSoundSink sounds() { return sounds; }
    public NightKeybindProvider keybinds() { return keybinds; }
    public NightDashboardProvider dashboard() { return dashboard; }
    public NightNotificationOverlay notifications() { return notifications; }
    public NightHudManager hudManager() { return hudManager; }
    public boolean searchEnabled() { return searchEnabled; }
    public List<String> searchPrompts() { return searchPrompts; }
    public String defaultFooterHint() { return defaultFooterHint; }
    public BooleanSupplier smartEscape() { return smartEscape; }
    public boolean showSaveButton() { return showSaveButton; }
    public String saveToastMessage() { return saveToastMessage; }
    public Runnable onSave() { return onSave; }
    public Runnable onAutoSave() { return onAutoSave; }
    public Predicate<KeyEvent> isToggleCloseKey() { return isToggleCloseKey; }
    public IntPredicate isCancelBindKey() { return isCancelBindKey; }
    public BiPredicate<KeyEvent, NightScreenActions> onUnhandledKeyPressed() { return onUnhandledKeyPressed; }
    public BiConsumer<NightCard, Boolean> onCardToggle() { return onCardToggle; }
    public BiConsumer<NightCard, Integer> onChoiceChange() { return onChoiceChange; }
    public Consumer<NightControl> onControlChange() { return onControlChange; }
    public NightNavigationMemory navigationMemory() { return navigationMemory; }

    public static final class Builder {
        private final NightCatalog catalog;
        private Component title = Component.literal("NightLib");
        private String sidebarBrandTitle;
        private String sidebarSubtitle = "Fabric 1.21.11";
        private boolean allowLayoutSwitch = true;
        private float defaultPanelWidth = 668.0f;
        private float defaultPanelHeight = 432.0f;
        private float minPanelWidth = 536.0f;
        private float maxPanelWidth = 940.0f;
        private float minPanelHeight = 340.0f;
        private float maxPanelHeight = 640.0f;
        private boolean draggableWindow = true;
        private boolean resizableWindow = true;
        private boolean pauseGame = false;
        private NightTheme theme = NightThemeContext.current();
        private NightSoundSink sounds = NightSoundSink.SILENT;
        private NightKeybindProvider keybinds;
        private NightDashboardProvider dashboard;
        private NightNotificationOverlay notifications;
        private NightHudManager hudManager;
        private boolean searchEnabled = true;
        private List<String> searchPrompts = List.of("Search...");
        private String defaultFooterHint = "Right click a card for more settings. Drag the top bar to move, or drag the bottom right corner to resize.";
        private BooleanSupplier smartEscape = () -> true;
        private boolean showSaveButton = false;
        private String saveToastMessage = "Settings saved";
        private Runnable onSave;
        private Runnable onAutoSave;
        private Predicate<KeyEvent> isToggleCloseKey = e -> false;
        private IntPredicate isCancelBindKey = k -> false;
        private BiPredicate<KeyEvent, NightScreenActions> onUnhandledKeyPressed;
        private BiConsumer<NightCard, Boolean> onCardToggle;
        private BiConsumer<NightCard, Integer> onChoiceChange;
        private Consumer<NightControl> onControlChange;
        private NightNavigationMemory navigationMemory = new NightNavigationMemory();

        public Builder(NightCatalog catalog) {
            this.catalog = Objects.requireNonNull(catalog, "catalog");
        }

        public Builder title(Component title) { this.title = title; return this; }
        public Builder title(String title) { this.title = Component.literal(title); return this; }
        public Builder sidebarBrandTitle(String brandTitle) { this.sidebarBrandTitle = brandTitle; return this; }
        public Builder sidebarSubtitle(String subtitle) { this.sidebarSubtitle = subtitle; return this; }
        public Builder allowLayoutSwitch(boolean allow) { this.allowLayoutSwitch = allow; return this; }
        public Builder panelSize(float width, float height) { this.defaultPanelWidth = width; this.defaultPanelHeight = height; return this; }
        public Builder resizeBounds(float minW, float maxW, float minH, float maxH) {
            this.minPanelWidth = minW;
            this.maxPanelWidth = maxW;
            this.minPanelHeight = minH;
            this.maxPanelHeight = maxH;
            return this;
        }
        public Builder draggableWindow(boolean draggable) { this.draggableWindow = draggable; return this; }
        public Builder resizableWindow(boolean resizable) { this.resizableWindow = resizable; return this; }
        public Builder pauseGame(boolean pauseGame) { this.pauseGame = pauseGame; return this; }
        public Builder theme(NightTheme theme) { this.theme = theme; return this; }
        public Builder sounds(NightSoundSink sounds) { this.sounds = sounds; return this; }
        public Builder keybinds(NightKeybindProvider keybinds) { this.keybinds = keybinds; return this; }
        public Builder dashboard(NightDashboardProvider dashboard) { this.dashboard = dashboard; return this; }
        public Builder notifications(NightNotificationOverlay notifications) { this.notifications = notifications; return this; }
        public Builder hudManager(NightHudManager hudManager) { this.hudManager = hudManager; return this; }
        public Builder searchEnabled(boolean enabled) { this.searchEnabled = enabled; return this; }
        public Builder searchPrompts(List<String> prompts) { this.searchPrompts = prompts; return this; }
        public Builder defaultFooterHint(String hint) { this.defaultFooterHint = hint; return this; }
        public Builder smartEscape(BooleanSupplier smartEscape) { this.smartEscape = smartEscape; return this; }
        public Builder showSaveButton(boolean show) { this.showSaveButton = show; return this; }
        public Builder saveToastMessage(String msg) { this.saveToastMessage = msg; return this; }
        public Builder onSave(Runnable onSave) { this.onSave = onSave; return this; }
        public Builder onAutoSave(Runnable onAutoSave) { this.onAutoSave = onAutoSave; return this; }
        public Builder isToggleCloseKey(Predicate<KeyEvent> predicate) { this.isToggleCloseKey = predicate; return this; }
        public Builder isCancelBindKey(IntPredicate predicate) { this.isCancelBindKey = predicate; return this; }
        public Builder onUnhandledKeyPressed(BiPredicate<KeyEvent, NightScreenActions> handler) { this.onUnhandledKeyPressed = handler; return this; }
        public Builder onCardToggle(BiConsumer<NightCard, Boolean> cb) { this.onCardToggle = cb; return this; }
        public Builder onChoiceChange(BiConsumer<NightCard, Integer> cb) { this.onChoiceChange = cb; return this; }
        public Builder onControlChange(Consumer<NightControl> cb) { this.onControlChange = cb; return this; }
        public Builder navigationMemory(NightNavigationMemory memory) { this.navigationMemory = memory; return this; }

        public NightUiConfig build() {
            return new NightUiConfig(this);
        }
    }
}

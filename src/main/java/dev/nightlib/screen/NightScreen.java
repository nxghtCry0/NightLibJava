// src/main/java/dev/nightlib/screen/NightScreen.java
package dev.nightlib.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.audio.NightSoundSink;
import dev.nightlib.bind.BindMode;
import dev.nightlib.bind.NightInputBind;
import dev.nightlib.bind.NightKeybindProvider;
import dev.nightlib.hud.NightHudEditorScreen;
import dev.nightlib.model.NightCard;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.model.NightCategory;
import dev.nightlib.model.NightControl;
import dev.nightlib.model.NightModal;
import dev.nightlib.model.NightScreenActions;
import dev.nightlib.model.NightSection;
import dev.nightlib.model.NightSessionTracker;
import dev.nightlib.model.NightTab;
import dev.nightlib.render.BlockIconRenderer;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SmoothScroller;
import dev.nightlib.theme.NightLayoutStyle;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.List;
import java.util.Locale;

public class NightScreen extends Screen implements NightScreenActions {
    private final NightUiConfig config;
    private final NightScreenState state = new NightScreenState();

    private int selectedCategoryIndex;
    private int selectedTabIndex;

    private long lastFrameNanos = System.nanoTime();
    private float currentUiScale = 0.96f;
    private float currentRenderScale = 0.96f;
    private float currentCenterX;
    private float currentCenterY;

    public NightScreen(NightUiConfig config) {
        super(config.title());
        this.config = config;
        List<NightCategory> cats = config.catalog().visibleCategories();
        this.selectedCategoryIndex = Math.clamp(config.navigationMemory().selectedCategoryIndex(), 0, Math.max(0, cats.size() - 1));
        int tabCount = cats.isEmpty() ? 0 : cats.get(selectedCategoryIndex).visibleTabs().size();
        this.selectedTabIndex = config.navigationMemory().tabForCategory(selectedCategoryIndex, tabCount);
        recordHistory();
    }

    public final NightUiConfig config() {
        return config;
    }

    @Override
    public NightTheme theme() {
        return config.theme();
    }

    @Override
    public NightSoundSink sounds() {
        return config.sounds();
    }

    @Override
    public float elapsedSeconds() {
        return state.elapsedSeconds;
    }

    @Override
    public float panelWidth() {
        float custom = config.navigationMemory().customPanelWidth();
        float defW = config.theme().layoutStyle() == NightLayoutStyle.CLIENT
            ? Math.max(config.defaultPanelWidth(), 748.0f)
            : config.defaultPanelWidth();
        float raw = custom > 0.0f ? custom : defW;
        return Math.clamp(raw, config.minPanelWidth(), config.maxPanelWidth());
    }

    @Override
    public float panelHeight() {
        float custom = config.navigationMemory().customPanelHeight();
        float defH = config.theme().layoutStyle() == NightLayoutStyle.CLIENT
            ? Math.max(config.defaultPanelHeight(), 448.0f)
            : config.defaultPanelHeight();
        float raw = custom > 0.0f ? custom : defH;
        return Math.clamp(raw, config.minPanelHeight(), config.maxPanelHeight());
    }

    @Override
    protected void init() {
        super.init();
        if (!state.playedOpenSound) {
            state.playedOpenSound = true;
            config.sounds().playOpen();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return config.pauseGame();
    }

    @Override
    public boolean isInputCaptured() {
        boolean modalFocused = state.activeModal != null && state.activeModal.isTextInputFocused();
        boolean customFocused = hasCustomSectionTextFocus();
        return state.searchFocused
            || state.focusedTextControl != null
            || state.editingSlider != null
            || state.editingRangeSlider != null
            || modalFocused
            || customFocused
            || state.listeningBindId != null
            || state.listeningStandaloneControl != null;
    }

    public boolean onRawKeyForBind(int keyCode, int modifiers) {
        if (state.listeningStandaloneControl != null) {
            NightControl.Keybind kb = state.listeningStandaloneControl;
            if (keyCode == InputConstants.KEY_ESCAPE || keyCode == InputConstants.KEY_BACKSPACE || keyCode == InputConstants.KEY_DELETE) {
                kb.setStandalone(NightInputBind.NONE, kb.standaloneMode(), true);
                state.listeningStandaloneControl = null;
                showToast("Cleared " + kb.label() + " bind");
                config.sounds().playClick(0.92f);
                triggerAutoSave();
                return true;
            }
            if (isPureModifierKey(keyCode)) {
                return true;
            }
            if (keyCode > 0) {
                NightInputBind bind = NightInputBind.key(keyCode, modifiers);
                kb.setStandalone(bind, kb.standaloneMode(), true);
                state.listeningStandaloneControl = null;
                NightSessionTracker.recordEvent("Bound " + kb.label(), "Assigned to " + bind.formatLabel(), LucideIcon.MOUSE);
                showToast("Bound " + kb.label() + " to " + bind.formatLabel());
                config.sounds().playNotify();
                triggerAutoSave();
                return true;
            }
            return true;
        }

        String activeBindId = state.listeningBindId;
        if (activeBindId == null) {
            return false;
        }
        NightKeybindProvider provider = config.keybinds();
        if (provider == null) {
            state.listeningBindId = null;
            return false;
        }
        if (keyCode == InputConstants.KEY_ESCAPE || keyCode == InputConstants.KEY_BACKSPACE || keyCode == InputConstants.KEY_DELETE) {
            provider.setBind(activeBindId, NightInputBind.NONE);
            state.listeningBindId = null;
            showToast("Cleared " + config.catalog().itemTitle(activeBindId) + " bind");
            config.sounds().playClick(0.92f);
            return true;
        }
        if (config.isCancelBindKey().test(keyCode)) {
            state.listeningBindId = null;
            config.sounds().playClick(0.95f);
            return true;
        }
        if (isPureModifierKey(keyCode)) {
            return true;
        }
        if (keyCode > 0) {
            NightInputBind bind = NightInputBind.key(keyCode, modifiers);
            provider.setBind(activeBindId, bind);
            state.listeningBindId = null;
            NightSessionTracker.recordEvent("Bound " + config.catalog().itemTitle(activeBindId), "Assigned to " + bind.formatLabel(), LucideIcon.MOUSE);
            showToast("Bound " + config.catalog().itemTitle(activeBindId) + " to " + bind.formatLabel());
            config.sounds().playNotify();
            return true;
        }
        return true;
    }

    public boolean onRawMouseButtonForBind(int button) {
        if (state.listeningStandaloneControl != null) {
            if (button == InputConstants.MOUSE_BUTTON_MIDDLE || button >= InputConstants.MOUSE_BUTTON_4) {
                NightControl.Keybind kb = state.listeningStandaloneControl;
                NightInputBind bind = NightInputBind.mouse(button);
                kb.setStandalone(bind, kb.standaloneMode(), true);
                state.listeningStandaloneControl = null;
                NightSessionTracker.recordEvent("Bound " + kb.label(), "Assigned to " + bind.formatLabel(), LucideIcon.MOUSE);
                showToast("Bound " + kb.label() + " to " + bind.formatLabel());
                config.sounds().playNotify();
                triggerAutoSave();
                return true;
            }
            return false;
        }

        String activeBindId = state.listeningBindId;
        if (activeBindId == null) {
            return false;
        }
        NightKeybindProvider provider = config.keybinds();
        if (provider == null) {
            state.listeningBindId = null;
            return false;
        }
        if (button == InputConstants.MOUSE_BUTTON_MIDDLE || button >= InputConstants.MOUSE_BUTTON_4) {
            NightInputBind bind = NightInputBind.mouse(button);
            provider.setBind(activeBindId, bind);
            state.listeningBindId = null;
            NightSessionTracker.recordEvent("Bound " + config.catalog().itemTitle(activeBindId), "Assigned to " + bind.formatLabel(), LucideIcon.MOUSE);
            showToast("Bound " + config.catalog().itemTitle(activeBindId) + " to " + bind.formatLabel());
            config.sounds().playNotify();
            return true;
        }
        return false;
    }

    private static boolean isPureModifierKey(int keyCode) {
        return keyCode == InputConstants.KEY_LSHIFT || keyCode == InputConstants.KEY_RSHIFT
            || keyCode == InputConstants.KEY_LCONTROL || keyCode == InputConstants.KEY_RCONTROL
            || keyCode == InputConstants.KEY_LALT || keyCode == InputConstants.KEY_RALT;
    }

    @Override
    public void syncTextInput() {
        boolean active = state.searchFocused
            || state.focusedTextControl != null
            || state.editingSlider != null
            || state.editingRangeSlider != null
            || (state.activeModal != null && state.activeModal.isTextInputFocused())
            || hasCustomSectionTextFocus();
        if (active) {
            minecraft.textInputManager().startTextInput(this);
        } else {
            minecraft.textInputManager().stopTextInput(this);
        }
    }

    private void unfocusInlineInputs() {
        if (state.editingSlider != null) {
            commitSliderBuffer();
            state.editingSlider = null;
        }
        if (state.editingRangeSlider != null) {
            commitRangeSliderBuffer();
            state.editingRangeSlider = null;
        }
        if (state.focusedTextControl != null) {
            state.focusedTextControl = null;
        }
        clearAllCustomSectionFocus();
        syncTextInput();
    }

    private void commitSliderBuffer() {
        if (state.editingSlider == null) return;
        try {
            float val = Float.parseFloat(state.editingSliderBuffer.trim());
            state.editingSlider.set(val);
            if (config.onControlChange() != null) config.onControlChange().accept(state.editingSlider);
            config.catalog().notifyControlChanged(state.editingSlider);
            triggerAutoSave();
        } catch (NumberFormatException ignored) {
        }
        state.editingSlider = null;
        state.editingSliderBuffer = "";
    }

    private void commitRangeSliderBuffer() {
        if (state.editingRangeSlider == null) return;
        try {
            float val = Float.parseFloat(state.editingRangeBuffer.trim());
            NightControl.RangeSlider rs = state.editingRangeSlider;
            if (state.editingRangeHigh) {
                rs.setRange(rs.low(), Math.max(val, rs.low()), true);
            } else {
                rs.setRange(Math.min(val, rs.high()), rs.high(), true);
            }
            if (config.onControlChange() != null) config.onControlChange().accept(rs);
            config.catalog().notifyControlChanged(rs);
            triggerAutoSave();
        } catch (NumberFormatException ignored) {
        }
        state.editingRangeSlider = null;
        state.editingRangeBuffer = "";
    }

    private void updateSearchFocus(boolean focused) {
        if (state.searchFocused == focused) return;
        state.searchFocused = focused;
        if (focused) {
            if (state.editingSlider != null) commitSliderBuffer();
            if (state.editingRangeSlider != null) commitRangeSliderBuffer();
            state.focusedTextControl = null;
            clearAllCustomSectionFocus();
        }
        syncTextInput();
    }

    private boolean hasCustomSectionTextFocus() {
        for (NightSection sec : activeCustomSections()) {
            if (sec.isTextInputFocused()) return true;
        }
        return false;
    }

    private void clearAllCustomSectionFocus() {
        for (NightSection sec : activeCustomSections()) {
            sec.clearFocus(this);
        }
    }

    private List<NightSection> activeCustomSections() {
        if (state.dashboardOpen) return List.of();
        if (state.openDetailCardId != null) {
            NightCard c = config.catalog().findCard(state.openDetailCardId);
            return (c != null && c.customSection() != null) ? List.of(c.customSection()) : List.of();
        }
        if (isSearchModeActive()) return List.of();

        NightTab tab;
        if (config.theme().layoutStyle() == NightLayoutStyle.CLIENT) {
            NightCategory cat = currentVisibleCategory();
            if (cat == null) return List.of();
            List<NightTab> tabs = cat.visibleTabs();
            int pill = config.navigationMemory().clientPillForCategory(selectedCategoryIndex, tabs.size());
            if (pill >= 0 && pill < tabs.size()) {
                tab = tabs.get(pill);
            } else if (pill == NightNavigationMemory.CLIENT_PILL_ALL && tabs.size() == 1) {
                tab = tabs.get(0);
            } else {
                return List.of();
            }
        } else {
            tab = currentVisibleTab();
        }

        if (tab == null) return List.of();
        if (tab.topSection() != null && tab.customSection() != null) {
            return List.of(tab.topSection(), tab.customSection());
        }
        if (tab.topSection() != null) return List.of(tab.topSection());
        if (tab.customSection() != null) return List.of(tab.customSection());
        return List.of();
    }

    private NightScreenState.NavEntry currentNavEntry() {
        NightCategory cat = currentVisibleCategory();
        int tCount = cat != null ? cat.visibleTabs().size() : 0;
        int pill = config.navigationMemory().clientPillForCategory(selectedCategoryIndex, tCount);
        return new NightScreenState.NavEntry(
            selectedCategoryIndex,
            selectedTabIndex,
            pill,
            state.openDetailCardId,
            state.dashboardOpen
        );
    }

    private void recordHistory() {
        state.pushHistory(currentNavEntry());
    }

    private void applyNavEntry(NightScreenState.NavEntry entry) {
        List<NightCategory> cats = config.catalog().visibleCategories();
        if (!cats.isEmpty()) {
            selectedCategoryIndex = Math.clamp(entry.categoryIdx(), 0, cats.size() - 1);
            config.navigationMemory().setSelectedCategoryIndex(selectedCategoryIndex);
            int tCount = cats.get(selectedCategoryIndex).visibleTabs().size();
            if (tCount > 0) {
                selectedTabIndex = Math.clamp(entry.tabIdx(), 0, tCount - 1);
                config.navigationMemory().rememberTab(selectedCategoryIndex, selectedTabIndex);
            } else {
                selectedTabIndex = 0;
            }
            config.navigationMemory().rememberClientPill(selectedCategoryIndex, entry.clientPill());
        }
        state.openDetailCardId = (entry.detailCardId() != null && config.catalog().findCard(entry.detailCardId()) != null)
            ? entry.detailCardId()
            : null;
        state.dashboardOpen = entry.dashboardOpen() && config.dashboard() != null;
        if (state.openDetailCardId != null) {
            state.detailMasterToggleAnim = config.catalog().isEnabled(state.openDetailCardId) ? 1.0f : 0.0f;
        }
        state.searchQuery = "";
        config.navigationMemory().setSearchFilter(NightCatalog.SearchFilter.ALL);
        updateSearchFocus(false);
        unfocusInlineInputs();
        state.subtabScroller.reset();
        state.detailScroller.reset();
        state.dashboardScroller.reset();
        state.contentCascadeProgress = 0.0f;
    }

    private boolean navigateBack() {
        if (state.navHistoryPos > 0) {
            state.navHistoryPos--;
            applyNavEntry(state.navHistory.get(state.navHistoryPos));
            config.sounds().playTab(0.95f);
            return true;
        }
        if (state.dashboardOpen || state.openDetailCardId != null) {
            state.dashboardOpen = false;
            state.openDetailCardId = null;
            unfocusInlineInputs();
            recordHistory();
            config.sounds().playTab(0.95f);
            return true;
        }
        return false;
    }

    private boolean navigateForward() {
        if (state.canGoForward()) {
            state.navHistoryPos++;
            applyNavEntry(state.navHistory.get(state.navHistoryPos));
            config.sounds().playTab(1.05f);
            return true;
        }
        return false;
    }

    private boolean isSearchModeActive() {
        return !state.searchQuery.isBlank() || config.navigationMemory().searchFilter() != NightCatalog.SearchFilter.ALL;
    }

    private NightCategory currentVisibleCategory() {
        List<NightCategory> cats = config.catalog().visibleCategories();
        if (cats.isEmpty()) return null;
        selectedCategoryIndex = Math.clamp(selectedCategoryIndex, 0, cats.size() - 1);
        return cats.get(selectedCategoryIndex);
    }

    private NightTab currentVisibleTab() {
        NightCategory cat = currentVisibleCategory();
        if (cat == null) return null;
        List<NightTab> tabs = cat.visibleTabs();
        if (tabs.isEmpty()) return null;
        selectedTabIndex = Math.clamp(selectedTabIndex, 0, tabs.size() - 1);
        return tabs.get(selectedTabIndex);
    }

    public void requestAnimatedClose() {
        if (!state.closing) {
            state.closing = true;
            state.listeningBindId = null;
            state.listeningStandaloneControl = null;
            state.searchFocused = false;
            closeModal();
            unfocusInlineInputs();
            config.sounds().playClose();
            triggerAutoSave();
        }
    }

    @Override
    public void requestClose() {
        requestAnimatedClose();
    }

    @Override
    public void closeOverlays() {
        state.dashboardOpen = false;
        state.openDetailCardId = null;
        closeModal();
        unfocusInlineInputs();
    }

    @Override
    public void openModal(NightModal modal) {
        if (state.activeModal != null) {
            state.activeModal.onClose(this);
        }
        state.activeModal = modal;
        state.modalAnim = 0.0f;
        syncTextInput();
    }

    @Override
    public void closeModal() {
        if (state.activeModal != null) {
            state.activeModal.onClose(this);
            state.activeModal = null;
            syncTextInput();
        }
    }

    @Override
    public void openHudEditor() {
        if (config.hudManager() == null) return;
        minecraft.gui.setScreen(new NightHudEditorScreen(config.hudManager(), this, config.sounds(), this::triggerAutoSave));
    }

    @Override
    public void refreshDashboardAnimation() {
        state.dashboardOpenTime = state.elapsedSeconds;
    }

    @Override
    public void openCardDetail(String cardId, float localX, float localY) {
        if (config.catalog().findCard(cardId) == null) return;
        state.dashboardOpen = false;
        state.openDetailCardId = cardId;
        state.detailOpenTime = state.elapsedSeconds;
        state.detailScroller.reset();
        updateSearchFocus(false);
        unfocusInlineInputs();
        state.detailMasterToggleAnim = config.catalog().isEnabled(cardId) ? 1.0f : 0.0f;
        recordHistory();
        spawnRipple(localX, localY, 26f, config.theme().accentColor());
        config.sounds().playClick(1.10f);
    }

    @Override
    public void openCardDetailAndHighlight(String cardId, String controlId, float localX, float localY) {
        openCardDetail(cardId, localX, localY);
        state.pendingScrollToControlId = controlId;
    }

    @Override
    public void showToast(String message) {
        if (!config.theme().toastsEnabled() || message == null || message.isEmpty()) return;
        state.toastText = message;
        state.toastTimer = 2.1f;
        state.toastCreatedSec = state.elapsedSeconds;
    }

    @Override
    public void pushTooltip(String title, String body, float anchorX, float anchorY) {
        state.tooltipTitle = title != null ? title : "";
        state.tooltipBody = body != null ? body : "";
        state.tooltipAnchorX = anchorX;
        state.tooltipAnchorY = anchorY;
        state.tooltipRequestedThisFrame = true;
    }

    @Override
    public void spawnRipple(float x, float y, float maxRadius, int color) {
        if (state.ripples.size() < 18) {
            state.ripples.add(new NightScreenState.Ripple(x, y, maxRadius, color));
        }
    }

    @Override
    public void triggerAutoSave() {
        if (config.onAutoSave() != null) {
            config.onAutoSave().run();
        }
    }

    @Override
    public void onClose() {
        state.listeningBindId = null;
        state.listeningStandaloneControl = null;
        state.searchFocused = false;
        closeModal();
        unfocusInlineInputs();
        triggerAutoSave();
        super.onClose();
    }

    @Override
    public void removed() {
        minecraft.textInputManager().stopTextInput(this);
        super.removed();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        if (minecraft.level == null) {
            extractPanorama(graphics, a);
        }
        if (config.theme().blurEnabled()) {
            extractBlurredBackground(graphics);
        }
        float eased = NightRender.easeOutCubic(state.openProgress);
        int scrimAlpha = config.theme().backdropScrimAlpha(eased);
        if (scrimAlpha > 0) {
            graphics.fill(0, 0, width, height, NightColor.argb(scrimAlpha, 8, 10, 15));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        BlockIconRenderer.beginGuiFrame();
        long now = System.nanoTime();
        float rawDt = Math.max(0L, now - lastFrameNanos) / 1_000_000_000.0f;
        lastFrameNanos = now;
        float speedScale = config.theme().animationSpeedScale();
        float dt = Math.clamp(rawDt, 0.0005f, 0.05f);
        float animDt = dt * speedScale;
        state.elapsedSeconds += dt;

        if (!state.closing) {
            state.openProgress = Math.min(1.0f, state.openProgress + animDt * 4.8f);
        } else {
            state.openProgress = Math.max(0.0f, state.openProgress - animDt * 7.2f);
            if (state.openProgress <= 0.01f) {
                minecraft.gui.setScreen(null);
                return;
            }
        }

        state.dashboardProgress = state.dashboardOpen
            ? Math.min(1.0f, state.dashboardProgress + animDt * 6.4f)
            : Math.max(0.0f, state.dashboardProgress - animDt * 7.0f);

        if (state.openDetailCardId != null && !state.dashboardOpen) {
            state.renderedDetailCardId = state.openDetailCardId;
            state.detailProgress = Math.min(1.0f, state.detailProgress + animDt * 6.2f);
        } else {
            state.detailProgress = Math.max(0.0f, state.detailProgress - animDt * 6.8f);
            if (state.detailProgress <= 0.01f) {
                state.renderedDetailCardId = null;
            }
        }

        state.railScroller.update(animDt, dt);
        state.subtabScroller.update(animDt, dt);
        state.detailScroller.update(animDt, dt);
        state.searchScroller.update(animDt, dt);
        state.dashboardScroller.update(animDt, dt);
        state.searchKeyPulse = NightRender.approachExp(state.searchKeyPulse, 0.0f, 12.0f, dt);

        state.contentCascadeProgress = Math.min(1.0f, state.contentCascadeProgress + animDt * 3.8f);
        if (state.saveConfirmTimer > 0.0f) state.saveConfirmTimer = Math.max(0.0f, state.saveConfirmTimer - dt);
        if (state.toastTimer > 0.0f) state.toastTimer = Math.max(0.0f, state.toastTimer - dt);
        state.toastAnim = NightRender.approachExp(state.toastAnim, state.toastTimer > 0.0f ? 1.0f : 0.0f, 14.0f, animDt);
        state.modalAnim = NightRender.approachExp(state.modalAnim, state.activeModal != null ? 1.0f : 0.0f, 16.0f, animDt);

        NightLayoutStyle layout = config.theme().layoutStyle();
        boolean clientLayout = layout == NightLayoutStyle.CLIENT;
        if (state.lastRenderedLayout != layout) {
            state.lastRenderedLayout = layout;
            state.railIndicatorY = -1.0f;
            state.subtabUnderlineX = -1.0f;
            state.contentCascadeProgress = 0.0f;
        }

        float panelW = panelWidth();
        float panelH = panelHeight();
        float fitW = (width - 14.0f) / panelW;
        float fitH = (height - 12.0f) / panelH;
        float maxFit = Math.min(fitW, fitH);
        float baseFit = Math.min(1.22f, maxFit);
        currentUiScale = Math.clamp(baseFit * config.theme().uiSizeScale(), 0.42f, Math.max(0.42f, maxFit));

        float openScale;
        if (state.closing) {
            openScale = 0.94f + 0.06f * NightRender.easeOutCubic(state.openProgress);
        } else {
            openScale = switch (config.theme().motionCurve()) {
                case LINEAR -> 0.95f + 0.05f * state.openProgress;
                case EASE -> 0.94f + 0.06f * NightRender.easeOutCubic(state.openProgress);
                case SNAPPY -> 0.96f + 0.04f * NightRender.easeOutCubic(Math.min(1.0f, state.openProgress * 1.25f));
                case SPRING -> 0.92f + 0.08f * NightRender.easeOutBack(state.openProgress, 0.90f);
            };
        }
        float panelAlpha = NightRender.easeOutCubic(state.openProgress);
        float slideOffsetY = (1.0f - panelAlpha) * 8.0f;

        currentRenderScale = currentUiScale * openScale;
        float halfScaledW = panelW * currentRenderScale * 0.5f;
        float halfScaledH = panelH * currentRenderScale * 0.5f;
        float maxOffX = Math.max(0.0f, width * 0.5f - halfScaledW - 4.0f);
        float maxOffY = Math.max(0.0f, height * 0.5f - halfScaledH - 4.0f);
        float clampedOffX = Math.clamp(config.navigationMemory().windowOffsetX(), -maxOffX, maxOffX);
        float clampedOffY = Math.clamp(config.navigationMemory().windowOffsetY(), -maxOffY, maxOffY);

        currentCenterX = width * 0.5f + clampedOffX;
        currentCenterY = height * 0.5f + clampedOffY + slideOffsetY;

        float lx = toLocalX(mouseX);
        float ly = toLocalY(mouseY);
        boolean modalBlocking = state.activeModal != null;

        state.clearHitboxes();
        state.tooltipRequestedThisFrame = false;
        NightCategory activeCategory = currentVisibleCategory();
        NightTab activeTab = currentVisibleTab();
        for (NightSection sec : activeCustomSections()) {
            sec.clearHitboxes();
        }
        if (state.renderedDetailCardId != null) {
            NightCard dc = config.catalog().findCard(state.renderedDetailCardId);
            if (dc != null && dc.customSection() != null) dc.customSection().clearHitboxes();
        }

        List<NightCategory> visibleCategories = config.catalog().visibleCategories();
        List<NightTab> visibleTabs = activeCategory != null ? activeCategory.visibleTabs() : List.of();
        int clientPill = config.navigationMemory().clientPillForCategory(selectedCategoryIndex, visibleTabs.size());

        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(currentCenterX, currentCenterY);
        pose.scale(currentRenderScale, currentRenderScale);
        pose.translate(-panelW * 0.5f, -panelH * 0.5f);

        try {
            float bodyLx = modalBlocking ? -9999f : lx;
            float bodyLy = modalBlocking ? -9999f : ly;

            NightChrome.renderWindowSurface(graphics, config, state, panelW, panelH, bodyLx, bodyLy, animDt, panelAlpha);
            if (clientLayout) {
                NightChrome.renderClientSidebar(graphics, minecraft, config, state, modalBlocking ? null : this, visibleCategories, selectedCategoryIndex, panelH, bodyLx, bodyLy, animDt, panelAlpha);
                NightChrome.renderClientHeader(graphics, config, state, modalBlocking ? null : this, activeCategory, visibleTabs, clientPill, panelW, bodyLx, bodyLy, animDt, panelAlpha);
            } else {
                NightChrome.renderLeftRail(graphics, config, state, modalBlocking ? null : this, visibleCategories, selectedCategoryIndex, panelH, bodyLx, bodyLy, animDt, panelAlpha);
                NightChrome.renderHeader(graphics, minecraft, config, state, modalBlocking ? null : this, visibleTabs, selectedTabIndex, panelW, bodyLx, bodyLy, animDt, panelAlpha);
            }

            String fsId = state.renderedDetailCardId;
            boolean searchMode = isSearchModeActive();
            int scissorLeft = clientLayout ? ((int) NightChrome.CLIENT_SIDEBAR_W + 2) : 50;
            int scissorRight = (int) (panelW - 6f);
            int scissorBottom = (int) (panelH - 8f);
            int outerScissorTop = clientLayout ? 42 : 44;

            NightRender.enableScissor(graphics, scissorLeft, outerScissorTop, scissorRight, scissorBottom);

            if (state.dashboardProgress > 0.01f && config.dashboard() != null) {
                float pAlpha = NightRender.easeOutCubic(state.dashboardProgress);
                if (pAlpha < 0.99f) {
                    float bgAlpha = panelAlpha * (1.0f - pAlpha);
                    renderBaseCardsRegion(graphics, clientLayout, searchMode, activeCategory, activeTab, clientPill, scissorLeft, scissorRight, scissorBottom, panelW, panelH, -999f, -999f, animDt, dt, bgAlpha, false);
                }
                NightDashboardView.render(graphics, minecraft, config, state, modalBlocking ? null : this, panelW, panelH, bodyLx, bodyLy, animDt, panelAlpha * pAlpha, state.dashboardOpen && !modalBlocking);
            } else if (fsId != null && state.detailProgress > 0.01f) {
                float fsAlpha = NightRender.easeOutCubic(state.detailProgress);
                if (fsAlpha < 0.99f) {
                    float bgAlpha = panelAlpha * (1.0f - fsAlpha);
                    renderBaseCardsRegion(graphics, clientLayout, searchMode, activeCategory, activeTab, clientPill, scissorLeft, scissorRight, scissorBottom, panelW, panelH, -999f, -999f, animDt, dt, bgAlpha, false);
                }
                NightDetailView.render(graphics, config, state, this, fsId, panelW, panelH, bodyLx, bodyLy, animDt, dt, panelAlpha * fsAlpha, state.openDetailCardId != null && !modalBlocking);
            } else {
                renderBaseCardsRegion(graphics, clientLayout, searchMode, activeCategory, activeTab, clientPill, scissorLeft, scissorRight, scissorBottom, panelW, panelH, bodyLx, bodyLy, animDt, dt, panelAlpha, !modalBlocking);
            }
            NightRender.disableScissor(graphics);

            if (state.activeModal != null) {
                state.activeModal.render(graphics, this, panelW, panelH, lx, ly, animDt, panelAlpha * state.modalAnim);
            }

            state.tooltipAnim = NightRender.approachExp(state.tooltipAnim, state.tooltipRequestedThisFrame ? 1.0f : 0.0f, 16.0f, animDt);
            NightChrome.renderRipples(graphics, state, dt, panelAlpha);
            if (config.notifications() != null) {
                config.notifications().renderInsidePanel(graphics, panelW, panelH, panelAlpha);
            }
            NightChrome.renderTooltip(graphics, config, state, panelW, panelH, panelAlpha);
            NightChrome.renderToast(graphics, config, state, panelW, panelH, panelAlpha);
        } finally {
            pose.popMatrix();
        }
    }

    private void renderBaseCardsRegion(
        GuiGraphicsExtractor graphics,
        boolean clientLayout,
        boolean searchMode,
        NightCategory activeCategory,
        NightTab activeTab,
        int clientPill,
        int scissorLeft,
        int scissorRight,
        int scissorBottom,
        float panelW,
        float panelH,
        float lx,
        float ly,
        float animDt,
        float dt,
        float alpha,
        boolean interactive
    ) {
        if (searchMode) {
            NightCardsView.renderSearchResults(graphics, config, state, interactive ? this : null, panelW, panelH, lx, ly, animDt, alpha, interactive);
            return;
        }
        if (clientLayout) {
            NightRender.enableScissor(graphics, scissorLeft, 65, scissorRight, scissorBottom);
            NightCardsView.renderClientCategoryView(graphics, config, state, this, activeCategory, clientPill, panelW, panelH, lx, ly, animDt, dt, alpha, interactive);
            NightRender.disableScissor(graphics);
        } else {
            NightCardsView.renderActiveTab(graphics, config, state, this, activeTab, false, panelW, panelH, lx, ly, animDt, dt, alpha, interactive);
        }
    }

    private SmoothScroller activeViewScroller() {
        if (state.dashboardOpen) return state.dashboardScroller;
        if (state.openDetailCardId != null) return state.detailScroller;
        if (isSearchModeActive()) return state.searchScroller;
        return state.subtabScroller;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        float lx = toLocalX((float) mouseX);
        float ly = toLocalY((float) mouseY);

        if (state.activeModal != null) {
            return state.activeModal.onMouseScrolled(this, lx, ly, (float) scrollY);
        }

        float railRight = config.theme().layoutStyle() == NightLayoutStyle.CLIENT ? NightChrome.CLIENT_SIDEBAR_W : 48.0f;
        if (lx >= 0f && lx <= railRight && state.railScroller.maxScroll() > 1f) {
            state.railScroller.onWheel((float) (-scrollY * 24.0));
            return true;
        }

        for (NightScreenState.SliderHit sh : state.sliderHits) {
            if (sh.rect().contains(lx, ly)) {
                sh.control().stepBy(scrollY > 0 ? 1 : -1);
                if (config.onControlChange() != null) config.onControlChange().accept(sh.control());
                config.catalog().notifyControlChanged(sh.control());
                config.sounds().playSliderScrub(sh.control().normalized());
                triggerAutoSave();
                return true;
            }
        }

        for (NightScreenState.RangeSliderHit rh : state.rangeHits) {
            if (rh.rect().contains(lx, ly)) {
                int dir = scrollY > 0 ? 1 : -1;
                boolean stepHigh = rh.highValueRect().contains(lx, ly)
                    || (!rh.lowValueRect().contains(lx, ly) && Math.abs(lx - rh.highThumbX()) < Math.abs(lx - rh.lowThumbX()));
                if (stepHigh) {
                    rh.control().stepHighBy(dir);
                    config.sounds().playSliderScrub(rh.control().highNormalized());
                } else {
                    rh.control().stepLowBy(dir);
                    config.sounds().playSliderScrub(rh.control().lowNormalized());
                }
                if (config.onControlChange() != null) config.onControlChange().accept(rh.control());
                config.catalog().notifyControlChanged(rh.control());
                triggerAutoSave();
                return true;
            }
        }

        for (NightSection sec : activeCustomSections()) {
            if (sec.onMouseScrolled(this, lx, ly, (float) scrollY)) {
                return true;
            }
        }

        SmoothScroller scroller = activeViewScroller();
        if (scroller != null) {
            scroller.onWheel((float) (-scrollY * 28.0));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (state.closing) return true;
        int btn = event.button();
        float sx = (float) event.x();
        float sy = (float) event.y();
        float lx = toLocalX(sx);
        float ly = toLocalY(sy);

        if (state.activeModal != null) {
            return state.activeModal.onMouseClicked(this, lx, ly, btn);
        }

        if (state.listeningBindId != null || state.listeningStandaloneControl != null) {
            if (onRawMouseButtonForBind(btn)) {
                return true;
            }
            if (btn == InputConstants.MOUSE_BUTTON_RIGHT) {
                if (state.listeningStandaloneControl != null) {
                    NightControl.Keybind kb = state.listeningStandaloneControl;
                    kb.setStandalone(NightInputBind.NONE, kb.standaloneMode(), true);
                    state.listeningStandaloneControl = null;
                    showToast("Cleared " + kb.label() + " bind");
                } else if (config.keybinds() != null && state.listeningBindId != null) {
                    config.keybinds().setBind(state.listeningBindId, NightInputBind.NONE);
                    showToast("Cleared " + config.catalog().itemTitle(state.listeningBindId) + " bind");
                    state.listeningBindId = null;
                }
                config.sounds().playClick(0.92f);
                return true;
            }
            state.listeningBindId = null;
            state.listeningStandaloneControl = null;
            config.sounds().playClick(0.95f);
            return true;
        }

        if (btn == InputConstants.MOUSE_BUTTON_MIDDLE) {
            NightKeybindProvider provider = config.keybinds();
            if (provider != null) {
                for (int i = state.bindBadgeHitboxes.size() - 1; i >= 0; i--) {
                    NightScreenState.IdRect pair = state.bindBadgeHitboxes.get(i);
                    if (pair.rect().contains(lx, ly)) {
                        BindMode nextMode = provider.getBindMode(pair.id()).next();
                        provider.setBindMode(pair.id(), nextMode);
                        state.detailBindPressAnim = 1.0f;
                        showToast(config.catalog().itemTitle(pair.id()) + " mode: " + nextMode.label());
                        config.sounds().playTab(1.08f);
                        return true;
                    }
                }
            }
        }

        if (btn == InputConstants.MOUSE_BUTTON_RIGHT) {
            NightKeybindProvider provider = config.keybinds();
            if (provider != null) {
                for (int i = state.bindBadgeHitboxes.size() - 1; i >= 0; i--) {
                    NightScreenState.IdRect pair = state.bindBadgeHitboxes.get(i);
                    if (pair.rect().contains(lx, ly)) {
                        unfocusInlineInputs();
                        openModal(NightBindSettingsModal.forCardOrTarget(
                            config, state, pair.id(),
                            pair.rect().centerX(), pair.rect().y() + pair.rect().h()
                        ));
                        config.sounds().playClick(1.06f);
                        return true;
                    }
                }
            }
            for (NightScreenState.KeybindCtrlHit kh : state.keybindCtrlHits) {
                if (kh.control().allowModeSwitch() && kh.modePillRect().contains(lx, ly)) {
                    if (provider != null) {
                        BindMode prev = provider.getBindMode(kh.control().bindTargetId()).previous();
                        provider.setBindMode(kh.control().bindTargetId(), prev);
                        kh.control().notifyChanged(provider.getBind(kh.control().bindTargetId()), prev);
                    } else {
                        kh.control().setStandalone(kh.control().standaloneBind(), kh.control().standaloneMode().previous(), true);
                    }
                    config.sounds().playTab(0.96f);
                    triggerAutoSave();
                    return true;
                }
                if (kh.bindPillRect().contains(lx, ly)) {
                    unfocusInlineInputs();
                    openModal(NightBindSettingsModal.forControl(
                        config, state, kh.control(),
                        kh.bindPillRect().centerX(), kh.bindPillRect().y() + kh.bindPillRect().h()
                    ));
                    config.sounds().playClick(1.06f);
                    return true;
                }
            }
            for (NightScreenState.SelectHit selHit : state.selectHits) {
                if (selHit.rowRect().contains(lx, ly)) {
                    selHit.control().cycleBackward();
                    selHit.control().animPress = 1.0f;
                    if (config.onControlChange() != null) config.onControlChange().accept(selHit.control());
                    config.catalog().notifyControlChanged(selHit.control());
                    config.sounds().playTab(0.94f);
                    triggerAutoSave();
                    return true;
                }
            }
            for (NightScreenState.SliderHit sh : state.sliderHits) {
                if (sh.valueTextRect().contains(lx, ly) || (state.openDetailCardId != null && sh.rect().contains(lx, ly))) {
                    startSliderTyping(sh.control());
                    return true;
                }
            }
            for (NightScreenState.RangeSliderHit rh : state.rangeHits) {
                if (rh.lowValueRect().contains(lx, ly)) {
                    startRangeSliderTyping(rh.control(), false);
                    return true;
                }
                if (rh.highValueRect().contains(lx, ly)) {
                    startRangeSliderTyping(rh.control(), true);
                    return true;
                }
                if (state.openDetailCardId != null && rh.rect().contains(lx, ly)) {
                    boolean pickHigh = Math.abs(lx - rh.highThumbX()) < Math.abs(lx - rh.lowThumbX());
                    startRangeSliderTyping(rh.control(), pickHigh);
                    return true;
                }
            }
            for (int i = state.detailOpenHitboxes.size() - 1; i >= 0; i--) {
                NightScreenState.IdRect pair = state.detailOpenHitboxes.get(i);
                if (pair.rect().contains(lx, ly) && config.catalog().findCard(pair.id()) != null) {
                    openCardDetail(pair.id(), lx, ly);
                    return true;
                }
            }
            if (state.dashboardOpen) {
                state.dashboardOpen = false;
                recordHistory();
                config.sounds().playTab(0.94f);
                return true;
            }
            if (state.openDetailCardId != null) {
                state.openDetailCardId = null;
                unfocusInlineInputs();
                recordHistory();
                config.sounds().playTab(0.96f);
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (btn == InputConstants.MOUSE_BUTTON_4) {
            if (navigateBack()) return true;
        }
        if (btn == InputConstants.MOUSE_BUTTON_5) {
            if (navigateForward()) return true;
        }

        if (btn != InputConstants.MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(event, doubleClick);
        }

        if (state.navBackHitbox.contains(lx, ly)) {
            if (navigateBack()) {
                spawnRipple(lx, ly, 15f, config.theme().accentColor());
            }
            return true;
        }

        if (state.navForwardHitbox.contains(lx, ly)) {
            if (navigateForward()) {
                spawnRipple(lx, ly, 15f, config.theme().accentColor());
            }
            return true;
        }

        if (state.openDetailCardId != null && state.headerBreadcrumbHitbox.w() > 0f && state.headerBreadcrumbHitbox.contains(lx, ly)) {
            state.openDetailCardId = null;
            unfocusInlineInputs();
            recordHistory();
            spawnRipple(lx, ly, 16f, config.theme().accentColor());
            config.sounds().playTab(0.96f);
            return true;
        }

        if (config.resizableWindow() && state.resizeGripRect.contains(lx, ly)) {
            state.resizingWindow = true;
            state.resizeStartScreenX = sx;
            state.resizeStartScreenY = sy;
            state.resizeBaseWidth = panelWidth();
            state.resizeBaseHeight = panelHeight();
            config.sounds().playClick(1.04f);
            return true;
        }

        SmoothScroller activeScroller = activeViewScroller();
        if (activeScroller != null && activeScroller.hitTestScrollbar(lx, ly)) {
            state.activeDraggingScroller = activeScroller;
            activeScroller.setDragging(true);
            activeScroller.dragToLocalY(ly);
            config.sounds().playClick(1.05f);
            return true;
        }

        if (config.dashboard() != null && state.avatarHitbox.contains(lx, ly)) {
            state.dashboardOpen = !state.dashboardOpen;
            if (state.dashboardOpen) {
                state.openDetailCardId = null;
                state.dashboardScroller.reset();
                updateSearchFocus(false);
                unfocusInlineInputs();
                state.dashboardOpenTime = state.elapsedSeconds;
                config.sounds().playNotify();
            } else {
                config.sounds().playTab(0.95f);
            }
            recordHistory();
            spawnRipple(lx, ly, 22f, config.theme().accentColor());
            return true;
        }

        if (config.hudManager() != null && state.hudEditorHitbox.contains(lx, ly)) {
            config.sounds().playClick(1.08f);
            openHudEditor();
            return true;
        }

        if (config.searchEnabled()) {
            if (state.filterHitbox.contains(lx, ly)) {
                NightCatalog.SearchFilter nextFilter = config.navigationMemory().searchFilter().next();
                config.navigationMemory().setSearchFilter(nextFilter);
                state.searchScroller.reset();
                spawnRipple(lx, ly, 16f, config.theme().accentColor());
                config.sounds().playTab(1.08f);
                return true;
            }
            if (!state.searchQuery.isEmpty() && state.searchClearHitbox.contains(lx, ly)) {
                state.searchQuery = "";
                state.searchScroller.reset();
                state.contentCascadeProgress = 0.0f;
                config.sounds().playClick(1.05f);
                return true;
            }
            if (state.searchHitbox.contains(lx, ly)) {
                state.dashboardOpen = false;
                state.openDetailCardId = null;
                updateSearchFocus(true);
                config.sounds().playTab(1.08f);
                return true;
            } else if (state.searchFocused) {
                updateSearchFocus(false);
            }
        }

        if (state.powerHitbox.contains(lx, ly)) {
            spawnRipple(lx, ly, 18f, 0xFFFF8880);
            requestAnimatedClose();
            return true;
        }

        if (config.showSaveButton() && config.onSave() != null && state.saveHitbox.contains(lx, ly)) {
            config.onSave().run();
            NightSessionTracker.recordEvent("Saved configuration", "Settings written to disk", LucideIcon.SAVE);
            state.saveConfirmTimer = 1.4f;
            spawnRipple(lx, ly, 18f, config.theme().accentColor());
            showToast(config.saveToastMessage());
            config.sounds().playNotify();
            return true;
        }

        boolean onSidebarBrandDrag = config.theme().layoutStyle() == NightLayoutStyle.CLIENT
            && lx >= 0.0f && lx <= NightChrome.CLIENT_SIDEBAR_W && ly >= 0.0f && ly <= 38.0f;
        if (config.draggableWindow() && (state.headerDragRect.contains(lx, ly) || onSidebarBrandDrag)) {
            if (doubleClick) {
                config.navigationMemory().resetWindowGeometry();
                showToast("Window centred");
                config.sounds().playTab(1.0f);
                triggerAutoSave();
                return true;
            }
            state.draggingWindow = true;
            state.windowDragStartScreenX = sx;
            state.windowDragStartScreenY = sy;
            state.windowDragBaseOffsetX = config.navigationMemory().windowOffsetX();
            state.windowDragBaseOffsetY = config.navigationMemory().windowOffsetY();
            return true;
        }

        if (config.keybinds() != null) {
            for (int i = state.bindBadgeHitboxes.size() - 1; i >= 0; i--) {
                NightScreenState.IdRect pair = state.bindBadgeHitboxes.get(i);
                if (pair.rect().contains(lx, ly)) {
                    state.listeningBindId = pair.id();
                    state.listeningStandaloneControl = null;
                    spawnRipple(lx, ly, 18f, config.theme().accentColor());
                    showToast("Press a key or mouse button for " + config.catalog().itemTitle(pair.id()));
                    config.sounds().playClick(1.14f);
                    return true;
                }
            }
        }

        for (NightScreenState.CardRect pin : state.cardPinHitboxes) {
            if (pin.rect().contains(lx, ly)) {
                boolean next = !pin.card().isPinned();
                pin.card().setPinned(next);
                NightSessionTracker.recordEvent(
                    (next ? "Pinned " : "Unpinned ") + pin.card().title(),
                    next ? "Added to Pinned & Active" : "Removed from Pinned",
                    next ? LucideIcon.PIN_FILLED : LucideIcon.PIN
                );
                spawnRipple(lx, ly, 15f, next ? config.theme().accentColor() : 0xFFFFFFFF);
                showToast(next ? "Pinned " + pin.card().title() : "Unpinned " + pin.card().title());
                config.sounds().playClick(next ? 1.15f : 0.94f);
                triggerAutoSave();
                return true;
            }
        }

        for (NightScreenState.IndexedRect cr : state.categoryHitboxes) {
            if (cr.rect().contains(lx, ly)) {
                state.dashboardOpen = false;
                state.openDetailCardId = null;
                state.searchQuery = "";
                config.navigationMemory().setSearchFilter(NightCatalog.SearchFilter.ALL);
                unfocusInlineInputs();
                state.subtabScroller.reset();
                selectedCategoryIndex = cr.index();
                config.navigationMemory().setSelectedCategoryIndex(cr.index());
                NightCategory cat = currentVisibleCategory();
                int tCount = cat != null ? cat.visibleTabs().size() : 0;
                selectedTabIndex = config.navigationMemory().tabForCategory(cr.index(), tCount);
                state.contentCascadeProgress = 0.0f;
                recordHistory();
                config.sounds().playTab(1.02f);
                return true;
            }
        }

        for (NightScreenState.IndexedRect pr : state.clientPillHitboxes) {
            if (pr.rect().contains(lx, ly)) {
                state.dashboardOpen = false;
                state.openDetailCardId = null;
                state.searchQuery = "";
                config.navigationMemory().setSearchFilter(NightCatalog.SearchFilter.ALL);
                unfocusInlineInputs();
                state.subtabScroller.reset();
                config.navigationMemory().rememberClientPill(selectedCategoryIndex, pr.index());
                if (pr.index() >= 0) {
                    selectedTabIndex = pr.index();
                }
                state.clientPillPressAnim = 1.0f;
                state.contentCascadeProgress = 0.0f;
                recordHistory();
                config.sounds().playTab(1.10f);
                return true;
            }
        }

        for (NightScreenState.IndexedRect tr : state.subtabHitboxes) {
            if (tr.rect().contains(lx, ly)) {
                state.dashboardOpen = false;
                state.openDetailCardId = null;
                state.searchQuery = "";
                config.navigationMemory().setSearchFilter(NightCatalog.SearchFilter.ALL);
                unfocusInlineInputs();
                state.subtabScroller.reset();
                selectedTabIndex = tr.index();
                config.navigationMemory().rememberTab(selectedCategoryIndex, tr.index());
                state.contentCascadeProgress = 0.0f;
                recordHistory();
                config.sounds().playTab(1.10f);
                return true;
            }
        }

        if (state.dashboardOpen) {
            if (state.dashboardBackHitbox.contains(lx, ly)) {
                state.dashboardOpen = false;
                recordHistory();
                config.sounds().playTab(0.95f);
                return true;
            }
            if (!state.dashboardCoordsClipboard.isEmpty() && state.dashboardCoordsHitbox.contains(lx, ly)) {
                minecraft.keyboardHandler.setClipboard(state.dashboardCoordsClipboard);
                NightSessionTracker.recordEvent("Copied coordinates", state.dashboardCoordsClipboard, LucideIcon.COMPASS);
                spawnRipple(lx, ly, 20f, config.theme().accentColor());
                showToast("Copied " + state.dashboardCoordsClipboard);
                config.sounds().playNotify();
                return true;
            }
            for (NightScreenState.CardRect chip : state.dashboardCardChipHitboxes) {
                if (chip.rect().contains(lx, ly)) {
                    NightCard card = chip.card();
                    if (card.isToggleable()) {
                        boolean next = !card.isEnabled();
                        config.catalog().setEnabled(card.id(), next);
                        if (config.onCardToggle() != null) config.onCardToggle().accept(card, next);
                        spawnRipple(lx, ly, 18f, next ? config.theme().accentColor() : 0xFFFFFFFF);
                    } else if (card.onAction() != null && card.visibleControls().isEmpty() && card.choices().isEmpty() && card.customSection() == null) {
                        card.onAction().run();
                        spawnRipple(lx, ly, 18f, config.theme().accentColor());
                        showToast("Ran " + card.title());
                    } else {
                        openCardDetail(card.id(), lx, ly);
                    }
                    return true;
                }
            }
            for (NightScreenState.DashboardActionRect dar : state.dashboardActionHitboxes) {
                if (dar.rect().contains(lx, ly)) {
                    dar.action().onClick().onClick(this, lx, ly);
                    spawnRipple(lx, ly, 20f, dar.action().danger() ? config.theme().dangerColor() : config.theme().accentColor());
                    return true;
                }
            }
            return true;
        }

        if (state.openDetailCardId != null) {
            if (state.detailBackHitbox.contains(lx, ly)) {
                state.openDetailCardId = null;
                unfocusInlineInputs();
                recordHistory();
                config.sounds().playTab(0.96f);
                return true;
            }
            if (state.detailPinHitbox.w() > 0f && state.detailPinHitbox.contains(lx, ly)) {
                NightCard card = config.catalog().findCard(state.openDetailCardId);
                if (card != null) {
                    boolean next = !card.isPinned();
                    card.setPinned(next);
                    NightSessionTracker.recordEvent(
                        (next ? "Pinned " : "Unpinned ") + card.title(),
                        next ? "Added to Pinned & Active" : "Removed from Pinned",
                        next ? LucideIcon.PIN_FILLED : LucideIcon.PIN
                    );
                    spawnRipple(lx, ly, 15f, next ? config.theme().accentColor() : 0xFFFFFFFF);
                    showToast(next ? "Pinned " + card.title() : "Unpinned " + card.title());
                    config.sounds().playClick(next ? 1.15f : 0.94f);
                    triggerAutoSave();
                }
                return true;
            }
            if (state.detailMasterHitbox.contains(lx, ly)) {
                NightCard card = config.catalog().findCard(state.openDetailCardId);
                if (card != null) {
                    if (card.onAction() != null && !card.isToggleable()) {
                        card.onAction().run();
                        showToast("Ran " + card.title());
                    } else if (card.isToggleable()) {
                        boolean next = !card.isEnabled();
                        config.catalog().setEnabled(state.openDetailCardId, next);
                        if (config.onCardToggle() != null) config.onCardToggle().accept(card, next);
                        spawnRipple(lx, ly, 20f, next ? config.theme().accentColor() : 0xFFFFFFFF);
                    }
                }
                return true;
            }
            if (state.detailBindClearHitbox.w() > 0f && state.detailBindClearHitbox.contains(lx, ly) && config.keybinds() != null) {
                config.keybinds().setBind(state.openDetailCardId, NightInputBind.NONE);
                spawnRipple(lx, ly, 16f, config.theme().dangerColor());
                showToast("Cleared " + config.catalog().itemTitle(state.openDetailCardId) + " bind");
                config.sounds().playClick(0.92f);
                triggerAutoSave();
                return true;
            }
            for (NightScreenState.DetailBindModeRect bmr : state.detailBindModeHitboxes) {
                if (bmr.rect().contains(lx, ly) && config.keybinds() != null) {
                    config.keybinds().setBindMode(bmr.cardId(), bmr.mode());
                    state.detailBindPressAnim = 1.0f;
                    NightSessionTracker.recordEvent(config.catalog().itemTitle(bmr.cardId()) + " bind mode", "Set to " + bmr.mode().label(), LucideIcon.MOUSE);
                    spawnRipple(lx, ly, 16f, config.theme().accentColor());
                    showToast(config.catalog().itemTitle(bmr.cardId()) + " mode: " + bmr.mode().label());
                    config.sounds().playTab(1.08f);
                    triggerAutoSave();
                    return true;
                }
            }
            for (NightScreenState.DetailModeRect dmr : state.detailModeHitboxes) {
                if (dmr.rect().contains(lx, ly)) {
                    config.catalog().setChoice(dmr.cardId(), dmr.choiceIdx(), true);
                    state.detailChoicePressAnim = 1.0f;
                    NightCard c = config.catalog().findCard(dmr.cardId());
                    if (c != null && config.onChoiceChange() != null) {
                        config.onChoiceChange().accept(c, dmr.choiceIdx());
                    }
                    spawnRipple(lx, ly, 18f, 0xFFFFFFFF);
                    config.sounds().playTab(1.14f);
                    triggerAutoSave();
                    return true;
                }
            }
            if (handleControlInteractions(lx, ly, doubleClick)) return true;
            for (NightSection sec : activeCustomSections()) {
                if (sec.onMouseClicked(this, lx, ly, btn)) return true;
            }
            unfocusInlineInputs();
            return true;
        }

        for (NightSection sec : activeCustomSections()) {
            if (sec.onMouseClicked(this, lx, ly, btn)) return true;
        }

        for (NightScreenState.SearchHitRect shr : state.searchResultActions) {
            if (shr.rect().contains(lx, ly)) {
                NightCard card = shr.hit().card();
                if (shr.hit().matchedControl() != null) {
                    openCardDetailAndHighlight(card.id(), shr.hit().matchedControl().id(), lx, ly);
                } else if (card.isToggleable()) {
                    boolean next = !card.isEnabled();
                    config.catalog().setEnabled(card.id(), next);
                    if (config.onCardToggle() != null) config.onCardToggle().accept(card, next);
                    spawnRipple(lx, ly, 22f, next ? config.theme().accentColor() : 0xFFFFFFFF);
                } else {
                    openCardDetail(card.id(), lx, ly);
                }
                return true;
            }
        }

        for (NightScreenState.CardRect ctr : state.cardToggleHitboxes) {
            if (ctr.rect().contains(lx, ly)) {
                boolean next = !ctr.card().isEnabled();
                config.catalog().setEnabled(ctr.card().id(), next);
                if (config.onCardToggle() != null) config.onCardToggle().accept(ctr.card(), next);
                spawnRipple(lx, ly, 18f, next ? config.theme().accentColor() : 0xFFFFFFFF);
                return true;
            }
        }

        for (NightScreenState.CardRect iar : state.instantActionHitboxes) {
            if (iar.rect().contains(lx, ly)) {
                if (iar.card().onAction() != null) iar.card().onAction().run();
                spawnRipple(lx, ly, 20f, config.theme().accentColor());
                showToast("Ran " + iar.card().title());
                return true;
            }
        }

        for (NightScreenState.IdRect opt : state.openOptionsBtnHitboxes) {
            if (opt.rect().contains(lx, ly)) {
                openCardDetail(opt.id(), lx, ly);
                return true;
            }
        }

        for (NightScreenState.CardChoiceRect ccr : state.cardChoiceHitboxes) {
            if (ccr.rect().contains(lx, ly)) {
                config.catalog().setChoice(ccr.card().id(), ccr.choiceIdx(), true);
                ccr.card().choices().get(ccr.choiceIdx()).animPress = 1.0f;
                if (config.onChoiceChange() != null) config.onChoiceChange().accept(ccr.card(), ccr.choiceIdx());
                spawnRipple(ccr.rect().centerX(), ccr.rect().y() + 13f, 20f, 0xFFFFFFFF);
                config.sounds().playTab(1.14f);
                triggerAutoSave();
                return true;
            }
        }

        if (handleControlInteractions(lx, ly, doubleClick)) return true;

        for (NightScreenState.CardRect tur : state.clientTileUpperHitboxes) {
            if (tur.rect().contains(lx, ly)) {
                NightCard card = tur.card();
                boolean hasExtra = !card.visibleControls().isEmpty() || !card.choices().isEmpty() || card.customSection() != null;
                if (hasExtra) {
                    openCardDetail(card.id(), lx, ly);
                } else if (card.isToggleable()) {
                    boolean next = !card.isEnabled();
                    config.catalog().setEnabled(card.id(), next);
                    if (config.onCardToggle() != null) config.onCardToggle().accept(card, next);
                    spawnRipple(lx, ly, 20f, next ? config.theme().accentColor() : 0xFFFFFFFF);
                } else if (card.onAction() != null) {
                    card.onAction().run();
                    spawnRipple(lx, ly, 20f, config.theme().accentColor());
                    showToast("Ran " + card.title());
                }
                return true;
            }
        }

        for (NightScreenState.CardRect cbr : state.cardBodyHitboxes) {
            if (cbr.rect().contains(lx, ly) && ly <= cbr.rect().y() + 40.0f) {
                if (cbr.card().isToggleable()) {
                    boolean next = !cbr.card().isEnabled();
                    config.catalog().setEnabled(cbr.card().id(), next);
                    if (config.onCardToggle() != null) config.onCardToggle().accept(cbr.card(), next);
                    spawnRipple(lx, ly, 20f, next ? config.theme().accentColor() : 0xFFFFFFFF);
                } else {
                    openCardDetail(cbr.card().id(), lx, ly);
                }
                return true;
            }
        }

        unfocusInlineInputs();
        return super.mouseClicked(event, doubleClick);
    }

    private void startSliderTyping(NightControl.Slider slider) {
        if (state.editingRangeSlider != null) commitRangeSliderBuffer();
        state.focusedTextControl = null;
        state.editingSlider = slider;
        state.editingSliderBuffer = slider.decimals() <= 0
            ? String.valueOf(slider.getInt())
            : String.format(Locale.ROOT, "%." + slider.decimals() + "f", slider.get());
        syncTextInput();
        config.sounds().playClick(1.08f);
    }

    private void startRangeSliderTyping(NightControl.RangeSlider slider, boolean editHigh) {
        if (state.editingSlider != null) commitSliderBuffer();
        if (state.editingRangeSlider != null && (state.editingRangeSlider != slider || state.editingRangeHigh != editHigh)) {
            commitRangeSliderBuffer();
        }
        state.focusedTextControl = null;
        state.editingRangeSlider = slider;
        state.editingRangeHigh = editHigh;
        float current = editHigh ? slider.high() : slider.low();
        state.editingRangeBuffer = slider.decimals() <= 0
            ? String.valueOf(Math.round(current))
            : String.format(Locale.ROOT, "%." + slider.decimals() + "f", current);
        syncTextInput();
        config.sounds().playClick(1.08f);
    }

    private boolean handleControlInteractions(float lx, float ly, boolean doubleClick) {
        for (NightScreenState.TextHit th : state.textHits) {
            if (!th.control().get().isEmpty() && th.clearRect().contains(lx, ly)) {
                th.control().set("");
                if (config.onControlChange() != null) config.onControlChange().accept(th.control());
                config.catalog().notifyControlChanged(th.control());
                config.sounds().playClick(1.04f);
                triggerAutoSave();
                return true;
            }
            if (th.boxRect().contains(lx, ly)) {
                if (state.editingSlider != null) commitSliderBuffer();
                if (state.editingRangeSlider != null) commitRangeSliderBuffer();
                state.focusedTextControl = th.control();
                syncTextInput();
                config.sounds().playTab(1.08f);
                return true;
            }
        }

        if (state.focusedTextControl != null) {
            state.focusedTextControl = null;
            syncTextInput();
        }

        for (NightScreenState.ToggleHit th : state.toggleHits) {
            if (th.rect().contains(lx, ly)) {
                if (state.editingSlider != null) commitSliderBuffer();
                if (state.editingRangeSlider != null) commitRangeSliderBuffer();
                boolean next = !th.control().get();
                th.control().set(next);
                th.control().animPress = 1.0f;
                if (config.onControlChange() != null) config.onControlChange().accept(th.control());
                config.catalog().notifyControlChanged(th.control());
                spawnRipple(lx, ly, 20f, next ? config.theme().accentColor() : 0xFFFFFFFF);
                config.sounds().playClick(next ? 1.14f : 0.92f);
                triggerAutoSave();
                return true;
            }
        }

        for (NightScreenState.SliderHit sh : state.sliderHits) {
            if (sh.valueTextRect().contains(lx, ly) || (doubleClick && sh.rect().contains(lx, ly))) {
                startSliderTyping(sh.control());
                return true;
            }
            if (sh.rect().contains(lx, ly)) {
                if (state.editingSlider != null && state.editingSlider != sh.control()) {
                    commitSliderBuffer();
                }
                if (state.editingRangeSlider != null) commitRangeSliderBuffer();
                state.editingSlider = null;
                syncTextInput();
                state.activeDraggingSlider = sh.control();
                state.activeSliderTrackX = sh.trackX();
                state.activeSliderTrackW = sh.trackW();
                float norm = Math.clamp((lx - state.activeSliderTrackX) / state.activeSliderTrackW, 0.0f, 1.0f);
                sh.control().setFromNormalized(norm);
                if (config.onControlChange() != null) config.onControlChange().accept(sh.control());
                config.catalog().notifyControlChanged(sh.control());
                config.sounds().playTab(0.95f + norm * 0.25f);
                return true;
            }
        }

        for (NightScreenState.RangeSliderHit rh : state.rangeHits) {
            if (rh.lowValueRect().contains(lx, ly)) {
                startRangeSliderTyping(rh.control(), false);
                return true;
            }
            if (rh.highValueRect().contains(lx, ly)) {
                startRangeSliderTyping(rh.control(), true);
                return true;
            }
            if (doubleClick && rh.rect().contains(lx, ly)) {
                boolean pickHigh = Math.abs(lx - rh.highThumbX()) < Math.abs(lx - rh.lowThumbX());
                startRangeSliderTyping(rh.control(), pickHigh);
                return true;
            }
            if (rh.rect().contains(lx, ly)) {
                if (state.editingSlider != null) commitSliderBuffer();
                if (state.editingRangeSlider != null) commitRangeSliderBuffer();
                syncTextInput();

                NightControl.RangeSlider rs = rh.control();
                state.activeDraggingRange = rs;
                state.activeRangeTrackX = rh.trackX();
                state.activeRangeTrackW = rh.trackW();

                float distLow = Math.abs(lx - rh.lowThumbX());
                float distHigh = Math.abs(lx - rh.highThumbX());
                boolean pickHigh = distHigh < distLow || (Math.abs(distHigh - distLow) < 0.25f && lx >= rh.highThumbX());
                state.rangeDragAnchorValue = pickHigh ? rs.low() : rs.high();

                float chosenThumbX = pickHigh ? rh.highThumbX() : rh.lowThumbX();
                if (Math.abs(lx - chosenThumbX) > 6.5f) {
                    float norm = Math.clamp((lx - rh.trackX()) / rh.trackW(), 0.0f, 1.0f);
                    float clickedVal = rs.valueFromNormalized(norm);
                    rs.setRange(Math.min(clickedVal, state.rangeDragAnchorValue), Math.max(clickedVal, state.rangeDragAnchorValue), true);
                    if (config.onControlChange() != null) config.onControlChange().accept(rs);
                    config.catalog().notifyControlChanged(rs);
                }
                config.sounds().playTab(1.02f);
                return true;
            }
        }

        for (NightScreenState.SelectHit selHit : state.selectHits) {
            if (selHit.rowRect().contains(lx, ly)) {
                if (state.editingSlider != null) commitSliderBuffer();
                if (state.editingRangeSlider != null) commitRangeSliderBuffer();
                boolean backward = false;
                for (NightScreenState.IndexedRect ir : selHit.pillRects()) {
                    if (ir.index() < 0 && ir.rect().contains(lx, ly)) {
                        backward = true;
                        break;
                    }
                }
                if (backward) {
                    selHit.control().cycleBackward();
                } else {
                    selHit.control().cycleForward();
                }
                selHit.control().animPress = 1.0f;
                if (config.onControlChange() != null) config.onControlChange().accept(selHit.control());
                config.catalog().notifyControlChanged(selHit.control());
                spawnRipple(lx, selHit.rowRect().centerY(), 18f, config.theme().accentColor());
                config.sounds().playTab(backward ? 0.94f : 1.12f);
                triggerAutoSave();
                return true;
            }
        }

        for (NightScreenState.ColorHit ch : state.colorHits) {
            if (ch.swatchRect().contains(lx, ly)) {
                if (state.editingSlider != null) commitSliderBuffer();
                if (state.editingRangeSlider != null) commitRangeSliderBuffer();
                openModal(new NightColorPickerModal(ch.control(), ch.swatchRect().centerX(), ch.swatchRect().y() + ch.swatchRect().h()));
                config.sounds().playClick(1.10f);
                return true;
            }
        }

        for (NightScreenState.KeybindCtrlHit kh : state.keybindCtrlHits) {
            if (kh.control().allowModeSwitch() && kh.modePillRect().contains(lx, ly)) {
                NightKeybindProvider provider = config.keybinds();
                if (provider != null) {
                    BindMode next = provider.getBindMode(kh.control().bindTargetId()).next();
                    provider.setBindMode(kh.control().bindTargetId(), next);
                    kh.control().notifyChanged(provider.getBind(kh.control().bindTargetId()), next);
                } else {
                    kh.control().setStandalone(kh.control().standaloneBind(), kh.control().standaloneMode().next(), true);
                }
                config.sounds().playTab(1.08f);
                triggerAutoSave();
                return true;
            }
            if (kh.bindPillRect().contains(lx, ly)) {
                if (config.keybinds() != null) {
                    state.listeningBindId = kh.control().bindTargetId();
                    state.listeningStandaloneControl = null;
                } else {
                    state.listeningStandaloneControl = kh.control();
                    state.listeningBindId = null;
                }
                spawnRipple(lx, ly, 18f, config.theme().accentColor());
                showToast("Press a key or mouse button for " + kh.control().label());
                config.sounds().playClick(1.14f);
                return true;
            }
        }

        for (NightScreenState.ActionHit ah : state.actionHits) {
            if (ah.buttonRect().contains(lx, ly)) {
                if (state.editingSlider != null) commitSliderBuffer();
                if (state.editingRangeSlider != null) commitRangeSliderBuffer();
                NightControl.Action ac = ah.control();
                if (ac.isConfirmRequired() && ac.confirmTimer <= 0.0f) {
                    ac.confirmTimer = 2.4f;
                    config.sounds().playClick(0.95f);
                    return true;
                }
                ac.confirmTimer = 0.0f;
                ac.animPress = 1.0f;
                if (ac.onTrigger() != null) ac.onTrigger().run();
                spawnRipple(ah.buttonRect().centerX(), ah.buttonRect().centerY(), 22f, config.theme().accentColor());
                if (!ac.toastMessage().isEmpty()) {
                    showToast(ac.toastMessage());
                }
                config.sounds().playClick(1.12f);
                return true;
            }
        }

        for (NightScreenState.CustomCtrlHit cch : state.customCtrlHits) {
            if (cch.rect().contains(lx, ly) && cch.control().clickHandler() != null) {
                NightControl.Custom c = cch.control();
                if (c.clickHandler().onClick(this, lx, ly, cch.rect().x(), cch.rect().y(), cch.rect().w(), cch.rect().h(), InputConstants.MOUSE_BUTTON_LEFT)) {
                    return true;
                }
            }
        }

        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        float sx = (float) event.x();
        float sy = (float) event.y();
        float lx = toLocalX(sx);
        float ly = toLocalY(sy);

        if (state.activeModal != null) {
            return state.activeModal.onMouseDragged(this, lx, ly, event.button());
        }

        if (state.draggingWindow) {
            config.navigationMemory().setWindowOffsetX(state.windowDragBaseOffsetX + (sx - state.windowDragStartScreenX));
            config.navigationMemory().setWindowOffsetY(state.windowDragBaseOffsetY + (sy - state.windowDragStartScreenY));
            return true;
        }

        if (state.resizingWindow) {
            float scale = Math.max(0.2f, currentRenderScale);
            float dw = (sx - state.resizeStartScreenX) / scale;
            float dh = (sy - state.resizeStartScreenY) / scale;
            config.navigationMemory().setCustomPanelWidth(Math.clamp(state.resizeBaseWidth + dw, config.minPanelWidth(), config.maxPanelWidth()));
            config.navigationMemory().setCustomPanelHeight(Math.clamp(state.resizeBaseHeight + dh, config.minPanelHeight(), config.maxPanelHeight()));
            return true;
        }

        if (state.activeDraggingScroller != null) {
            state.activeDraggingScroller.dragToLocalY(ly);
            return true;
        }

        if (state.activeDraggingSlider != null) {
            float norm = Math.clamp((lx - state.activeSliderTrackX) / state.activeSliderTrackW, 0.0f, 1.0f);
            state.activeDraggingSlider.setFromNormalized(norm);
            if (config.onControlChange() != null) config.onControlChange().accept(state.activeDraggingSlider);
            config.catalog().notifyControlChanged(state.activeDraggingSlider);
            config.sounds().playSliderScrub(norm);
            return true;
        }

        if (state.activeDraggingRange != null) {
            float norm = Math.clamp((lx - state.activeRangeTrackX) / state.activeRangeTrackW, 0.0f, 1.0f);
            float dragVal = state.activeDraggingRange.valueFromNormalized(norm);
            float anchor = state.rangeDragAnchorValue;
            state.activeDraggingRange.setRange(Math.min(dragVal, anchor), Math.max(dragVal, anchor), true);
            if (config.onControlChange() != null) config.onControlChange().accept(state.activeDraggingRange);
            config.catalog().notifyControlChanged(state.activeDraggingRange);
            config.sounds().playSliderScrub(norm);
            return true;
        }

        for (NightSection sec : activeCustomSections()) {
            if (sec.onMouseDragged(this, lx, ly, event.button())) return true;
        }

        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        float lx = toLocalX((float) event.x());
        float ly = toLocalY((float) event.y());

        if (state.activeModal != null) {
            return state.activeModal.onMouseReleased(this, lx, ly, event.button());
        }
        if (state.draggingWindow) {
            state.draggingWindow = false;
            triggerAutoSave();
            return true;
        }
        if (state.resizingWindow) {
            state.resizingWindow = false;
            triggerAutoSave();
            return true;
        }
        if (state.activeDraggingScroller != null) {
            state.activeDraggingScroller.setDragging(false);
            state.activeDraggingScroller = null;
            return true;
        }
        if (state.activeDraggingSlider != null) {
            state.activeDraggingSlider = null;
            triggerAutoSave();
            return true;
        }
        if (state.activeDraggingRange != null) {
            state.activeDraggingRange = null;
            triggerAutoSave();
            return true;
        }
        for (NightSection sec : activeCustomSections()) {
            if (sec.onMouseReleased(this, lx, ly, event.button())) return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();

        if (state.listeningBindId != null || state.listeningStandaloneControl != null) {
            return onRawKeyForBind(key, event.modifiers());
        }

        if (state.activeModal != null) {
            return state.activeModal.onKeyPressed(this, event);
        }

        if (state.editingSlider != null) {
            if (key == InputConstants.KEY_ESCAPE) {
                state.editingSlider = null;
                state.editingSliderBuffer = "";
                syncTextInput();
                config.sounds().playTab(0.95f);
                return true;
            }
            if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
                commitSliderBuffer();
                syncTextInput();
                config.sounds().playClick(1.08f);
                return true;
            }
            if (key == InputConstants.KEY_BACKSPACE) {
                if (!state.editingSliderBuffer.isEmpty()) {
                    state.editingSliderBuffer = (event.modifiers() & InputConstants.MOD_CONTROL) != 0
                        ? ""
                        : state.editingSliderBuffer.substring(0, state.editingSliderBuffer.length() - 1);
                    config.sounds().playTypeKey();
                }
                return true;
            }
            return true;
        }

        if (state.editingRangeSlider != null) {
            if (key == InputConstants.KEY_ESCAPE) {
                state.editingRangeSlider = null;
                state.editingRangeBuffer = "";
                syncTextInput();
                config.sounds().playTab(0.95f);
                return true;
            }
            if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
                commitRangeSliderBuffer();
                syncTextInput();
                config.sounds().playClick(1.08f);
                return true;
            }
            if (key == InputConstants.KEY_BACKSPACE) {
                if (!state.editingRangeBuffer.isEmpty()) {
                    state.editingRangeBuffer = (event.modifiers() & InputConstants.MOD_CONTROL) != 0
                        ? ""
                        : state.editingRangeBuffer.substring(0, state.editingRangeBuffer.length() - 1);
                    config.sounds().playTypeKey();
                }
                return true;
            }
            return true;
        }

        if (state.focusedTextControl != null) {
            NightControl.Text txt = state.focusedTextControl;
            if (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
                state.focusedTextControl = null;
                syncTextInput();
                triggerAutoSave();
                config.sounds().playClick(1.06f);
                return true;
            }
            if (key == InputConstants.KEY_BACKSPACE) {
                String cur = txt.get();
                if (!cur.isEmpty()) {
                    txt.set((event.modifiers() & InputConstants.MOD_CONTROL) != 0 ? "" : cur.substring(0, cur.length() - 1));
                    txt.keyPulse = 1.0f;
                    if (config.onControlChange() != null) config.onControlChange().accept(txt);
                    config.catalog().notifyControlChanged(txt);
                    config.sounds().playTypeKey();
                }
                return true;
            }
            if (key == InputConstants.KEY_DELETE) {
                txt.set("");
                txt.keyPulse = 1.0f;
                if (config.onControlChange() != null) config.onControlChange().accept(txt);
                config.catalog().notifyControlChanged(txt);
                config.sounds().playTypeKey();
                return true;
            }
            if (key == InputConstants.KEY_V && (event.modifiers() & InputConstants.MOD_CONTROL) != 0) {
                String clip = minecraft.keyboardHandler.getClipboard();
                if (clip != null && !clip.isEmpty()) {
                    StringBuilder filtered = new StringBuilder(txt.get());
                    for (int i = 0; i < clip.length() && filtered.length() < txt.maxLength(); i++) {
                        char c = clip.charAt(i);
                        if (txt.acceptsChar(c)) filtered.append(c);
                    }
                    txt.set(filtered.toString());
                    txt.keyPulse = 1.0f;
                    if (config.onControlChange() != null) config.onControlChange().accept(txt);
                    config.catalog().notifyControlChanged(txt);
                    config.sounds().playTypeKey();
                }
                return true;
            }
            if (key == InputConstants.KEY_C && (event.modifiers() & InputConstants.MOD_CONTROL) != 0 && !txt.isPassword()) {
                minecraft.keyboardHandler.setClipboard(txt.get());
                showToast("Copied text");
                return true;
            }
            return true;
        }

        if (key == InputConstants.KEY_ESCAPE) {
            if (hasCustomSectionTextFocus()) {
                clearAllCustomSectionFocus();
                syncTextInput();
                config.sounds().playTab(0.96f);
                return true;
            }
            if (state.dashboardOpen) {
                state.dashboardOpen = false;
                recordHistory();
                config.sounds().playTab(0.95f);
                return true;
            }
            if (state.openDetailCardId != null) {
                state.openDetailCardId = null;
                unfocusInlineInputs();
                recordHistory();
                config.sounds().playTab(0.96f);
                return true;
            }
            if (config.smartEscape().getAsBoolean() && (state.searchFocused || isSearchModeActive())) {
                state.searchQuery = "";
                config.navigationMemory().setSearchFilter(NightCatalog.SearchFilter.ALL);
                state.searchScroller.reset();
                state.contentCascadeProgress = 0.0f;
                updateSearchFocus(false);
                config.sounds().playTab(0.96f);
                return true;
            }
            requestAnimatedClose();
            return true;
        }

        for (NightSection sec : activeCustomSections()) {
            if (sec.onKeyPressed(this, event)) return true;
        }

        if (config.searchEnabled() && key == InputConstants.KEY_F && (event.modifiers() & InputConstants.MOD_CONTROL) != 0) {
            state.dashboardOpen = false;
            state.openDetailCardId = null;
            updateSearchFocus(true);
            config.sounds().playTab(1.1f);
            return true;
        }

        if (state.searchFocused) {
            if (key == InputConstants.KEY_BACKSPACE) {
                if (!state.searchQuery.isEmpty()) {
                    state.searchQuery = (event.modifiers() & InputConstants.MOD_CONTROL) != 0
                        ? ""
                        : state.searchQuery.substring(0, state.searchQuery.length() - 1);
                    state.searchScroller.reset();
                    state.searchKeyPulse = 1.0f;
                    config.sounds().playTypeKey();
                    if (state.searchQuery.isEmpty()) state.contentCascadeProgress = 0.0f;
                }
                return true;
            }
            if (key == InputConstants.KEY_DELETE) {
                state.searchQuery = "";
                state.searchScroller.reset();
                state.searchKeyPulse = 1.0f;
                state.contentCascadeProgress = 0.0f;
                config.sounds().playTypeKey();
                return true;
            }
            if (key == InputConstants.KEY_RETURN) {
                updateSearchFocus(false);
                config.sounds().playClick(1.06f);
                return true;
            }
            return true;
        }

        SmoothScroller activeScroll = activeViewScroller();
        if (activeScroll != null && (key == InputConstants.KEY_DOWN || key == InputConstants.KEY_UP || key == InputConstants.KEY_PAGEDOWN || key == InputConstants.KEY_PAGEUP)) {
            float step = switch (key) {
                case InputConstants.KEY_DOWN -> 44.0f;
                case InputConstants.KEY_UP -> -44.0f;
                case InputConstants.KEY_PAGEDOWN -> 140.0f;
                default -> -140.0f;
            };
            activeScroll.onWheel(step);
            return true;
        }

        if (config.onUnhandledKeyPressed() != null && config.onUnhandledKeyPressed().test(event, this)) {
            return true;
        }

        if (config.isToggleCloseKey().test(event)) {
            requestAnimatedClose();
            return true;
        }

        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (state.listeningBindId != null || state.listeningStandaloneControl != null) {
            return true;
        }
        int cp = event.codepoint();
        if (cp < 32 || cp == 127) {
            return false;
        }
        if (state.activeModal != null) {
            return state.activeModal.onCharTyped(this, event);
        }

        String ch = event.codepointAsString();
        if (ch.isEmpty()) return false;
        char c = ch.charAt(0);

        if (state.editingSlider != null) {
            boolean ok = (c >= '0' && c <= '9')
                || (c == '-' && state.editingSliderBuffer.isEmpty())
                || (c == '.' && state.editingSliderBuffer.indexOf('.') < 0);
            if (ok && state.editingSliderBuffer.length() < 12) {
                state.editingSliderBuffer += c;
                config.sounds().playTypeKey();
                return true;
            }
            return false;
        }

        if (state.editingRangeSlider != null) {
            boolean ok = (c >= '0' && c <= '9')
                || (c == '-' && state.editingRangeBuffer.isEmpty())
                || (c == '.' && state.editingRangeBuffer.indexOf('.') < 0);
            if (ok && state.editingRangeBuffer.length() < 12) {
                state.editingRangeBuffer += c;
                config.sounds().playTypeKey();
                return true;
            }
            return false;
        }

        if (state.focusedTextControl != null) {
            NightControl.Text txt = state.focusedTextControl;
            if (txt.acceptsChar(c) && txt.get().length() < txt.maxLength()) {
                txt.set(txt.get() + c);
                txt.keyPulse = 1.0f;
                if (config.onControlChange() != null) config.onControlChange().accept(txt);
                config.catalog().notifyControlChanged(txt);
                config.sounds().playTypeKey();
                return true;
            }
            return false;
        }

        for (NightSection sec : activeCustomSections()) {
            if (sec.onCharTyped(this, event)) return true;
        }

        if (!state.searchFocused) {
            return super.charTyped(event);
        }
        if ("`".equals(ch) && state.searchQuery.isEmpty()) {
            return true;
        }
        if (state.searchQuery.length() < 36) {
            state.dashboardOpen = false;
            state.openDetailCardId = null;
            state.searchQuery += ch;
            state.searchScroller.reset();
            state.searchKeyPulse = 1.0f;
            config.sounds().playTypeKey();
            return true;
        }
        return false;
    }

    private float toLocalX(float screenX) {
        float scale = Math.max(0.01f, currentRenderScale);
        return (screenX - currentCenterX) / scale + panelWidth() * 0.5f;
    }

    private float toLocalY(float screenY) {
        float scale = Math.max(0.01f, currentRenderScale);
        return (screenY - currentCenterY) / scale + panelHeight() * 0.5f;
    }
}

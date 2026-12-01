// src/main/java/dev/nightlib/screen/NightScreenState.java
package dev.nightlib.screen;

import dev.nightlib.bind.BindMode;
import dev.nightlib.model.NightCard;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.model.NightControl;
import dev.nightlib.model.NightDashboardProvider;
import dev.nightlib.model.NightHitRect;
import dev.nightlib.model.NightModal;
import dev.nightlib.render.SmoothScroller;
import dev.nightlib.theme.NightLayoutStyle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class NightScreenState {
    static final class Ripple {
        final float x;
        final float y;
        final float maxRadius;
        final int color;
        float progress;

        Ripple(float x, float y, float maxRadius, int color) {
            this.x = x;
            this.y = y;
            this.maxRadius = maxRadius;
            this.color = color;
        }
    }

    record NavEntry(int categoryIdx, int tabIdx, int clientPill, String detailCardId, boolean dashboardOpen) {}

    record IndexedRect(int index, NightHitRect rect) {}
    record IdRect(String id, NightHitRect rect) {}
    record CardRect(NightCard card, NightHitRect rect) {}
    record CardChoiceRect(NightCard card, int choiceIdx, NightHitRect rect) {}
    record DetailModeRect(String cardId, int choiceIdx, NightHitRect rect) {}
    record DetailBindModeRect(String cardId, BindMode mode, NightHitRect rect) {}
    record DashboardActionRect(NightDashboardProvider.DashboardAction action, NightHitRect rect) {}
    record SearchHitRect(NightCatalog.SearchHit hit, NightHitRect rect) {}

    record ToggleHit(NightControl.Toggle control, NightHitRect rect) {}
    record SliderHit(NightControl.Slider control, NightHitRect rect, NightHitRect valueTextRect, float trackX, float trackW) {}
    record RangeSliderHit(
        NightControl.RangeSlider control,
        NightHitRect rect,
        NightHitRect lowValueRect,
        NightHitRect highValueRect,
        float trackX,
        float trackW,
        float lowThumbX,
        float highThumbX
    ) {}
    record SelectHit(NightControl.Select control, NightHitRect rowRect, List<IndexedRect> pillRects) {}
    record TextHit(NightControl.Text control, NightHitRect boxRect, NightHitRect clearRect) {}
    record ColorHit(NightControl.ColorPicker control, NightHitRect swatchRect) {}
    record KeybindCtrlHit(NightControl.Keybind control, NightHitRect bindPillRect, NightHitRect modePillRect) {}
    record ActionHit(NightControl.Action control, NightHitRect buttonRect) {}
    record CustomCtrlHit(NightControl.Custom control, NightHitRect rect) {}

    float elapsedSeconds;
    float openProgress;
    boolean closing;
    float contentCascadeProgress;
    boolean playedOpenSound;
    NightLayoutStyle lastRenderedLayout;

    final List<NavEntry> navHistory = new ArrayList<>();
    int navHistoryPos = -1;
    float navBackHover;
    float navForwardHover;

    boolean draggingWindow;
    float windowDragStartScreenX;
    float windowDragStartScreenY;
    float windowDragBaseOffsetX;
    float windowDragBaseOffsetY;

    boolean resizingWindow;
    float resizeStartScreenX;
    float resizeStartScreenY;
    float resizeBaseWidth;
    float resizeBaseHeight;
    float resizeGripHover;

    String openDetailCardId;
    String renderedDetailCardId;
    String pendingScrollToControlId;
    float detailProgress;
    float detailBackHover;
    float detailPinHover;
    float detailMasterToggleAnim;
    float detailMasterHover;
    float detailOpenTime;
    float headerBreadcrumbHover;

    boolean dashboardOpen;
    float dashboardProgress;
    float dashboardOpenTime;
    float dashboardBackHover;
    float dashboardCoordsHover;
    final Map<Integer, Float> dashboardBtnHovers = new HashMap<>();

    final SmoothScroller railScroller = new SmoothScroller();
    final SmoothScroller subtabScroller = new SmoothScroller();
    final SmoothScroller detailScroller = new SmoothScroller();
    final SmoothScroller searchScroller = new SmoothScroller();
    final SmoothScroller dashboardScroller = new SmoothScroller();
    SmoothScroller activeDraggingScroller;

    float railIndicatorY = -1.0f;
    float subtabUnderlineX = -1.0f;
    float subtabUnderlineW = 40.0f;

    String clientPillIndicatorCatId = "";
    float clientPillIndicatorX = -1.0f;
    float clientPillIndicatorW = -1.0f;
    float clientPillPressAnim;

    String detailBindIndicatorCardId = "";
    float detailBindIndicatorX = -1.0f;
    float detailBindIndicatorW = -1.0f;
    float detailBindPressAnim;

    String detailChoiceIndicatorCardId = "";
    float detailChoiceIndicatorX = -1.0f;
    float detailChoiceIndicatorW = -1.0f;
    float detailChoicePressAnim;

    float powerHover;
    float saveHover;
    float saveConfirmTimer;
    float hudEditorHover;
    float filterHover;
    float avatarHover;

    boolean searchFocused;
    float searchFocusAnim;
    float searchHover;
    String searchQuery = "";
    float searchClearHover;
    float searchCaretX = -1.0f;
    float searchKeyPulse;

    String listeningBindId;
    NightControl.Keybind listeningStandaloneControl;

    NightControl.Slider activeDraggingSlider;
    float activeSliderTrackX;
    float activeSliderTrackW = 1.0f;

    NightControl.Slider editingSlider;
    String editingSliderBuffer = "";

    NightControl.RangeSlider activeDraggingRange;
    float rangeDragAnchorValue;
    float activeRangeTrackX;
    float activeRangeTrackW = 1.0f;

    NightControl.RangeSlider editingRangeSlider;
    boolean editingRangeHigh;
    String editingRangeBuffer = "";

    NightControl.Text focusedTextControl;

    NightModal activeModal;
    float modalAnim;

    String tooltipTitle = "";
    String tooltipBody = "";
    float tooltipAnchorX;
    float tooltipAnchorY;
    boolean tooltipRequestedThisFrame;
    float tooltipAnim;

    String toastText = "";
    float toastTimer;
    float toastAnim;
    float toastCreatedSec;

    final List<Ripple> ripples = new ArrayList<>();

    NightHitRect headerDragRect = NightHitRect.EMPTY;
    NightHitRect headerBreadcrumbHitbox = NightHitRect.EMPTY;
    NightHitRect resizeGripRect = NightHitRect.EMPTY;
    NightHitRect navBackHitbox = NightHitRect.EMPTY;
    NightHitRect navForwardHitbox = NightHitRect.EMPTY;
    final List<IndexedRect> categoryHitboxes = new ArrayList<>();
    final List<IndexedRect> subtabHitboxes = new ArrayList<>();
    final List<IndexedRect> clientPillHitboxes = new ArrayList<>();
    NightHitRect powerHitbox = NightHitRect.EMPTY;
    NightHitRect searchHitbox = NightHitRect.EMPTY;
    NightHitRect searchClearHitbox = NightHitRect.EMPTY;
    NightHitRect filterHitbox = NightHitRect.EMPTY;
    NightHitRect hudEditorHitbox = NightHitRect.EMPTY;
    NightHitRect saveHitbox = NightHitRect.EMPTY;
    NightHitRect avatarHitbox = NightHitRect.EMPTY;

    NightHitRect dashboardBackHitbox = NightHitRect.EMPTY;
    NightHitRect dashboardCoordsHitbox = NightHitRect.EMPTY;
    String dashboardCoordsClipboard = "";
    final List<CardRect> dashboardCardChipHitboxes = new ArrayList<>();
    final List<DashboardActionRect> dashboardActionHitboxes = new ArrayList<>();

    NightHitRect detailBackHitbox = NightHitRect.EMPTY;
    NightHitRect detailPinHitbox = NightHitRect.EMPTY;
    NightHitRect detailMasterHitbox = NightHitRect.EMPTY;
    NightHitRect detailBindClearHitbox = NightHitRect.EMPTY;
    final List<DetailBindModeRect> detailBindModeHitboxes = new ArrayList<>();
    final List<DetailModeRect> detailModeHitboxes = new ArrayList<>();

    final List<SearchHitRect> searchResultActions = new ArrayList<>();
    final List<IdRect> bindBadgeHitboxes = new ArrayList<>();
    final List<CardRect> cardPinHitboxes = new ArrayList<>();
    final List<IdRect> detailOpenHitboxes = new ArrayList<>();
    final List<IdRect> openOptionsBtnHitboxes = new ArrayList<>();
    final List<CardRect> instantActionHitboxes = new ArrayList<>();
    final List<CardRect> cardBodyHitboxes = new ArrayList<>();
    final List<CardRect> clientTileUpperHitboxes = new ArrayList<>();
    final List<CardRect> cardToggleHitboxes = new ArrayList<>();
    final List<CardChoiceRect> cardChoiceHitboxes = new ArrayList<>();

    final List<ToggleHit> toggleHits = new ArrayList<>();
    final List<SliderHit> sliderHits = new ArrayList<>();
    final List<RangeSliderHit> rangeHits = new ArrayList<>();
    final List<SelectHit> selectHits = new ArrayList<>();
    final List<TextHit> textHits = new ArrayList<>();
    final List<ColorHit> colorHits = new ArrayList<>();
    final List<KeybindCtrlHit> keybindCtrlHits = new ArrayList<>();
    final List<ActionHit> actionHits = new ArrayList<>();
    final List<CustomCtrlHit> customCtrlHits = new ArrayList<>();

    void pushHistory(NavEntry entry) {
        if (navHistoryPos >= 0 && navHistoryPos < navHistory.size()) {
            NavEntry cur = navHistory.get(navHistoryPos);
            if (Objects.equals(cur, entry)) {
                return;
            }
        }
        while (navHistory.size() > navHistoryPos + 1) {
            navHistory.remove(navHistory.size() - 1);
        }
        navHistory.add(entry);
        if (navHistory.size() > 32) {
            navHistory.remove(0);
        }
        navHistoryPos = navHistory.size() - 1;
    }

    boolean canGoBack() {
        return navHistoryPos > 0 || openDetailCardId != null || dashboardOpen;
    }

    boolean canGoForward() {
        return navHistoryPos >= 0 && navHistoryPos + 1 < navHistory.size();
    }

    void clearHitboxes() {
        headerDragRect = NightHitRect.EMPTY;
        headerBreadcrumbHitbox = NightHitRect.EMPTY;
        resizeGripRect = NightHitRect.EMPTY;
        navBackHitbox = NightHitRect.EMPTY;
        navForwardHitbox = NightHitRect.EMPTY;
        categoryHitboxes.clear();
        subtabHitboxes.clear();
        clientPillHitboxes.clear();
        powerHitbox = NightHitRect.EMPTY;
        searchHitbox = NightHitRect.EMPTY;
        searchClearHitbox = NightHitRect.EMPTY;
        filterHitbox = NightHitRect.EMPTY;
        hudEditorHitbox = NightHitRect.EMPTY;
        saveHitbox = NightHitRect.EMPTY;
        avatarHitbox = NightHitRect.EMPTY;

        dashboardBackHitbox = NightHitRect.EMPTY;
        dashboardCoordsHitbox = NightHitRect.EMPTY;
        dashboardCoordsClipboard = "";
        dashboardCardChipHitboxes.clear();
        dashboardActionHitboxes.clear();

        detailBackHitbox = NightHitRect.EMPTY;
        detailPinHitbox = NightHitRect.EMPTY;
        detailMasterHitbox = NightHitRect.EMPTY;
        detailBindClearHitbox = NightHitRect.EMPTY;
        detailBindModeHitboxes.clear();
        detailModeHitboxes.clear();

        searchResultActions.clear();
        bindBadgeHitboxes.clear();
        cardPinHitboxes.clear();
        detailOpenHitboxes.clear();
        openOptionsBtnHitboxes.clear();
        instantActionHitboxes.clear();
        cardBodyHitboxes.clear();
        clientTileUpperHitboxes.clear();
        cardToggleHitboxes.clear();
        cardChoiceHitboxes.clear();

        toggleHits.clear();
        sliderHits.clear();
        rangeHits.clear();
        selectHits.clear();
        textHits.clear();
        colorHits.clear();
        keybindCtrlHits.clear();
        actionHits.clear();
        customCtrlHits.clear();
    }
}

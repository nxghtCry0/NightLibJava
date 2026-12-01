// src/main/java/dev/nightlib/screen/NightNavigationMemory.java
package dev.nightlib.screen;

import dev.nightlib.model.NightCatalog;

import java.util.HashMap;
import java.util.Map;

public final class NightNavigationMemory {
    public static final int CLIENT_PILL_PINNED = -2;
    public static final int CLIENT_PILL_ALL = -1;

    private int selectedCategoryIndex = 0;
    private final Map<Integer, Integer> selectedTabByCategory = new HashMap<>();
    private final Map<Integer, Integer> clientPillByCategory = new HashMap<>();
    private NightCatalog.SearchFilter searchFilter = NightCatalog.SearchFilter.ALL;

    private float windowOffsetX = 0.0f;
    private float windowOffsetY = 0.0f;
    private float customPanelWidth = -1.0f;
    private float customPanelHeight = -1.0f;

    public int selectedCategoryIndex() {
        return selectedCategoryIndex;
    }

    public void setSelectedCategoryIndex(int selectedCategoryIndex) {
        this.selectedCategoryIndex = Math.max(0, selectedCategoryIndex);
    }

    public int tabForCategory(int categoryIndex, int tabCount) {
        if (tabCount <= 0) {
            return 0;
        }
        int saved = selectedTabByCategory.getOrDefault(categoryIndex, 0);
        return Math.clamp(saved, 0, tabCount - 1);
    }

    public void rememberTab(int categoryIndex, int tabIndex) {
        selectedTabByCategory.put(categoryIndex, tabIndex);
    }

    public int clientPillForCategory(int categoryIndex, int tabCount) {
        int saved = clientPillByCategory.getOrDefault(categoryIndex, CLIENT_PILL_ALL);
        if (saved == CLIENT_PILL_PINNED || saved == CLIENT_PILL_ALL) {
            return saved;
        }
        if (tabCount <= 1) {
            return CLIENT_PILL_ALL;
        }
        return Math.clamp(saved, 0, tabCount - 1);
    }

    public void rememberClientPill(int categoryIndex, int pillCode) {
        clientPillByCategory.put(categoryIndex, pillCode);
        if (pillCode >= 0) {
            selectedTabByCategory.put(categoryIndex, pillCode);
        }
    }

    public NightCatalog.SearchFilter searchFilter() {
        return searchFilter;
    }

    public void setSearchFilter(NightCatalog.SearchFilter searchFilter) {
        this.searchFilter = searchFilter != null ? searchFilter : NightCatalog.SearchFilter.ALL;
    }

    public float windowOffsetX() { return windowOffsetX; }
    public void setWindowOffsetX(float windowOffsetX) { this.windowOffsetX = windowOffsetX; }

    public float windowOffsetY() { return windowOffsetY; }
    public void setWindowOffsetY(float windowOffsetY) { this.windowOffsetY = windowOffsetY; }

    public float customPanelWidth() { return customPanelWidth; }
    public void setCustomPanelWidth(float customPanelWidth) { this.customPanelWidth = customPanelWidth; }

    public float customPanelHeight() { return customPanelHeight; }
    public void setCustomPanelHeight(float customPanelHeight) { this.customPanelHeight = customPanelHeight; }

    public void resetWindowGeometry() {
        this.windowOffsetX = 0.0f;
        this.windowOffsetY = 0.0f;
        this.customPanelWidth = -1.0f;
        this.customPanelHeight = -1.0f;
    }
}

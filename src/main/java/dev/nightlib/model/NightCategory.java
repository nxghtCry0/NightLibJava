// src/main/java/dev/nightlib/model/NightCategory.java
package dev.nightlib.model;

import dev.nightlib.asset.NightIcon;

import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;

public final class NightCategory {
    private final String id;
    private final String title;
    private final String group;
    private final NightIcon icon;
    private final List<NightTab> tabs;
    private final BooleanSupplier visibleWhen;

    public float animHover;
    public float animActive;

    public NightCategory(String id, String title, NightIcon icon, List<NightTab> tabs, BooleanSupplier visibleWhen) {
        this(id, title, "", icon, tabs, visibleWhen);
    }

    public NightCategory(String id, String title, String group, NightIcon icon, List<NightTab> tabs, BooleanSupplier visibleWhen) {
        this.id = Objects.requireNonNull(id, "id");
        this.title = Objects.requireNonNull(title, "title");
        this.group = group != null ? group : "";
        this.icon = Objects.requireNonNull(icon, "icon");
        this.tabs = tabs != null ? List.copyOf(tabs) : List.of();
        this.visibleWhen = visibleWhen != null ? visibleWhen : () -> true;
    }

    public String id() { return id; }
    public String title() { return title; }
    public String group() { return group; }
    public NightIcon icon() { return icon; }
    public List<NightTab> tabs() { return tabs; }
    public List<NightTab> visibleTabs() { return tabs.stream().filter(NightTab::isVisible).toList(); }
    public boolean isVisible() { return visibleWhen.getAsBoolean(); }
}

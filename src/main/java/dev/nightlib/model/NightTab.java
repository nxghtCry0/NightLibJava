// src/main/java/dev/nightlib/model/NightTab.java
package dev.nightlib.model;

import dev.nightlib.asset.NightIcon;

import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;

public final class NightTab {
    private final String id;
    private final String title;
    private final NightIcon icon;
    private final List<NightCard> cards;
    private final NightSection topSection;
    private final NightSection customSection;
    private final String footerHint;
    private final TabLayoutMode layoutMode;
    private final BooleanSupplier visibleWhen;

    public float animHover;
    public float animActive;

    public NightTab(
        String id,
        String title,
        List<NightCard> cards,
        NightSection topSection,
        NightSection customSection,
        String footerHint,
        TabLayoutMode layoutMode,
        BooleanSupplier visibleWhen
    ) {
        this(id, title, null, cards, topSection, customSection, footerHint, layoutMode, visibleWhen);
    }

    public NightTab(
        String id,
        String title,
        NightIcon icon,
        List<NightCard> cards,
        NightSection topSection,
        NightSection customSection,
        String footerHint,
        TabLayoutMode layoutMode,
        BooleanSupplier visibleWhen
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.title = Objects.requireNonNull(title, "title");
        this.icon = icon;
        this.cards = cards != null ? List.copyOf(cards) : List.of();
        this.topSection = topSection;
        this.customSection = customSection;
        this.footerHint = footerHint;
        this.layoutMode = layoutMode != null ? layoutMode : TabLayoutMode.AUTO_GRID;
        this.visibleWhen = visibleWhen != null ? visibleWhen : () -> true;
    }

    public String id() { return id; }
    public String title() { return title; }
    public NightIcon icon() { return icon; }
    public List<NightCard> cards() { return cards; }
    public List<NightCard> visibleCards() { return cards.stream().filter(NightCard::isVisible).toList(); }
    public NightSection topSection() { return topSection; }
    public NightSection customSection() { return customSection; }
    public String footerHint() { return footerHint; }
    public TabLayoutMode layoutMode() { return layoutMode; }
    public boolean isVisible() { return visibleWhen.getAsBoolean(); }
}

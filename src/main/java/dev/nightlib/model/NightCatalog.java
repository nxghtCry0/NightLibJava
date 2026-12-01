// src/main/java/dev/nightlib/model/NightCatalog.java
package dev.nightlib.model;

import dev.nightlib.bind.NightKeybindProvider;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class NightCatalog {
    public enum SearchFilter {
        ALL("All"),
        ACTIVE("Enabled"),
        PINNED("Pinned"),
        BOUND("Bound");

        private final String label;

        SearchFilter(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }

        public SearchFilter next() {
            SearchFilter[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }
    }

    @FunctionalInterface
    public interface CardToggleListener {
        void onToggle(NightCard card, boolean enabled, boolean notify);
    }

    public record SearchHit(NightCard card, NightControl matchedControl, String categoryTitle) {}

    private final List<NightCategory> categories;
    private final Map<String, NightCard> cardById;
    private final Map<String, String> cardCategoryTitle;
    private final Map<String, NightControl> controlsById;
    private final Map<String, NightControl.Toggle> togglesById;
    private final Map<String, NightControl.Slider> slidersById;
    private final Map<String, NightControl.RangeSlider> rangesById;
    private final Map<String, NightControl.Select> selectsById;
    private final Map<String, NightControl.Text> textsById;
    private final Map<String, NightControl.ColorPicker> colorsById;
    private final Map<String, NightControl.Keybind> keybindsById;

    private CardToggleListener onCardToggleListener;
    private BiConsumer<NightCard, Integer> onChoiceChangeListener;
    private Consumer<NightControl> onControlChangeListener;

    public NightCatalog(
        List<NightCategory> categories,
        Map<String, NightControl> sharedControls
    ) {
        this.categories = new ArrayList<>(categories != null ? categories : List.of());
        this.cardById = new LinkedHashMap<>();
        this.cardCategoryTitle = new LinkedHashMap<>();
        this.controlsById = new LinkedHashMap<>();
        this.togglesById = new LinkedHashMap<>();
        this.slidersById = new LinkedHashMap<>();
        this.rangesById = new LinkedHashMap<>();
        this.selectsById = new LinkedHashMap<>();
        this.textsById = new LinkedHashMap<>();
        this.colorsById = new LinkedHashMap<>();
        this.keybindsById = new LinkedHashMap<>();

        if (sharedControls != null) {
            for (NightControl control : sharedControls.values()) {
                indexControl(control);
            }
        }
        rebuildIndex();
    }

    public static NightCatalogBuilder builder() {
        return new NightCatalogBuilder();
    }

    public void appendCategory(NightCategory category) {
        if (category != null) {
            this.categories.add(category);
            rebuildIndex();
        }
    }

    private void rebuildIndex() {
        for (NightCategory cat : categories) {
            for (NightTab tab : cat.tabs()) {
                for (NightCard card : tab.cards()) {
                    cardById.put(card.id(), card);
                    cardCategoryTitle.put(card.id(), cat.title());
                    if (card.quickControl() != null) {
                        indexControl(card.quickControl());
                    }
                    for (NightControl control : card.controls()) {
                        indexControl(control);
                    }
                }
            }
        }
    }

    private void indexControl(NightControl control) {
        controlsById.putIfAbsent(control.id(), control);
        switch (control) {
            case NightControl.Toggle t -> togglesById.putIfAbsent(t.id(), t);
            case NightControl.Slider s -> slidersById.putIfAbsent(s.id(), s);
            case NightControl.RangeSlider r -> rangesById.putIfAbsent(r.id(), r);
            case NightControl.Select sel -> selectsById.putIfAbsent(sel.id(), sel);
            case NightControl.Text txt -> textsById.putIfAbsent(txt.id(), txt);
            case NightControl.ColorPicker col -> colorsById.putIfAbsent(col.id(), col);
            case NightControl.Keybind kb -> keybindsById.putIfAbsent(kb.id(), kb);
            default -> {}
        }
    }

    public List<NightCategory> categories() { return Collections.unmodifiableList(categories); }
    public List<NightCategory> visibleCategories() { return categories.stream().filter(NightCategory::isVisible).toList(); }
    public Collection<NightCard> allCards() { return Collections.unmodifiableCollection(cardById.values()); }
    public Collection<NightControl> allControls() { return Collections.unmodifiableCollection(controlsById.values()); }
    public Collection<NightControl.Toggle> allToggles() { return Collections.unmodifiableCollection(togglesById.values()); }
    public Collection<NightControl.Slider> allSliders() { return Collections.unmodifiableCollection(slidersById.values()); }
    public Collection<NightControl.RangeSlider> allRanges() { return Collections.unmodifiableCollection(rangesById.values()); }
    public Collection<NightControl.Select> allSelects() { return Collections.unmodifiableCollection(selectsById.values()); }
    public Collection<NightControl.Text> allTexts() { return Collections.unmodifiableCollection(textsById.values()); }
    public Collection<NightControl.ColorPicker> allColors() { return Collections.unmodifiableCollection(colorsById.values()); }
    public Collection<NightControl.Keybind> allKeybindControls() { return Collections.unmodifiableCollection(keybindsById.values()); }

    public NightCard findCard(String id) { return cardById.get(id); }
    public NightControl findControl(String id) { return controlsById.get(id); }
    public NightControl.Toggle findToggle(String id) { return togglesById.get(id); }
    public NightControl.Slider findSlider(String id) { return slidersById.get(id); }
    public NightControl.RangeSlider findRange(String id) { return rangesById.get(id); }
    public NightControl.Select findSelect(String id) { return selectsById.get(id); }
    public NightControl.Text findText(String id) { return textsById.get(id); }
    public NightControl.ColorPicker findColor(String id) { return colorsById.get(id); }
    public NightControl.Keybind findKeybindControl(String id) { return keybindsById.get(id); }

    public void setOnCardToggleListener(CardToggleListener listener) { this.onCardToggleListener = listener; }
    public void setOnChoiceChangeListener(BiConsumer<NightCard, Integer> listener) { this.onChoiceChangeListener = listener; }
    public void setOnControlChangeListener(Consumer<NightControl> listener) { this.onControlChangeListener = listener; }

    public void notifyControlChanged(NightControl control) {
        if (onControlChangeListener != null) {
            onControlChangeListener.accept(control);
        }
    }

    public boolean isEnabled(String id) {
        NightCard card = cardById.get(id);
        return card != null && card.isEnabled();
    }

    public boolean setEnabled(String id, boolean enabled) {
        return setEnabled(id, enabled, true);
    }

    public boolean setEnabled(String id, boolean enabled, boolean notify) {
        NightCard card = cardById.get(id);
        if (card == null || !card.isToggleable()) {
            return false;
        }
        boolean changed = card.isEnabled() != enabled;
        card.setEnabledInternal(enabled);
        if (changed) {
            if (card.onToggleChanged() != null) {
                card.onToggleChanged().accept(enabled);
            }
            if (onCardToggleListener != null) {
                onCardToggleListener.onToggle(card, enabled, notify);
            }
        }
        return changed;
    }

    public boolean getBool(String id, boolean fallback) {
        NightControl.Toggle t = togglesById.get(id);
        return t != null ? t.get() : fallback;
    }

    public void setBool(String id, boolean enabled) {
        NightControl.Toggle t = togglesById.get(id);
        if (t != null) {
            t.set(enabled);
            notifyControlChanged(t);
        }
    }

    public float getFloat(String id, float fallback) {
        NightControl.Slider s = slidersById.get(id);
        return s != null ? s.get() : fallback;
    }

    public int getInt(String id, int fallback) {
        NightControl.Slider s = slidersById.get(id);
        return s != null ? s.getInt() : fallback;
    }

    public void setFloat(String id, float value) {
        NightControl.Slider s = slidersById.get(id);
        if (s != null) {
            s.set(value);
            notifyControlChanged(s);
        }
    }

    public float getRangeLow(String id, float fallback) {
        NightControl.RangeSlider r = rangesById.get(id);
        return r != null ? r.low() : fallback;
    }

    public float getRangeHigh(String id, float fallback) {
        NightControl.RangeSlider r = rangesById.get(id);
        return r != null ? r.high() : fallback;
    }

    public int getSelectIndex(String id, int fallback) {
        NightControl.Select sel = selectsById.get(id);
        return sel != null ? sel.selectedIndex() : fallback;
    }

    public String getText(String id, String fallback) {
        NightControl.Text txt = textsById.get(id);
        return txt != null ? txt.get() : fallback;
    }

    public int getColor(String id, int fallback) {
        NightControl.ColorPicker col = colorsById.get(id);
        return col != null ? col.get() : fallback;
    }

    public int getChoice(String id, int fallback) {
        NightCard card = cardById.get(id);
        return card != null ? card.selectedChoice() : fallback;
    }

    public void setChoice(String id, int choiceIdx, boolean animate) {
        NightCard card = cardById.get(id);
        if (card == null || card.choices().isEmpty()) {
            return;
        }
        int clamped = Math.clamp(choiceIdx, 0, card.choices().size() - 1);
        card.setSelectedChoiceInternal(clamped);
        if (!animate) {
            for (int i = 0; i < card.choices().size(); i++) {
                card.choices().get(i).animSelected = (i == clamped) ? 1.0f : 0.0f;
            }
        }
        if (card.onChoiceChanged() != null) {
            card.onChoiceChanged().accept(clamped);
        }
        if (onChoiceChangeListener != null) {
            onChoiceChangeListener.accept(card, clamped);
        }
    }

    public int activeCardCount() {
        int count = 0;
        for (NightCard card : cardById.values()) {
            if (card.isToggleable() && card.isEnabled()) {
                count++;
            }
        }
        return count;
    }

    public int toggleableCardCount() {
        int count = 0;
        for (NightCard card : cardById.values()) {
            if (card.isToggleable()) {
                count++;
            }
        }
        return count;
    }

    public String itemTitle(String id) {
        NightCard card = cardById.get(id);
        if (card != null) return card.title();
        NightControl ctrl = controlsById.get(id);
        if (ctrl != null) return ctrl.label();
        return id;
    }

    public int disableMatching(Predicate<NightCard> predicate) {
        int count = 0;
        for (NightCard card : cardById.values()) {
            if (card.isToggleable() && card.isEnabled() && predicate.test(card)) {
                card.setEnabledInternal(false);
                if (card.onToggleChanged() != null) {
                    card.onToggleChanged().accept(false);
                }
                count++;
            }
        }
        return count;
    }

    public List<SearchHit> search(String query, SearchFilter filter, NightKeybindProvider keybinds) {
        String q = query != null ? query.trim().toLowerCase(Locale.ROOT) : "";
        SearchFilter activeFilter = filter != null ? filter : SearchFilter.ALL;
        if (q.isEmpty() && activeFilter == SearchFilter.ALL) {
            return List.of();
        }
        List<SearchHit> hits = new ArrayList<>();
        for (NightCard card : cardById.values()) {
            if (!card.isVisible()) continue;
            if (activeFilter == SearchFilter.ACTIVE && !(card.isToggleable() && card.isEnabled())) continue;
            if (activeFilter == SearchFilter.PINNED && !card.isPinned()) continue;
            if (activeFilter == SearchFilter.BOUND && (keybinds == null || !keybinds.getBind(card.id()).isBound())) continue;

            String catTitle = cardCategoryTitle.getOrDefault(card.id(), "");
            if (q.isEmpty()) {
                hits.add(new SearchHit(card, null, catTitle));
                continue;
            }

            boolean cardDirectMatch = containsIgnoreCase(card.title(), q)
                || containsIgnoreCase(card.subtitle(), q)
                || containsIgnoreCase(card.summary(), q)
                || containsIgnoreCase(card.keywords(), q)
                || card.choices().stream().anyMatch(ch -> containsIgnoreCase(ch.label(), q) || containsIgnoreCase(ch.description(), q));

            NightControl matchedCtrl = null;
            for (NightControl ctrl : card.controls()) {
                if (!ctrl.isVisible()) continue;
                if (containsIgnoreCase(ctrl.label(), q) || containsIgnoreCase(ctrl.description(), q)) {
                    matchedCtrl = ctrl;
                    break;
                }
            }

            if (cardDirectMatch || matchedCtrl != null) {
                hits.add(new SearchHit(card, cardDirectMatch ? null : matchedCtrl, catTitle));
            }
        }
        return hits;
    }

    private static boolean containsIgnoreCase(String haystack, String lowerNeedle) {
        return haystack != null && !haystack.isEmpty() && haystack.toLowerCase(Locale.ROOT).contains(lowerNeedle);
    }
}

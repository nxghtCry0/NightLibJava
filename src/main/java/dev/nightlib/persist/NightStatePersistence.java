// src/main/java/dev/nightlib/persist/NightStatePersistence.java
package dev.nightlib.persist;

import dev.nightlib.bind.BindMode;
import dev.nightlib.bind.NightInputBind;
import dev.nightlib.bind.NightKeybindManager;
import dev.nightlib.hud.NightHudAnchor;
import dev.nightlib.hud.NightHudElement;
import dev.nightlib.hud.NightHudManager;
import dev.nightlib.model.NightCard;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.model.NightControl;
import dev.nightlib.screen.NightNavigationMemory;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class NightStatePersistence {
    private NightStatePersistence() {
    }

    public static NightCatalogSnapshot capture(
        NightCatalog catalog,
        NightKeybindManager keybinds,
        NightHudManager hudManager,
        NightNavigationMemory navMemory
    ) {
        NightCatalogSnapshot snap = new NightCatalogSnapshot();
        if (catalog != null) {
            for (NightCard card : catalog.allCards()) {
                if (card.isToggleable()) {
                    snap.cards.put(card.id(), card.isEnabled());
                }
                if (card.isPinned()) {
                    snap.pinnedCards.put(card.id(), true);
                }
                if (!card.choices().isEmpty()) {
                    snap.choices.put(card.id(), card.selectedChoice());
                }
            }
            for (NightControl.Toggle t : catalog.allToggles()) {
                snap.toggles.put(t.id(), t.get());
            }
            for (NightControl.Slider s : catalog.allSliders()) {
                snap.sliders.put(s.id(), s.get());
            }
            for (NightControl.RangeSlider r : catalog.allRanges()) {
                snap.ranges.put(r.id(), new NightCatalogSnapshot.RangePair(r.low(), r.high()));
            }
            for (NightControl.Select sel : catalog.allSelects()) {
                snap.selects.put(sel.id(), sel.selectedIndex());
            }
            for (NightControl.Text txt : catalog.allTexts()) {
                snap.texts.put(txt.id(), txt.get());
            }
            for (NightControl.ColorPicker col : catalog.allColors()) {
                snap.colors.put(col.id(), col.get());
            }
        }

        if (keybinds != null) {
            Map<String, NightInputBind> binds = keybinds.snapshotBinds();
            Map<String, BindMode> modes = keybinds.snapshotModes();
            Set<String> allIds = new LinkedHashSet<>(binds.keySet());
            allIds.addAll(modes.keySet());
            for (String id : allIds) {
                NightInputBind b = binds.getOrDefault(id, NightInputBind.NONE);
                BindMode mode = keybinds.getBindMode(id);
                if (b.isBound() || modes.containsKey(id)) {
                    snap.keybinds.put(
                        id,
                        new NightCatalogSnapshot.PersistedBind(b.isMouse(), b.code(), b.modifiers(), mode.name())
                    );
                }
            }
        }

        if (hudManager != null) {
            for (NightHudElement elem : hudManager.elements()) {
                snap.hudElements.put(
                    elem.id(),
                    new NightCatalogSnapshot.HudPlacement(
                        elem.anchor().name(),
                        elem.offsetX(),
                        elem.offsetY(),
                        elem.scale(),
                        elem.opacity(),
                        elem.isEnabled()
                    )
                );
                for (NightControl ctrl : elem.settings()) {
                    switch (ctrl) {
                        case NightControl.Toggle t -> snap.toggles.put(t.id(), t.get());
                        case NightControl.Slider s -> snap.sliders.put(s.id(), s.get());
                        case NightControl.RangeSlider r -> snap.ranges.put(r.id(), new NightCatalogSnapshot.RangePair(r.low(), r.high()));
                        case NightControl.Select sel -> snap.selects.put(sel.id(), sel.selectedIndex());
                        case NightControl.Text txt -> snap.texts.put(txt.id(), txt.get());
                        case NightControl.ColorPicker col -> snap.colors.put(col.id(), col.get());
                        default -> {}
                    }
                }
            }
        }

        if (navMemory != null) {
            if (navMemory.customPanelWidth() > 0f) snap.panelWidth = navMemory.customPanelWidth();
            if (navMemory.customPanelHeight() > 0f) snap.panelHeight = navMemory.customPanelHeight();
            snap.windowOffsetX = navMemory.windowOffsetX();
            snap.windowOffsetY = navMemory.windowOffsetY();
        }

        return snap;
    }

    public static void apply(
        NightCatalogSnapshot snap,
        NightCatalog catalog,
        NightKeybindManager keybinds,
        NightHudManager hudManager,
        NightNavigationMemory navMemory
    ) {
        if (snap == null) {
            return;
        }

        if (catalog != null) {
            if (snap.cards != null) {
                for (Map.Entry<String, Boolean> entry : snap.cards.entrySet()) {
                    NightCard card = catalog.findCard(entry.getKey());
                    if (card != null && card.isToggleable() && entry.getValue() != null) {
                        boolean val = entry.getValue();
                        card.setEnabledInternal(val);
                        card.animToggle = val ? 1.0f : 0.0f;
                        if (card.onToggleChanged() != null) {
                            card.onToggleChanged().accept(val);
                        }
                    }
                }
            }
            if (snap.pinnedCards != null) {
                for (NightCard card : catalog.allCards()) {
                    card.setPinned(Boolean.TRUE.equals(snap.pinnedCards.get(card.id())));
                }
            }
            if (snap.toggles != null) {
                for (NightControl.Toggle t : catalog.allToggles()) {
                    Boolean v = snap.toggles.get(t.id());
                    if (v != null) {
                        t.set(v);
                        t.animToggle = v ? 1.0f : 0.0f;
                    }
                }
            }
            if (snap.sliders != null) {
                for (NightControl.Slider s : catalog.allSliders()) {
                    Float v = snap.sliders.get(s.id());
                    if (v != null) {
                        s.set(v);
                        s.animNorm = s.normalized();
                    }
                }
            }
            if (snap.ranges != null) {
                for (NightControl.RangeSlider r : catalog.allRanges()) {
                    NightCatalogSnapshot.RangePair rp = snap.ranges.get(r.id());
                    if (rp != null) {
                        r.setRange(rp.low, rp.high, true);
                        r.animLowNorm = r.lowNormalized();
                        r.animHighNorm = r.highNormalized();
                    }
                }
            }
            if (snap.selects != null) {
                for (NightControl.Select sel : catalog.allSelects()) {
                    Integer idx = snap.selects.get(sel.id());
                    if (idx != null) {
                        sel.select(idx);
                    }
                }
            }
            if (snap.texts != null) {
                for (NightControl.Text txt : catalog.allTexts()) {
                    String val = snap.texts.get(txt.id());
                    if (val != null) {
                        txt.set(val);
                    }
                }
            }
            if (snap.colors != null) {
                for (NightControl.ColorPicker col : catalog.allColors()) {
                    Integer val = snap.colors.get(col.id());
                    if (val != null) {
                        col.set(val);
                    }
                }
            }
            if (snap.choices != null) {
                for (Map.Entry<String, Integer> entry : snap.choices.entrySet()) {
                    if (entry.getValue() != null) {
                        catalog.setChoice(entry.getKey(), entry.getValue(), false);
                    }
                }
            }
        }

        if (keybinds != null && snap.keybinds != null) {
            Map<String, NightInputBind> loadedBinds = new LinkedHashMap<>();
            Map<String, BindMode> loadedModes = new LinkedHashMap<>();
            for (Map.Entry<String, NightCatalogSnapshot.PersistedBind> entry : snap.keybinds.entrySet()) {
                NightCatalogSnapshot.PersistedBind pb = entry.getValue();
                if (pb != null) {
                    if (pb.code >= 0) {
                        loadedBinds.put(entry.getKey(), new NightInputBind(pb.mouse, pb.code, pb.modifiers));
                    }
                    loadedModes.put(entry.getKey(), BindMode.fromName(pb.mode));
                }
            }
            keybinds.loadBinds(loadedBinds, loadedModes);
        }

        if (hudManager != null) {
            if (snap.hudElements != null) {
                for (Map.Entry<String, NightCatalogSnapshot.HudPlacement> entry : snap.hudElements.entrySet()) {
                    NightHudElement elem = hudManager.find(entry.getKey());
                    NightCatalogSnapshot.HudPlacement hp = entry.getValue();
                    if (elem != null && hp != null) {
                        elem.setAnchor(NightHudAnchor.fromName(hp.anchor));
                        elem.setOffsetX(hp.offsetX);
                        elem.setOffsetY(hp.offsetY);
                        elem.setScale(hp.scale);
                        elem.setOpacity(hp.opacity != null ? hp.opacity : 1.0f);
                        elem.setEnabled(hp.enabled);
                    }
                }
            }
            for (NightHudElement elem : hudManager.elements()) {
                for (NightControl ctrl : elem.settings()) {
                    switch (ctrl) {
                        case NightControl.Toggle t -> {
                            if (snap.toggles != null) {
                                Boolean v = snap.toggles.get(t.id());
                                if (v != null) {
                                    t.set(v);
                                    t.animToggle = v ? 1.0f : 0.0f;
                                }
                            }
                        }
                        case NightControl.Slider s -> {
                            if (snap.sliders != null) {
                                Float v = snap.sliders.get(s.id());
                                if (v != null) {
                                    s.set(v);
                                    s.animNorm = s.normalized();
                                }
                            }
                        }
                        case NightControl.RangeSlider r -> {
                            if (snap.ranges != null) {
                                NightCatalogSnapshot.RangePair rp = snap.ranges.get(r.id());
                                if (rp != null) {
                                    r.setRange(rp.low, rp.high, true);
                                }
                            }
                        }
                        case NightControl.Select sel -> {
                            if (snap.selects != null) {
                                Integer idx = snap.selects.get(sel.id());
                                if (idx != null) sel.select(idx);
                            }
                        }
                        case NightControl.Text txt -> {
                            if (snap.texts != null) {
                                String val = snap.texts.get(txt.id());
                                if (val != null) txt.set(val);
                            }
                        }
                        case NightControl.ColorPicker col -> {
                            if (snap.colors != null) {
                                Integer val = snap.colors.get(col.id());
                                if (val != null) col.set(val);
                            }
                        }
                        default -> {}
                    }
                }
            }
        }

        if (navMemory != null) {
            if (snap.panelWidth != null && snap.panelWidth > 200f) {
                navMemory.setCustomPanelWidth(snap.panelWidth);
            }
            if (snap.panelHeight != null && snap.panelHeight > 160f) {
                navMemory.setCustomPanelHeight(snap.panelHeight);
            }
            if (snap.windowOffsetX != null) {
                navMemory.setWindowOffsetX(snap.windowOffsetX);
            }
            if (snap.windowOffsetY != null) {
                navMemory.setWindowOffsetY(snap.windowOffsetY);
            }
        }
    }
}

// src/main/java/dev/nightlib/model/NightCard.java
package dev.nightlib.model;

import dev.nightlib.asset.NightIcon;
import dev.nightlib.bind.BindMode;

import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public final class NightCard {
    private final String id;
    private final String title;
    private final String subtitle;
    private final String summary;
    private final NightIcon icon;
    private boolean enabled;
    private boolean pinned;
    private final String keywords;
    private int selectedChoice;
    private final List<NightChoice> choices;
    private final NightControl quickControl;
    private final List<NightControl> controls;
    private final boolean bindable;
    private final BindMode defaultBindMode;
    private final boolean toggleable;
    private final String actionLabel;
    private final String optionsLabel;
    private final String badgeText;
    private final Runnable onAction;
    private final Consumer<Boolean> onToggleChanged;
    private final IntConsumer onChoiceChanged;
    private final NightHeaderAccessory headerAccessory;
    private final NightSection customSection;
    private final BooleanSupplier visibleWhen;

    public float animToggle;
    public float animHover;
    public float animToggleHover;
    public float animPinHover;
    public float animFocusX = 0.5f;
    public float animFocusY = 0.5f;
    public boolean focusInitialized;

    public NightCard(
        String id,
        String title,
        String subtitle,
        String summary,
        NightIcon icon,
        boolean enabled,
        boolean pinned,
        String keywords,
        int selectedChoice,
        List<NightChoice> choices,
        NightControl quickControl,
        List<NightControl> controls,
        boolean bindable,
        boolean toggleable,
        String actionLabel,
        String optionsLabel,
        String badgeText,
        Runnable onAction,
        Consumer<Boolean> onToggleChanged,
        IntConsumer onChoiceChanged,
        NightHeaderAccessory headerAccessory,
        NightSection customSection,
        BooleanSupplier visibleWhen
    ) {
        this(
            id, title, subtitle, summary, icon, enabled, pinned, keywords,
            selectedChoice, choices, quickControl, controls, bindable, BindMode.TOGGLE,
            toggleable, actionLabel, optionsLabel, badgeText, onAction,
            onToggleChanged, onChoiceChanged, headerAccessory, customSection, visibleWhen
        );
    }

    public NightCard(
        String id,
        String title,
        String subtitle,
        String summary,
        NightIcon icon,
        boolean enabled,
        boolean pinned,
        String keywords,
        int selectedChoice,
        List<NightChoice> choices,
        NightControl quickControl,
        List<NightControl> controls,
        boolean bindable,
        BindMode defaultBindMode,
        boolean toggleable,
        String actionLabel,
        String optionsLabel,
        String badgeText,
        Runnable onAction,
        Consumer<Boolean> onToggleChanged,
        IntConsumer onChoiceChanged,
        NightHeaderAccessory headerAccessory,
        NightSection customSection,
        BooleanSupplier visibleWhen
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.title = Objects.requireNonNull(title, "title");
        this.subtitle = subtitle != null ? subtitle : "";
        this.summary = summary != null ? summary : "";
        this.icon = Objects.requireNonNull(icon, "icon");
        this.toggleable = toggleable;
        this.enabled = toggleable && enabled;
        this.pinned = pinned;
        this.keywords = keywords != null ? keywords : "";
        this.choices = choices != null ? List.copyOf(choices) : List.of();
        this.selectedChoice = this.choices.isEmpty() ? 0 : Math.clamp(selectedChoice, 0, this.choices.size() - 1);
        this.quickControl = quickControl;
        this.controls = controls != null ? List.copyOf(controls) : List.of();
        this.bindable = bindable && (toggleable || onAction != null);
        this.defaultBindMode = (defaultBindMode != null && toggleable) ? defaultBindMode : BindMode.TOGGLE;
        this.actionLabel = actionLabel != null ? actionLabel : "Run";
        this.optionsLabel = optionsLabel != null ? optionsLabel : "Options";
        this.badgeText = badgeText != null ? badgeText : "";
        this.onAction = onAction;
        this.onToggleChanged = onToggleChanged;
        this.onChoiceChanged = onChoiceChanged;
        this.headerAccessory = headerAccessory;
        this.customSection = customSection;
        this.visibleWhen = visibleWhen != null ? visibleWhen : () -> true;

        this.animToggle = enabled ? 1.0f : 0.0f;
        for (int i = 0; i < this.choices.size(); i++) {
            this.choices.get(i).animSelected = (i == this.selectedChoice) ? 1.0f : 0.0f;
        }
    }

    public String id() { return id; }
    public String title() { return title; }
    public String subtitle() { return subtitle; }
    public String summary() { return summary; }
    public NightIcon icon() { return icon; }
    public boolean isEnabled() { return enabled; }
    public void setEnabledInternal(boolean enabled) { this.enabled = enabled; }
    public boolean isPinned() { return pinned; }
    public void setPinned(boolean pinned) { this.pinned = pinned; }
    public String keywords() { return keywords; }
    public int selectedChoice() { return selectedChoice; }
    public void setSelectedChoiceInternal(int idx) { this.selectedChoice = idx; }
    public List<NightChoice> choices() { return choices; }
    public NightControl quickControl() { return quickControl; }
    public List<NightControl> controls() { return controls; }
    public boolean isBindable() { return bindable; }
    public BindMode defaultBindMode() { return defaultBindMode; }
    public boolean isToggleable() { return toggleable; }
    public String actionLabel() { return actionLabel; }
    public String optionsLabel() { return optionsLabel; }
    public String badgeText() { return badgeText; }
    public Runnable onAction() { return onAction; }
    public Consumer<Boolean> onToggleChanged() { return onToggleChanged; }
    public IntConsumer onChoiceChanged() { return onChoiceChanged; }
    public NightHeaderAccessory headerAccessory() { return headerAccessory; }
    public NightSection customSection() { return customSection; }
    public boolean isVisible() { return visibleWhen.getAsBoolean(); }

    public List<NightControl> visibleControls() {
        return controls.stream().filter(NightControl::isVisible).toList();
    }

    public float hoverPhaseOffset() {
        return (id.hashCode() & 0xFF) * 0.0245f;
    }

    public void updateHoverState(boolean hovered, float normMouseX, float normMouseY, float dt) {
        float clampedDt = Math.clamp(dt, 0.0f, 0.1f);
        float prevHover = this.animHover;
        float hFactor = 1.0f - (float) Math.exp(-15.0f * clampedDt);
        float nextHover = prevHover + ((hovered ? 1.0f : 0.0f) - prevHover) * hFactor;
        this.animHover = Math.abs((hovered ? 1.0f : 0.0f) - nextHover) < 0.0005f ? (hovered ? 1.0f : 0.0f) : nextHover;

        if (hovered) {
            float tx = Math.clamp(normMouseX, 0.0f, 1.0f);
            float ty = Math.clamp(normMouseY, 0.0f, 1.0f);
            if (!this.focusInitialized || prevHover < 0.03f) {
                this.animFocusX = tx;
                this.animFocusY = ty;
                this.focusInitialized = true;
            } else {
                float fFactor = 1.0f - (float) Math.exp(-14.0f * clampedDt);
                this.animFocusX += (tx - this.animFocusX) * fFactor;
                this.animFocusY += (ty - this.animFocusY) * fFactor;
            }
        } else if (this.animHover > 0.005f) {
            float relaxFactor = 1.0f - (float) Math.exp(-3.2f * clampedDt);
            this.animFocusX += (0.5f - this.animFocusX) * relaxFactor;
            this.animFocusY += (0.5f - this.animFocusY) * relaxFactor;
        }
    }
}

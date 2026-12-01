// src/main/java/dev/nightlib/model/NightCatalogBuilder.java
package dev.nightlib.model;

import dev.nightlib.asset.LucideIcon;
import dev.nightlib.asset.NightIcon;
import dev.nightlib.bind.BindMode;
import dev.nightlib.bind.NightInputBind;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public final class NightCatalogBuilder {
    private final List<NightCategory> categories = new ArrayList<>();
    private final Map<String, NightControl> sharedControls = new LinkedHashMap<>();

    public NightControl.Toggle sharedToggle(String id, String label, boolean defaultVal, NightIcon icon, String description, Consumer<Boolean> onChanged) {
        NightControl existing = sharedControls.get(id);
        if (existing instanceof NightControl.Toggle t) return t;
        NightControl.Toggle created = new NightControl.Toggle(id, label, defaultVal, description, icon, onChanged);
        sharedControls.put(id, created);
        return created;
    }

    public NightControl.Slider sharedSlider(
        String id, String label, float defaultVal, float min, float max, float step,
        String suffix, int decimals, NightIcon icon, String description, Consumer<Float> onChanged
    ) {
        NightControl existing = sharedControls.get(id);
        if (existing instanceof NightControl.Slider s) return s;
        NightControl.Slider created = new NightControl.Slider(id, label, defaultVal, min, max, step, suffix, decimals, description, icon, onChanged);
        sharedControls.put(id, created);
        return created;
    }

    public NightCatalogBuilder category(String id, String title, NightIcon icon, Consumer<CategoryBuilder> configurator) {
        CategoryBuilder cb = new CategoryBuilder(id, title, icon);
        if (configurator != null) {
            configurator.accept(cb);
        }
        categories.add(cb.build());
        return this;
    }

    public NightCatalogBuilder addCategory(NightCategory category) {
        if (category != null) {
            categories.add(category);
        }
        return this;
    }

    public NightCatalog build() {
        return new NightCatalog(categories, sharedControls);
    }

    public static final class CategoryBuilder {
        private final String id;
        private final String title;
        private final NightIcon icon;
        private String group = "";
        private final List<NightTab> tabs = new ArrayList<>();
        private BooleanSupplier visibleWhen = () -> true;

        public CategoryBuilder(String id, String title, NightIcon icon) {
            this.id = id;
            this.title = title;
            this.icon = icon;
        }

        public CategoryBuilder group(String sectionGroup) {
            this.group = sectionGroup != null ? sectionGroup : "";
            return this;
        }

        public CategoryBuilder visibleWhen(BooleanSupplier predicate) {
            this.visibleWhen = predicate != null ? predicate : () -> true;
            return this;
        }

        public CategoryBuilder tab(String id, String title, Consumer<TabBuilder> configurator) {
            return tab(id, title, null, configurator);
        }

        public CategoryBuilder tab(String id, String title, NightIcon tabIcon, Consumer<TabBuilder> configurator) {
            TabBuilder tb = new TabBuilder(id, title).icon(tabIcon);
            if (configurator != null) {
                configurator.accept(tb);
            }
            tabs.add(tb.build());
            return this;
        }

        public NightCategory build() {
            return new NightCategory(id, title, group, icon, tabs, visibleWhen);
        }
    }

    public static final class TabBuilder {
        private final String id;
        private final String title;
        private NightIcon icon;
        private final List<NightCard> cards = new ArrayList<>();
        private NightSection topSection;
        private NightSection customSection;
        private String footerHint;
        private TabLayoutMode layoutMode = TabLayoutMode.AUTO_GRID;
        private BooleanSupplier visibleWhen = () -> true;

        public TabBuilder(String id, String title) {
            this.id = id;
            this.title = title;
        }

        public TabBuilder icon(NightIcon icon) {
            this.icon = icon;
            return this;
        }

        public TabBuilder topSection(NightSection section) {
            this.topSection = section;
            return this;
        }

        public TabBuilder customSection(NightSection section) {
            this.customSection = section;
            return this;
        }

        public TabBuilder footerHint(String hint) {
            this.footerHint = hint;
            return this;
        }

        public TabBuilder layoutMode(TabLayoutMode mode) {
            this.layoutMode = mode != null ? mode : TabLayoutMode.AUTO_GRID;
            return this;
        }

        public TabBuilder visibleWhen(BooleanSupplier predicate) {
            this.visibleWhen = predicate != null ? predicate : () -> true;
            return this;
        }

        public TabBuilder card(String id, String title, NightIcon icon, Consumer<CardBuilder> configurator) {
            CardBuilder cb = new CardBuilder(id, title, icon);
            if (configurator != null) {
                configurator.accept(cb);
            }
            cards.add(cb.build());
            return this;
        }

        public NightTab build() {
            return new NightTab(id, title, icon, cards, topSection, customSection, footerHint, layoutMode, visibleWhen);
        }
    }

    public static final class CardBuilder {
        private final String id;
        private final String title;
        private final NightIcon icon;

        private String subtitle = "";
        private String summary = "";
        private boolean enabled = false;
        private boolean pinned = false;
        private String keywords = "";
        private int selectedChoice = 0;
        private NightControl quickControl;
        private Boolean bindable = null;
        private BindMode defaultBindMode = BindMode.TOGGLE;
        private boolean toggleable = true;
        private String actionLabel = "Run";
        private String optionsLabel = "Options";
        private String badgeText = "";
        private Runnable onAction;
        private Consumer<Boolean> onToggleChanged;
        private IntConsumer onChoiceChanged;
        private NightHeaderAccessory headerAccessory;
        private NightSection customSection;
        private BooleanSupplier visibleWhen = () -> true;

        private final List<NightChoice> choices = new ArrayList<>();
        private final List<NightControl> controls = new ArrayList<>();

        public CardBuilder(String id, String title, NightIcon icon) {
            this.id = id;
            this.title = title;
            this.icon = icon;
        }

        public CardBuilder subtitle(String subtitle) { this.subtitle = subtitle; return this; }
        public CardBuilder summary(String summary) { this.summary = summary; return this; }
        public CardBuilder enabled(boolean enabled) { this.enabled = enabled; return this; }
        public CardBuilder pinned(boolean pinned) { this.pinned = pinned; return this; }
        public CardBuilder keywords(String keywords) { this.keywords = keywords; return this; }
        public CardBuilder selectedChoice(int idx) { this.selectedChoice = idx; return this; }
        public CardBuilder quickControl(NightControl control) { this.quickControl = control; return this; }
        public CardBuilder bindable(boolean bindable) { this.bindable = bindable; return this; }
        public CardBuilder defaultBindMode(BindMode mode) { this.defaultBindMode = mode != null ? mode : BindMode.TOGGLE; return this; }
        public CardBuilder toggleable(boolean toggleable) { this.toggleable = toggleable; return this; }
        public CardBuilder actionLabel(String label) { this.actionLabel = label; return this; }
        public CardBuilder optionsLabel(String label) { this.optionsLabel = label; return this; }
        public CardBuilder badgeText(String badgeText) { this.badgeText = badgeText; return this; }
        public CardBuilder onAction(Runnable onAction) { this.onAction = onAction; return this; }
        public CardBuilder onToggleChanged(Consumer<Boolean> cb) { this.onToggleChanged = cb; return this; }
        public CardBuilder onChoiceChanged(IntConsumer cb) { this.onChoiceChanged = cb; return this; }
        public CardBuilder headerAccessory(NightHeaderAccessory acc) { this.headerAccessory = acc; return this; }
        public CardBuilder customSection(NightSection section) { this.customSection = section; return this; }
        public CardBuilder visibleWhen(BooleanSupplier predicate) { this.visibleWhen = predicate != null ? predicate : () -> true; return this; }

        public CardBuilder choice(String label, NightIcon choiceIcon, String description) {
            choices.add(new NightChoice(String.valueOf(choices.size()), label, choiceIcon, description));
            return this;
        }

        public CardBuilder choice(String choiceId, String label, NightIcon choiceIcon, String description) {
            choices.add(new NightChoice(choiceId, label, choiceIcon, description));
            return this;
        }

        public CardBuilder controls(NightControl... items) {
            controls.addAll(Arrays.asList(items));
            return this;
        }

        public CardBuilder control(NightControl item) {
            if (item != null) controls.add(item);
            return this;
        }

        public NightControl.Toggle toggle(String ctrlId, String label, boolean defaultVal) {
            return toggle(ctrlId, label, defaultVal, LucideIcon.SLIDERS_HORIZONTAL, "", null);
        }

        public NightControl.Toggle toggle(String ctrlId, String label, boolean defaultVal, NightIcon ctrlIcon, String description, Consumer<Boolean> onChanged) {
            NightControl.Toggle item = new NightControl.Toggle(ctrlId, label, defaultVal, description, ctrlIcon, onChanged);
            controls.add(item);
            return item;
        }

        public NightControl.Toggle toggleBound(String ctrlId, String label, NightBinding<Boolean> binding, NightIcon ctrlIcon, String description) {
            NightControl.Toggle item = new NightControl.Toggle(ctrlId, label, binding, description, ctrlIcon);
            controls.add(item);
            return item;
        }

        public NightControl.Slider slider(String ctrlId, String label, float defaultVal, float min, float max) {
            return slider(ctrlId, label, defaultVal, min, max, 0f, "", 0, LucideIcon.SLIDERS_HORIZONTAL, "", null);
        }

        public NightControl.Slider slider(
            String ctrlId, String label, float defaultVal, float min, float max, float step,
            String suffix, int decimals, NightIcon ctrlIcon, String description, Consumer<Float> onChanged
        ) {
            NightControl.Slider item = new NightControl.Slider(ctrlId, label, defaultVal, min, max, step, suffix, decimals, description, ctrlIcon, onChanged);
            controls.add(item);
            return item;
        }

        public NightControl.RangeSlider rangeSlider(
            String ctrlId, String label, float defaultLow, float defaultHigh, float min, float max, float step,
            String suffix, int decimals, NightIcon ctrlIcon, String description, BiConsumer<Float, Float> onChanged
        ) {
            NightControl.RangeSlider item = new NightControl.RangeSlider(ctrlId, label, defaultLow, defaultHigh, min, max, step, suffix, decimals, description, ctrlIcon, onChanged);
            controls.add(item);
            return item;
        }

        public NightControl.Select select(
            String ctrlId, String label, List<String> options, int defaultIdx,
            NightIcon ctrlIcon, String description, Consumer<Integer> onChanged
        ) {
            NightControl.Select item = new NightControl.Select(ctrlId, label, options, defaultIdx, description, ctrlIcon, onChanged);
            controls.add(item);
            return item;
        }

        public NightControl.Text text(
            String ctrlId, String label, String defaultValue, String placeholder, int maxLength,
            boolean password, NightIcon ctrlIcon, String description, Consumer<String> onChanged
        ) {
            NightControl.Text item = new NightControl.Text(ctrlId, label, defaultValue, placeholder, maxLength, password, description, ctrlIcon, onChanged);
            controls.add(item);
            return item;
        }

        public NightControl.ColorPicker color(
            String ctrlId, String label, int defaultArgb, boolean allowAlpha,
            NightIcon ctrlIcon, String description, Consumer<Integer> onChanged
        ) {
            NightControl.ColorPicker item = new NightControl.ColorPicker(ctrlId, label, defaultArgb, allowAlpha, description, ctrlIcon, onChanged);
            controls.add(item);
            return item;
        }

        public NightControl.Keybind keybind(
            String ctrlId, String label, String targetId, boolean allowModeSwitch,
            NightIcon ctrlIcon, String description, BiConsumer<NightInputBind, BindMode> onChanged
        ) {
            NightControl.Keybind item = new NightControl.Keybind(ctrlId, label, targetId, allowModeSwitch, description, ctrlIcon, onChanged);
            controls.add(item);
            return item;
        }

        public NightControl.Action action(
            String ctrlId, String label, String buttonLabel, String toastMessage,
            boolean confirmRequired, NightIcon ctrlIcon, String description, Runnable onTrigger
        ) {
            NightControl.Action item = new NightControl.Action(ctrlId, label, buttonLabel, toastMessage, confirmRequired, description, ctrlIcon, onTrigger);
            controls.add(item);
            return item;
        }

        public NightControl.Separator separator(String ctrlId, String label, String subtitle, NightIcon ctrlIcon) {
            NightControl.Separator item = new NightControl.Separator(ctrlId, label, subtitle, ctrlIcon);
            controls.add(item);
            return item;
        }

        public NightCard build() {
            boolean resolvedBindable;
            if (toggleable) {
                resolvedBindable = bindable != null ? bindable : true;
            } else if (onAction != null) {
                resolvedBindable = Boolean.TRUE.equals(bindable);
            } else {
                resolvedBindable = false;
            }
            return new NightCard(
                id, title, subtitle, summary, icon,
                enabled, pinned, keywords, selectedChoice,
                choices, quickControl, controls,
                resolvedBindable, defaultBindMode, toggleable, actionLabel, optionsLabel, badgeText,
                onAction, onToggleChanged, onChoiceChanged,
                headerAccessory, customSection, visibleWhen
            );
        }
    }
}

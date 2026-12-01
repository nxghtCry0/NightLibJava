// src/main/java/dev/nightlib/model/NightControl.java
package dev.nightlib.model;

import dev.nightlib.asset.LucideIcon;
import dev.nightlib.asset.NightIcon;
import dev.nightlib.bind.BindMode;
import dev.nightlib.bind.NightInputBind;
import dev.nightlib.render.NightColor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

public abstract class NightControl {
    private final String id;
    private final String label;
    private final String description;
    private final NightIcon icon;

    private String tooltip = "";
    private boolean fullWidth = false;
    private BooleanSupplier visibleWhen = () -> true;

    public float animHover;
    public float animHighlight;

    protected NightControl(String id, String label, String description, NightIcon icon) {
        this.id = Objects.requireNonNull(id, "id");
        this.label = Objects.requireNonNull(label, "label");
        this.description = description != null ? description : "";
        this.icon = icon != null ? icon : LucideIcon.SLIDERS_HORIZONTAL;
    }

    public final String id() { return id; }
    public final String label() { return label; }
    public final String description() { return description; }
    public final NightIcon icon() { return icon; }
    public final String tooltip() { return tooltip; }
    public final boolean isFullWidth() { return fullWidth; }
    public final boolean isVisible() { return visibleWhen.getAsBoolean(); }

    @SuppressWarnings("unchecked")
    public <S extends NightControl> S tooltip(String tooltipText) {
        this.tooltip = tooltipText != null ? tooltipText : "";
        return (S) this;
    }

    @SuppressWarnings("unchecked")
    public <S extends NightControl> S fullWidth() {
        this.fullWidth = true;
        return (S) this;
    }

    @SuppressWarnings("unchecked")
    public <S extends NightControl> S fullWidth(boolean spanBothColumns) {
        this.fullWidth = spanBothColumns;
        return (S) this;
    }

    @SuppressWarnings("unchecked")
    public <S extends NightControl> S visibleWhen(BooleanSupplier predicate) {
        this.visibleWhen = predicate != null ? predicate : () -> true;
        return (S) this;
    }

    public static final class Toggle extends NightControl {
        private final NightBinding<Boolean> binding;
        public float animToggle;
        public float animPress;

        public Toggle(String id, String label, boolean defaultValue, String description, NightIcon icon, Consumer<Boolean> onChanged) {
            this(id, label, NightBinding.value(defaultValue, onChanged), description, icon);
        }

        public Toggle(String id, String label, NightBinding<Boolean> binding, String description, NightIcon icon) {
            super(id, label, description, icon);
            this.binding = Objects.requireNonNull(binding, "binding");
            this.animToggle = Boolean.TRUE.equals(binding.get()) ? 1.0f : 0.0f;
        }

        public boolean get() {
            return Boolean.TRUE.equals(binding.get());
        }

        public void set(boolean value) {
            binding.set(value);
        }

        public void setSilent(boolean value) {
            binding.set(value, false);
            this.animToggle = value ? 1.0f : 0.0f;
        }

        public NightBinding<Boolean> binding() {
            return binding;
        }
    }

    public static final class Slider extends NightControl {
        private final NightBinding<Float> binding;
        private final float min;
        private final float max;
        private final float step;
        private final String suffix;
        private final int decimals;
        private Function<Float, String> formatter;

        public float animNorm;
        public float animFocus;

        public Slider(
            String id, String label, float defaultValue,
            float min, float max, float step,
            String suffix, int decimals, String description, NightIcon icon,
            Consumer<Float> onChanged
        ) {
            this(id, label, NightBinding.value(defaultValue, onChanged), min, max, step, suffix, decimals, description, icon);
        }

        public Slider(
            String id, String label, NightBinding<Float> binding,
            float min, float max, float step,
            String suffix, int decimals, String description, NightIcon icon
        ) {
            super(id, label, description, icon);
            this.binding = Objects.requireNonNull(binding, "binding");
            this.min = min;
            this.max = Math.max(min + 0.0001f, max);
            this.step = Math.max(0.0f, step);
            this.suffix = suffix != null ? suffix : "";
            this.decimals = Math.max(0, decimals);
            this.animNorm = normalized();
        }

        public Slider formatter(Function<Float, String> customFormatter) {
            this.formatter = customFormatter;
            return this;
        }

        public float min() { return min; }
        public float max() { return max; }
        public float step() { return step; }
        public String suffix() { return suffix; }
        public int decimals() { return decimals; }
        public NightBinding<Float> binding() { return binding; }

        public float get() {
            Float v = binding.get();
            return v != null ? v : min;
        }

        public int getInt() {
            return Math.round(get());
        }

        public float normalized() {
            float span = max - min;
            if (span <= 0.0f) return 0.0f;
            return Math.clamp((get() - min) / span, 0.0f, 1.0f);
        }

        private float quantize(float raw) {
            float clamped = Math.clamp(raw, min, max);
            if (step > 0.0f) {
                clamped = min + Math.round((clamped - min) / step) * step;
                clamped = Math.clamp(clamped, min, max);
            }
            return clamped;
        }

        public void setFromNormalized(float norm) {
            float raw = min + (max - min) * Math.clamp(norm, 0.0f, 1.0f);
            binding.set(quantize(raw));
        }

        public void set(float newValue) {
            binding.set(quantize(newValue));
        }

        public void setSilent(float newValue) {
            float q = quantize(newValue);
            binding.set(q, false);
            this.animNorm = normalized();
        }

        public void stepBy(int steps) {
            float unit = step > 0.0f ? step : (decimals <= 0 ? 1.0f : (float) Math.pow(10, -decimals));
            set(get() + steps * unit);
        }

        public String formattedValue() {
            float val = get();
            if (formatter != null) {
                return formatter.apply(val);
            }
            if (decimals <= 0) {
                return Math.round(val) + suffix;
            }
            return String.format(Locale.ROOT, "%." + decimals + "f%s", val, suffix);
        }
    }

    public static final class RangeSlider extends NightControl {
        private float low;
        private float high;
        private final float min;
        private final float max;
        private final float step;
        private final String suffix;
        private final int decimals;
        private final BiConsumer<Float, Float> onChanged;

        public float animLowNorm;
        public float animHighNorm;
        public float animFocus;

        public RangeSlider(
            String id, String label,
            float defaultLow, float defaultHigh,
            float min, float max, float step,
            String suffix, int decimals, String description, NightIcon icon,
            BiConsumer<Float, Float> onChanged
        ) {
            super(id, label, description, icon);
            this.min = min;
            this.max = Math.max(min + 0.0001f, max);
            this.step = Math.max(0.0f, step);
            this.suffix = suffix != null ? suffix : "";
            this.decimals = Math.max(0, decimals);
            this.onChanged = onChanged;
            this.low = quantize(Math.min(defaultLow, defaultHigh));
            this.high = quantize(Math.max(defaultLow, defaultHigh));
            this.animLowNorm = lowNormalized();
            this.animHighNorm = highNormalized();
        }

        public float low() { return low; }
        public float high() { return high; }
        public float min() { return min; }
        public float max() { return max; }
        public float step() { return step; }
        public String suffix() { return suffix; }
        public int decimals() { return decimals; }

        private float quantize(float raw) {
            float c = Math.clamp(raw, min, max);
            if (step > 0.0f) {
                c = min + Math.round((c - min) / step) * step;
                c = Math.clamp(c, min, max);
            }
            return c;
        }

        public float valueFromNormalized(float norm) {
            return quantize(min + (max - min) * Math.clamp(norm, 0.0f, 1.0f));
        }

        public float lowNormalized() {
            return Math.clamp((low - min) / (max - min), 0.0f, 1.0f);
        }

        public float highNormalized() {
            return Math.clamp((high - min) / (max - min), 0.0f, 1.0f);
        }

        public void setLowFromNormalized(float norm) {
            float q = valueFromNormalized(norm);
            setRange(Math.min(q, high), high, true);
        }

        public void setHighFromNormalized(float norm) {
            float q = valueFromNormalized(norm);
            setRange(low, Math.max(q, low), true);
        }

        public void stepLowBy(int steps) {
            float unit = step > 0.0f ? step : (decimals <= 0 ? 1.0f : (float) Math.pow(10, -decimals));
            float nextLow = Math.clamp(quantize(low + steps * unit), min, high);
            setRange(nextLow, high, true);
        }

        public void stepHighBy(int steps) {
            float unit = step > 0.0f ? step : (decimals <= 0 ? 1.0f : (float) Math.pow(10, -decimals));
            float nextHigh = Math.clamp(quantize(high + steps * unit), low, max);
            setRange(low, nextHigh, true);
        }

        public void setRange(float newLow, float newHigh, boolean notify) {
            float ql = quantize(Math.min(newLow, newHigh));
            float qh = quantize(Math.max(newLow, newHigh));
            boolean changed = Math.abs(ql - this.low) > 1e-5f || Math.abs(qh - this.high) > 1e-5f;
            this.low = ql;
            this.high = qh;
            if (!notify) {
                this.animLowNorm = lowNormalized();
                this.animHighNorm = highNormalized();
            } else if (changed && onChanged != null) {
                onChanged.accept(this.low, this.high);
            }
        }

        public String formattedLow() {
            if (decimals <= 0) {
                return String.valueOf(Math.round(low));
            }
            return String.format(Locale.ROOT, "%." + decimals + "f", low);
        }

        public String formattedHigh() {
            if (decimals <= 0) {
                return Math.round(high) + suffix;
            }
            return String.format(Locale.ROOT, "%." + decimals + "f%s", high, suffix);
        }

        public String formattedRange() {
            return formattedLow() + " - " + formattedHigh();
        }
    }

    public static final class Select extends NightControl {
        private final NightBinding<Integer> binding;
        private final List<String> options;
        public float animPress;

        public Select(
            String id, String label, List<String> options, int defaultIndex,
            String description, NightIcon icon, Consumer<Integer> onChanged
        ) {
            this(id, label, options, NightBinding.value(defaultIndex, onChanged), description, icon);
        }

        public Select(
            String id, String label, List<String> options, NightBinding<Integer> binding,
            String description, NightIcon icon
        ) {
            super(id, label, description, icon);
            if (options == null || options.isEmpty()) {
                throw new IllegalArgumentException("Select options must not be empty for " + id);
            }
            this.options = List.copyOf(options);
            this.binding = Objects.requireNonNull(binding, "binding");
        }

        public List<String> options() {
            return options;
        }

        public int selectedIndex() {
            Integer idx = binding.get();
            return idx != null ? Math.clamp(idx, 0, options.size() - 1) : 0;
        }

        public String selectedOption() {
            return options.get(selectedIndex());
        }

        public void select(int index) {
            int clamped = ((index % options.size()) + options.size()) % options.size();
            binding.set(clamped);
        }

        public void setSilent(int index) {
            binding.set(Math.clamp(index, 0, options.size() - 1), false);
        }

        public void cycleForward() {
            select(selectedIndex() + 1);
        }

        public void cycleBackward() {
            select(selectedIndex() - 1);
        }
    }

    public static final class Text extends NightControl {
        private final NightBinding<String> binding;
        private final String placeholder;
        private final int maxLength;
        private final boolean password;
        private Predicate<Character> characterFilter = ch -> ch >= 32 && ch != 127;

        public float animFocus;
        public float animCaretX = -1.0f;
        public float keyPulse;

        public Text(
            String id, String label, String defaultValue, String placeholder,
            int maxLength, boolean password, String description, NightIcon icon,
            Consumer<String> onChanged
        ) {
            this(id, label, NightBinding.value(defaultValue != null ? defaultValue : "", onChanged), placeholder, maxLength, password, description, icon);
        }

        public Text(
            String id, String label, NightBinding<String> binding, String placeholder,
            int maxLength, boolean password, String description, NightIcon icon
        ) {
            super(id, label, description, icon);
            this.binding = Objects.requireNonNull(binding, "binding");
            this.placeholder = placeholder != null ? placeholder : "Type...";
            this.maxLength = Math.max(1, maxLength);
            this.password = password;
        }

        public Text filter(Predicate<Character> filter) {
            if (filter != null) {
                this.characterFilter = filter;
            }
            return this;
        }

        public String get() {
            String s = binding.get();
            return s != null ? s : "";
        }

        public void set(String value) {
            String clean = value != null ? value : "";
            if (clean.length() > maxLength) {
                clean = clean.substring(0, maxLength);
            }
            binding.set(clean);
        }

        public void setSilent(String value) {
            String clean = value != null ? value : "";
            if (clean.length() > maxLength) {
                clean = clean.substring(0, maxLength);
            }
            binding.set(clean, false);
        }

        public String placeholder() { return placeholder; }
        public int maxLength() { return maxLength; }
        public boolean isPassword() { return password; }
        public boolean acceptsChar(char c) { return characterFilter.test(c); }

        public String displayValue() {
            String raw = get();
            if (!password || raw.isEmpty()) {
                return raw;
            }
            return "•".repeat(raw.length());
        }
    }

    public static final class ColorPicker extends NightControl {
        private final NightBinding<Integer> binding;
        private final boolean allowAlpha;

        public ColorPicker(
            String id, String label, int defaultArgb, boolean allowAlpha,
            String description, NightIcon icon, Consumer<Integer> onChanged
        ) {
            this(id, label, NightBinding.value(defaultArgb, onChanged), allowAlpha, description, icon);
        }

        public ColorPicker(
            String id, String label, NightBinding<Integer> binding, boolean allowAlpha,
            String description, NightIcon icon
        ) {
            super(id, label, description, icon != null ? icon : LucideIcon.PALETTE);
            this.binding = Objects.requireNonNull(binding, "binding");
            this.allowAlpha = allowAlpha;
        }

        public int get() {
            Integer c = binding.get();
            int val = c != null ? c : 0xFF2AA8FF;
            return allowAlpha ? val : (0xFF000000 | (val & 0x00FFFFFF));
        }

        public void set(int argb) {
            int val = allowAlpha ? argb : (0xFF000000 | (argb & 0x00FFFFFF));
            binding.set(val);
        }

        public void setSilent(int argb) {
            int val = allowAlpha ? argb : (0xFF000000 | (argb & 0x00FFFFFF));
            binding.set(val, false);
        }

        public boolean allowAlpha() { return allowAlpha; }

        public String hexLabel() {
            return NightColor.toHexString(get(), allowAlpha);
        }
    }

    public static final class Keybind extends NightControl {
        private final String bindTargetId;
        private final boolean allowModeSwitch;
        private NightInputBind standaloneBind = NightInputBind.NONE;
        private BindMode standaloneMode = BindMode.TOGGLE;
        private final BiConsumer<NightInputBind, BindMode> onChanged;

        public Keybind(
            String id, String label, String bindTargetId, boolean allowModeSwitch,
            String description, NightIcon icon, BiConsumer<NightInputBind, BindMode> onChanged
        ) {
            super(id, label, description, icon != null ? icon : LucideIcon.MOUSE);
            this.bindTargetId = (bindTargetId != null && !bindTargetId.isBlank()) ? bindTargetId : id;
            this.allowModeSwitch = allowModeSwitch;
            this.onChanged = onChanged;
        }

        public String bindTargetId() { return bindTargetId; }
        public boolean allowModeSwitch() { return allowModeSwitch; }
        public NightInputBind standaloneBind() { return standaloneBind; }
        public BindMode standaloneMode() { return standaloneMode; }

        public void setStandalone(NightInputBind bind, BindMode mode, boolean notify) {
            this.standaloneBind = bind != null ? bind : NightInputBind.NONE;
            this.standaloneMode = mode != null ? mode : BindMode.TOGGLE;
            if (notify && onChanged != null) {
                onChanged.accept(this.standaloneBind, this.standaloneMode);
            }
        }

        public void notifyChanged(NightInputBind bind, BindMode mode) {
            if (onChanged != null) {
                onChanged.accept(
                    bind != null ? bind : NightInputBind.NONE,
                    mode != null ? mode : BindMode.TOGGLE
                );
            }
        }
    }

    public static final class Action extends NightControl {
        private final String buttonLabel;
        private final String toastMessage;
        private final boolean confirmRequired;
        private final Runnable onTrigger;

        public float animBtnHover;
        public float animPress;
        public float confirmTimer;

        public Action(
            String id, String label, String buttonLabel, String toastMessage,
            boolean confirmRequired, String description, NightIcon icon, Runnable onTrigger
        ) {
            super(id, label, description, icon != null ? icon : LucideIcon.SPARKLES);
            this.buttonLabel = buttonLabel != null ? buttonLabel : "Run";
            this.toastMessage = toastMessage != null ? toastMessage : "";
            this.confirmRequired = confirmRequired;
            this.onTrigger = onTrigger;
        }

        public String buttonLabel() { return buttonLabel; }
        public String toastMessage() { return toastMessage; }
        public boolean isConfirmRequired() { return confirmRequired; }
        public Runnable onTrigger() { return onTrigger; }
    }

    public static final class Separator extends NightControl {
        public Separator(String id, String label, String subtitle, NightIcon icon) {
            super(id, label, subtitle, icon != null ? icon : LucideIcon.LAYERS);
            fullWidth(true);
        }
    }

    public static final class Custom extends NightControl {
        @FunctionalInterface
        public interface Renderer {
            void render(
                GuiGraphicsExtractor graphics,
                NightScreenActions actions,
                float x, float y, float w, float h,
                float mouseX, float mouseY,
                float animDt, float alpha, boolean interactive
            );
        }

        @FunctionalInterface
        public interface ClickHandler {
            boolean onClick(NightScreenActions actions, float localX, float localY, float boxX, float boxY, float boxW, float boxH, int button);
        }

        private final float preferredHeight;
        private final Renderer renderer;
        private ClickHandler clickHandler;
        private BiConsumer<NightScreenActions, KeyEvent> keyHandler;
        private BiConsumer<NightScreenActions, CharacterEvent> charHandler;

        public Custom(String id, String label, float preferredHeight, Renderer renderer) {
            super(id, label, "", LucideIcon.CUBOID);
            this.preferredHeight = Math.max(24.0f, preferredHeight);
            this.renderer = Objects.requireNonNull(renderer, "renderer");
        }

        public Custom onClick(ClickHandler handler) {
            this.clickHandler = handler;
            return this;
        }

        public Custom onKey(BiConsumer<NightScreenActions, KeyEvent> handler) {
            this.keyHandler = handler;
            return this;
        }

        public Custom onChar(BiConsumer<NightScreenActions, CharacterEvent> handler) {
            this.charHandler = handler;
            return this;
        }

        public float preferredHeight() { return preferredHeight; }
        public Renderer renderer() { return renderer; }
        public ClickHandler clickHandler() { return clickHandler; }
        public BiConsumer<NightScreenActions, KeyEvent> keyHandler() { return keyHandler; }
        public BiConsumer<NightScreenActions, CharacterEvent> charHandler() { return charHandler; }
    }
}

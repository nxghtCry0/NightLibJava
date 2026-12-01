// src/main/java/dev/nightlib/persist/NightCatalogSnapshot.java
package dev.nightlib.persist;

import java.util.LinkedHashMap;
import java.util.Map;

public final class NightCatalogSnapshot {
    public static final class RangePair {
        public float low;
        public float high;

        public RangePair() {}

        public RangePair(float low, float high) {
            this.low = low;
            this.high = high;
        }
    }

    public static final class PersistedBind {
        public boolean mouse;
        public int code = -1;
        public int modifiers = 0;
        public String mode = "TOGGLE";

        public PersistedBind() {}

        public PersistedBind(boolean mouse, int code, int modifiers, String mode) {
            this.mouse = mouse;
            this.code = code;
            this.modifiers = modifiers;
            this.mode = mode;
        }
    }

    public static final class HudPlacement {
        public String anchor = "TOP_LEFT";
        public float offsetX;
        public float offsetY;
        public float scale = 1.0f;
        public Float opacity = 1.0f;
        public boolean enabled = true;

        public HudPlacement() {}

        public HudPlacement(String anchor, float offsetX, float offsetY, float scale, float opacity, boolean enabled) {
            this.anchor = anchor;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.scale = scale;
            this.opacity = opacity;
            this.enabled = enabled;
        }
    }

    public int schemaVersion = 2;
    public Map<String, Boolean> cards = new LinkedHashMap<>();
    public Map<String, Boolean> pinnedCards = new LinkedHashMap<>();
    public Map<String, Integer> choices = new LinkedHashMap<>();
    public Map<String, Boolean> toggles = new LinkedHashMap<>();
    public Map<String, Float> sliders = new LinkedHashMap<>();
    public Map<String, RangePair> ranges = new LinkedHashMap<>();
    public Map<String, Integer> selects = new LinkedHashMap<>();
    public Map<String, String> texts = new LinkedHashMap<>();
    public Map<String, Integer> colors = new LinkedHashMap<>();
    public Map<String, PersistedBind> keybinds = new LinkedHashMap<>();
    public Map<String, HudPlacement> hudElements = new LinkedHashMap<>();
    public Map<String, String> customData = new LinkedHashMap<>();
    public Float panelWidth;
    public Float panelHeight;
    public Float windowOffsetX;
    public Float windowOffsetY;
}

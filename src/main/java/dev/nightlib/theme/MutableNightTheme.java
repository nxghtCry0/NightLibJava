// src/main/java/dev/nightlib/theme/MutableNightTheme.java
package dev.nightlib.theme;

import dev.nightlib.render.NightColor;

public class MutableNightTheme implements NightTheme {
    private float uiSizeScale = 0.96f;
    private float cornerRadiusScale = 1.0f;
    private float glassOpacityScale = 1.0f;
    private float animationSpeedScale = 1.0f;

    private AccentPreset accentPreset = AccentPreset.OCEAN_SKY;
    private float customHue = 217.0f;
    private float customSaturation = 76.0f;
    private float customBrightness = 96.0f;
    private int customAccentColor = 0xFF3B82F6;
    private boolean useDirectCustomColor = false;
    private float dualToneShift = 22.0f;

    private FontGradientStyle fontGradientStyle = FontGradientStyle.PEARL;
    private float gradientStrength = 0.85f;
    private GlassSurfacePreset glassSurface = GlassSurfacePreset.OBSIDIAN;
    private float cardFrostScale = 1.0f;
    private float backdropScrimBase = 88.0f;
    private BorderStyle borderStyle = BorderStyle.SUBTLE;
    private float activeGlowScale = 0.65f;
    private MotionCurve motionCurve = MotionCurve.EASE;
    private boolean blurEnabled = true;
    private boolean toastsEnabled = true;
    private boolean tooltipsEnabled = true;

    private NightLayoutStyle defaultLayoutStyle = NightLayoutStyle.CLASSIC;
    private NightCardStyle defaultCardStyle = NightCardStyle.AUTO;
    private NightLayoutStyle layoutStyle = NightLayoutStyle.CLASSIC;
    private NightCardStyle cardStyle = NightCardStyle.AUTO;

    public MutableNightTheme() {
    }

    public MutableNightTheme(NightLayoutStyle initialLayoutStyle) {
        if (initialLayoutStyle != null) {
            this.defaultLayoutStyle = initialLayoutStyle;
            this.layoutStyle = initialLayoutStyle;
        }
    }

    public void configureDefaultLayout(NightLayoutStyle defaultLayout, NightCardStyle defaultCards) {
        if (defaultLayout != null) {
            this.defaultLayoutStyle = defaultLayout;
            this.layoutStyle = defaultLayout;
        }
        if (defaultCards != null) {
            this.defaultCardStyle = defaultCards;
            this.cardStyle = defaultCards;
        }
    }

    @Override
    public NightLayoutStyle layoutStyle() {
        return layoutStyle;
    }

    public void setLayoutStyle(NightLayoutStyle layoutStyle) {
        this.layoutStyle = layoutStyle != null ? layoutStyle : defaultLayoutStyle;
    }

    @Override
    public NightCardStyle cardStyle() {
        return cardStyle;
    }

    public void setCardStyle(NightCardStyle cardStyle) {
        this.cardStyle = cardStyle != null ? cardStyle : defaultCardStyle;
    }

    @Override
    public float uiSizeScale() {
        return uiSizeScale;
    }

    public void setUiSizeScale(float uiSizeScale) {
        this.uiSizeScale = Math.clamp(uiSizeScale, 0.65f, 1.25f);
    }

    @Override
    public float cornerRadiusScale() {
        return cornerRadiusScale;
    }

    public void setCornerRadiusScale(float cornerRadiusScale) {
        this.cornerRadiusScale = Math.clamp(cornerRadiusScale, 0.35f, 1.50f);
    }

    @Override
    public float glassOpacityScale() {
        return glassOpacityScale;
    }

    public void setGlassOpacityScale(float glassOpacityScale) {
        this.glassOpacityScale = Math.clamp(glassOpacityScale, 0.55f, 1.20f);
    }

    @Override
    public float animationSpeedScale() {
        return animationSpeedScale;
    }

    public void setAnimationSpeedScale(float animationSpeedScale) {
        this.animationSpeedScale = Math.clamp(animationSpeedScale, 0.35f, 2.25f);
    }

    public AccentPreset accentPreset() {
        return accentPreset;
    }

    public void setAccentPreset(AccentPreset accentPreset) {
        this.accentPreset = accentPreset != null ? accentPreset : AccentPreset.OCEAN_SKY;
    }

    public float customHue() {
        return customHue;
    }

    public void setCustomHue(float customHue) {
        this.customHue = Math.clamp(customHue, 0.0f, 360.0f);
        this.useDirectCustomColor = false;
    }

    public float customSaturation() {
        return customSaturation;
    }

    public void setCustomSaturation(float customSaturation) {
        this.customSaturation = Math.clamp(customSaturation, 15.0f, 100.0f);
        this.useDirectCustomColor = false;
    }

    public float customBrightness() {
        return customBrightness;
    }

    public void setCustomBrightness(float customBrightness) {
        this.customBrightness = Math.clamp(customBrightness, 45.0f, 100.0f);
        this.useDirectCustomColor = false;
    }

    public int customAccentColor() {
        return customAccentColor;
    }

    public void setCustomAccentColor(int argb) {
        this.customAccentColor = 0xFF000000 | (argb & 0x00FFFFFF);
        float[] hsba = NightColor.argbToHsba(this.customAccentColor);
        this.customHue = hsba[0];
        this.customSaturation = Math.clamp(hsba[1] * 100.0f, 15.0f, 100.0f);
        this.customBrightness = Math.clamp(hsba[2] * 100.0f, 45.0f, 100.0f);
        this.useDirectCustomColor = true;
    }

    public float dualToneShift() {
        return dualToneShift;
    }

    public void setDualToneShift(float dualToneShift) {
        this.dualToneShift = Math.clamp(dualToneShift, -90.0f, 90.0f);
    }

    @Override
    public FontGradientStyle fontGradientStyle() {
        return fontGradientStyle;
    }

    public void setFontGradientStyle(FontGradientStyle fontGradientStyle) {
        this.fontGradientStyle = fontGradientStyle != null ? fontGradientStyle : FontGradientStyle.PEARL;
    }

    @Override
    public float gradientStrength() {
        return gradientStrength;
    }

    public void setGradientStrength(float gradientStrength) {
        this.gradientStrength = Math.clamp(gradientStrength, 0.0f, 1.50f);
    }

    @Override
    public GlassSurfacePreset glassSurface() {
        return glassSurface;
    }

    public void setGlassSurface(GlassSurfacePreset glassSurface) {
        this.glassSurface = glassSurface != null ? glassSurface : GlassSurfacePreset.OBSIDIAN;
    }

    @Override
    public float cardFrostScale() {
        return cardFrostScale;
    }

    public void setCardFrostScale(float cardFrostScale) {
        this.cardFrostScale = Math.clamp(cardFrostScale, 0.55f, 1.50f);
    }

    @Override
    public float backdropScrimBase() {
        return backdropScrimBase;
    }

    public void setBackdropScrimBase(float backdropScrimBase) {
        this.backdropScrimBase = Math.clamp(backdropScrimBase, 0.0f, 175.0f);
    }

    @Override
    public BorderStyle borderStyle() {
        return borderStyle;
    }

    public void setBorderStyle(BorderStyle borderStyle) {
        this.borderStyle = borderStyle != null ? borderStyle : BorderStyle.SUBTLE;
    }

    @Override
    public float activeGlowScale() {
        return activeGlowScale;
    }

    public void setActiveGlowScale(float activeGlowScale) {
        this.activeGlowScale = Math.clamp(activeGlowScale, 0.0f, 1.35f);
    }

    @Override
    public MotionCurve motionCurve() {
        return motionCurve;
    }

    public void setMotionCurve(MotionCurve motionCurve) {
        this.motionCurve = motionCurve != null ? motionCurve : MotionCurve.EASE;
    }

    @Override
    public boolean blurEnabled() {
        return blurEnabled;
    }

    public void setBlurEnabled(boolean blurEnabled) {
        this.blurEnabled = blurEnabled;
    }

    @Override
    public boolean toastsEnabled() {
        return toastsEnabled;
    }

    public void setToastsEnabled(boolean toastsEnabled) {
        this.toastsEnabled = toastsEnabled;
    }

    @Override
    public boolean tooltipsEnabled() {
        return tooltipsEnabled;
    }

    public void setTooltipsEnabled(boolean tooltipsEnabled) {
        this.tooltipsEnabled = tooltipsEnabled;
    }

    @Override
    public int accentColor() {
        if (accentPreset == AccentPreset.CUSTOM) {
            if (useDirectCustomColor) {
                return customAccentColor;
            }
            return NightColor.hsbToArgb(
                customHue,
                Math.clamp(customSaturation / 100.0f, 0.20f, 1.0f),
                Math.clamp(customBrightness / 100.0f, 0.50f, 1.0f),
                255
            );
        }
        int base = accentPreset.baseColor();
        float briScale = Math.clamp(customBrightness / 100.0f, 0.55f, 1.0f);
        if (briScale >= 0.99f) {
            return base;
        }
        int r = Math.clamp((int) (((base >>> 16) & 0xFF) * briScale), 0, 255);
        int g = Math.clamp((int) (((base >>> 8) & 0xFF) * briScale), 0, 255);
        int b = Math.clamp((int) ((base & 0xFF) * briScale), 0, 255);
        return (0xFF << 24) | (r << 16) | (g << 8) | b;
    }

    @Override
    public int secondaryAccentColor() {
        int primary = accentColor();
        if (Math.abs(dualToneShift) < 0.5f) {
            return primary;
        }
        float[] hsba = NightColor.argbToHsba(primary);
        return NightColor.hsbToArgb(hsba[0] + dualToneShift, hsba[1], hsba[2], 255);
    }

    public void resetDefaults() {
        uiSizeScale = 0.96f;
        cornerRadiusScale = 1.0f;
        glassOpacityScale = 1.0f;
        animationSpeedScale = 1.0f;
        accentPreset = AccentPreset.OCEAN_SKY;
        customHue = 217.0f;
        customSaturation = 76.0f;
        customBrightness = 96.0f;
        customAccentColor = 0xFF3B82F6;
        useDirectCustomColor = false;
        dualToneShift = 22.0f;
        fontGradientStyle = FontGradientStyle.PEARL;
        gradientStrength = 0.85f;
        glassSurface = GlassSurfacePreset.OBSIDIAN;
        cardFrostScale = 1.0f;
        backdropScrimBase = 88.0f;
        borderStyle = BorderStyle.SUBTLE;
        activeGlowScale = 0.65f;
        motionCurve = MotionCurve.EASE;
        blurEnabled = true;
        toastsEnabled = true;
        tooltipsEnabled = true;
        layoutStyle = defaultLayoutStyle;
        cardStyle = defaultCardStyle;
    }
}

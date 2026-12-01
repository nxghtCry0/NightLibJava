// src/main/java/dev/nightlib/theme/NightThemeStudio.java
package dev.nightlib.theme;

import dev.nightlib.asset.LucideIcon;
import dev.nightlib.audio.StudioSoundSink;
import dev.nightlib.model.NightCard;
import dev.nightlib.model.NightCatalogBuilder;
import dev.nightlib.model.NightCategory;
import dev.nightlib.model.NightControl;
import dev.nightlib.model.NightHeaderAccessory;
import dev.nightlib.model.NightTab;
import dev.nightlib.notify.NightNotificationLayout;
import dev.nightlib.persist.NightConfigStore;
import dev.nightlib.screen.NightNavigationMemory;

import java.util.List;
import java.util.function.BooleanSupplier;

public final class NightThemeStudio {
    public static final class StudioBindingState {
        public boolean notificationsEnabled = true;
        public NightNotificationLayout notificationLayout = NightNotificationLayout.BOTTOM_RIGHT;
        public float notificationDuration = 2.2f;
        public boolean autoSave = true;
        public boolean smartEscape = true;
        public String activeProfileName = "default";
    }

    private NightThemeStudio() {
    }

    public static NightCategory createSettingsCategory(
        String categoryId,
        MutableNightTheme theme,
        StudioSoundSink sounds,
        StudioBindingState state,
        NightConfigStore configStore,
        NightNavigationMemory navMemory,
        Runnable onAnySync
    ) {
        return createSettingsCategory(categoryId, theme, sounds, state, configStore, navMemory, onAnySync, true);
    }

    public static NightCategory createSettingsCategory(
        String categoryId,
        MutableNightTheme theme,
        StudioSoundSink sounds,
        StudioBindingState state,
        NightConfigStore configStore,
        NightNavigationMemory navMemory,
        Runnable onAnySync,
        boolean allowLayoutSwitch
    ) {
        Runnable sync = onAnySync != null ? onAnySync : () -> {};
        NightHeaderAccessory swatchAccessory = NightHeaderAccessory.dualColorSwatch(
            t -> new int[]{t.accentColor(), t.secondaryAccentColor()}
        );

        NightCatalogBuilder.CategoryBuilder cat = new NightCatalogBuilder.CategoryBuilder(
            categoryId != null ? categoryId : "nightlib_settings",
            "Settings",
            LucideIcon.SETTINGS
        ).group("Personalisation");

        NightControl.Slider cornerScale = new NightControl.Slider(
            "nl_corner_scale", "Corner Rounding", theme.cornerRadiusScale() * 100f,
            40f, 145f, 1f, "%", 0, "How rounded window and card corners look.", LucideIcon.BOX,
            v -> { theme.setCornerRadiusScale(v / 100f); sync.run(); }
        );
        NightControl.Slider glassAlpha = new NightControl.Slider(
            "nl_glass_alpha", "Window Opacity", theme.glassOpacityScale() * 100f,
            60f, 118f, 1f, "%", 0, "How solid the main window background is.", LucideIcon.DROPLET,
            v -> { theme.setGlassOpacityScale(v / 100f); sync.run(); }
        );
        NightControl.Slider uiScale = new NightControl.Slider(
            "nl_ui_scale", "Menu Scale", theme.uiSizeScale() * 100f,
            68f, 120f, 1f, "%", 0, "Changes the overall size of the menu.", LucideIcon.SLIDERS_HORIZONTAL,
            v -> { theme.setUiSizeScale(v / 100f); sync.run(); }
        );
        NightControl.Slider dualShift = new NightControl.Slider(
            "nl_theme_shift", "Second Colour Offset", theme.dualToneShift(),
            -75f, 75f, 1f, "°", 0, "Shifts the secondary colour used in gradients.", LucideIcon.PALETTE,
            v -> { theme.setDualToneShift(v); sync.run(); }
        );

        NightControl.Select[] cardStyleRef = new NightControl.Select[1];
        NightCategory[] builtCatRef = new NightCategory[1];

        cat.tab("nl_theme", "Appearance", LucideIcon.PALETTE, tab -> {
            tab.card("nl_accent_palette", "Colours", LucideIcon.PALETTE, card -> {
                card.subtitle("Main interface colour and custom picker")
                    .summary("Pick a preset colour or choose Custom to set your own.")
                    .bindable(false)
                    .toggleable(false)
                    .selectedChoice(Math.min(3, theme.accentPreset().ordinal()))
                    .headerAccessory(swatchAccessory)
                    .onChoiceChanged(idx -> {
                        AccentPreset p = switch (idx) {
                            case 1 -> AccentPreset.EMERALD;
                            case 2 -> AccentPreset.ROSE_PINK;
                            case 3 -> AccentPreset.CUSTOM;
                            default -> AccentPreset.OCEAN_SKY;
                        };
                        theme.setAccentPreset(p);
                        sync.run();
                    })
                    .choice("Blue", LucideIcon.DROPLET, "Default blue accent.")
                    .choice("Mint", LucideIcon.SPARKLES, "Clean green accent.")
                    .choice("Rose", LucideIcon.HEART_PULSE, "Bright pink accent.")
                    .choice("Custom", LucideIcon.SLIDERS_HORIZONTAL, "Pick any colour you want.");

                BooleanSupplier isCustom = () -> theme.accentPreset() == AccentPreset.CUSTOM;
                card.color(
                    "nl_custom_color", "Custom Colour", theme.accentColor(), false,
                    LucideIcon.PALETTE, "Click the swatch to open the colour picker.",
                    col -> { theme.setAccentPreset(AccentPreset.CUSTOM); theme.setCustomAccentColor(col); sync.run(); }
                ).fullWidth(true).visibleWhen(isCustom);

                card.slider("nl_theme_hue", "Hue", theme.customHue(), 0f, 360f, 1f, "°", 0, LucideIcon.PALETTE, "Base colour hue.", v -> { theme.setCustomHue(v); sync.run(); }).visibleWhen(isCustom);
                card.slider("nl_theme_sat", "Saturation", theme.customSaturation(), 20f, 100f, 1f, "%", 0, LucideIcon.DROPLET, "How strong the colour is.", v -> { theme.setCustomSaturation(v); sync.run(); }).visibleWhen(isCustom);
                card.slider("nl_theme_bri", "Brightness", theme.customBrightness(), 50f, 100f, 1f, "%", 0, LucideIcon.SUN, "How bright the accent colour looks.", v -> { theme.setCustomBrightness(v); sync.run(); });
                card.control(dualShift);
            });

            tab.card("nl_glass_surface", "Background", LucideIcon.LAYERS, card -> {
                card.subtitle("Window tint, opacity, and background blur")
                    .summary("Change the dark background colour, window opacity, and blur behind the menu.")
                    .bindable(false)
                    .toggleable(false)
                    .selectedChoice(Math.min(3, theme.glassSurface().ordinal()))
                    .onChoiceChanged(idx -> { theme.setGlassSurface(GlassSurfacePreset.fromIndex(idx)); sync.run(); })
                    .choice("Obsidian", LucideIcon.BOX, "Dark neutral slate.")
                    .choice("Slate", LucideIcon.LAYERS, "Cool steel grey.")
                    .choice("Midnight", LucideIcon.SPARKLES, "Deep dark indigo.")
                    .choice("Frost", LucideIcon.WIND, "Cool dark navy.");

                card.select(
                    "nl_surface_extended", "Background Style",
                    List.of("Obsidian", "Slate", "Midnight", "Frost", "Graphite", "Pitch Black"),
                    theme.glassSurface().ordinal(), LucideIcon.LAYERS, "Includes Graphite and Pitch Black.",
                    idx -> { theme.setGlassSurface(GlassSurfacePreset.fromIndex(idx)); sync.run(); }
                );
                card.control(glassAlpha);
                card.slider("nl_card_frost", "Card Brightness", theme.cardFrostScale() * 100f, 60f, 145f, 1f, "%", 0, LucideIcon.SUN, "How bright inner cards look against the window.", v -> { theme.setCardFrostScale(v / 100f); sync.run(); });
                card.slider("nl_scrim", "Screen Dimming", theme.backdropScrimBase(), 0f, 160f, 1f, "", 0, LucideIcon.EYE, "Darkens the game view behind the menu.", v -> { theme.setBackdropScrimBase(v); sync.run(); });
                card.toggle("nl_blur_bg", "Background Blur", theme.blurEnabled(), LucideIcon.EYE, "Blurs the game world while the menu is open.", v -> { theme.setBlurEnabled(v); sync.run(); });
            });

            tab.card("nl_typography", "Text Style", LucideIcon.TAG, card -> {
                card.subtitle("Heading tint and gradient amount")
                    .summary("Choose how much colour blends into headings and labels.")
                    .bindable(false)
                    .toggleable(false)
                    .selectedChoice(Math.min(3, theme.fontGradientStyle().ordinal()))
                    .headerAccessory(swatchAccessory)
                    .onChoiceChanged(idx -> { theme.setFontGradientStyle(FontGradientStyle.fromIndex(idx)); sync.run(); })
                    .choice("Soft", LucideIcon.SPARKLES, "Clean white with a light colour tint.")
                    .choice("Accent", LucideIcon.PALETTE, "Stronger two tone accent blend.")
                    .choice("Warm", LucideIcon.SUN, "Warm cream and gold tint.")
                    .choice("Cool", LucideIcon.SHIELD, "Crisp silver blue tint.");

                card.slider("nl_grad_strength", "Tint Amount", theme.gradientStrength() * 100f, 0f, 150f, 1f, "%", 0, LucideIcon.SPARKLES, "How strongly colour shows up in headings.", v -> { theme.setGradientStrength(v / 100f); sync.run(); });
                card.control(dualShift);
            });

            tab.card("nl_borders", "Borders", LucideIcon.BOX, card -> {
                card.subtitle("Outlines, corner rounding, and active highlight")
                    .summary("Adjust card outlines, corner rounding, and how strongly enabled cards light up.")
                    .bindable(false)
                    .toggleable(false)
                    .selectedChoice(Math.min(3, theme.borderStyle().ordinal()))
                    .onChoiceChanged(idx -> { theme.setBorderStyle(BorderStyle.fromIndex(idx)); sync.run(); })
                    .choice("Soft", LucideIcon.LAYERS, "Clean subtle card outlines.")
                    .choice("Coloured", LucideIcon.PALETTE, "Uses your accent colour on active borders.")
                    .choice("Sharp", LucideIcon.FOCUS, "Brighter, clearer outlines.")
                    .choice("Thin", LucideIcon.FEATHER, "Quiet low contrast borders.");

                card.select("nl_border_ext", "Border Style", List.of("Soft", "Coloured", "Sharp", "Thin", "Glow"), theme.borderStyle().ordinal(), LucideIcon.BOX, "Includes outer glow outlines.", idx -> { theme.setBorderStyle(BorderStyle.fromIndex(idx)); sync.run(); });
                card.control(cornerScale);
                card.slider("nl_active_glow", "Active Highlight", theme.activeGlowScale() * 100f, 0f, 130f, 1f, "%", 0, LucideIcon.ZAP, "How strongly enabled cards pick up your accent colour.", v -> { theme.setActiveGlowScale(v / 100f); sync.run(); });
            });
        });

        cat.tab("nl_layout", "Layout", LucideIcon.LAYERS, tab -> {
            if (allowLayoutSwitch) {
                tab.card("nl_layout_style", "Layout Style", LucideIcon.LAYERS, card -> {
                    card.subtitle("Switch between the compact icon rail and full sidebar")
                        .summary("Pick the slim floating rail or a linear client sidebar with filter pills and module tiles.")
                        .bindable(false)
                        .toggleable(false)
                        .selectedChoice(theme.layoutStyle().ordinal())
                        .onChoiceChanged(idx -> {
                            theme.setLayoutStyle(NightLayoutStyle.fromIndex(idx));
                            sync.run();
                        })
                        .choice("Compact", LucideIcon.SPARKLES, "Slim floating icon rail with top tabs.")
                        .choice("Sidebar", LucideIcon.LAYERS, "Full left sidebar with filter pills and tiles.");

                    NightControl.Select styleSelect = card.select(
                        "nl_card_style", "Card Style",
                        List.of("Match Layout", "Detailed", "Tiles"),
                        theme.cardStyle().ordinal(),
                        LucideIcon.BOX,
                        "Match the active layout automatically, or keep detailed cards or compact tiles.",
                        idx -> {
                            theme.setCardStyle(NightCardStyle.fromIndex(idx));
                            sync.run();
                        }
                    );
                    styleSelect.fullWidth(true);
                    cardStyleRef[0] = styleSelect;
                });
            }

            tab.card("nl_scale_card", "Window Size", LucideIcon.SLIDERS_HORIZONTAL, card -> {
                card.subtitle("Menu scale and window position")
                    .summary("Change the overall menu size or put a dragged window back in the centre.")
                    .bindable(false)
                    .toggleable(false)
                    .quickControl(uiScale)
                    .controls(uiScale, cornerScale);
                if (navMemory != null) {
                    card.action("nl_reset_win", "Reset Window", "Centre", "Window centred", false, LucideIcon.FOCUS, "Puts the window back in the centre at its default size.", () -> {
                        navMemory.resetWindowGeometry();
                        sync.run();
                    });
                }
            });

            tab.card("nl_motion_card", "Animations", LucideIcon.GAUGE, card -> {
                card.subtitle("Open animation style, speed, and hover tips")
                    .summary("Control how menus open and whether hover tips appear on settings.")
                    .bindable(false)
                    .toggleable(false)
                    .selectedChoice(theme.motionCurve().ordinal())
                    .onChoiceChanged(idx -> { theme.setMotionCurve(MotionCurve.fromIndex(idx)); sync.run(); })
                    .choice("Linear", LucideIcon.ARROW_LEFT, "Steady even speed.")
                    .choice("Spring", LucideIcon.WIND, "Light bounce when opening.")
                    .choice("Smooth", LucideIcon.FEATHER, "Smooth ease out.")
                    .choice("Fast", LucideIcon.ZAP, "Quick snappy transition.");

                card.slider("nl_anim_speed", "Animation Speed", theme.animationSpeedScale() * 100f, 50f, 190f, 5f, "%", 0, LucideIcon.GAUGE, "Speeds up or slows down menu animations.", v -> { theme.setAnimationSpeedScale(v / 100f); sync.run(); });
                card.toggle("nl_tooltips", "Hover Tips", theme.tooltipsEnabled(), LucideIcon.TAG, "Shows extra notes when hovering over controls.", v -> { theme.setTooltipsEnabled(v); sync.run(); });
            });
        });

        cat.tab("nl_system", "General", LucideIcon.SLIDERS_HORIZONTAL, tab -> {
            if (state != null) {
                tab.card("nl_notifications", "Alerts", LucideIcon.BELL, card -> {
                    card.subtitle("On screen popups when cards turn on or off")
                        .summary("Choose where popup alerts appear on screen and how long they stay visible.")
                        .bindable(false)
                        .enabled(state.notificationsEnabled)
                        .selectedChoice(Math.min(3, state.notificationLayout.ordinal()))
                        .onToggleChanged(en -> { state.notificationsEnabled = en; sync.run(); })
                        .onChoiceChanged(idx -> {
                            state.notificationLayout = switch (idx) {
                                case 1 -> NightNotificationLayout.TOP_RIGHT;
                                case 2 -> NightNotificationLayout.CENTER;
                                case 3 -> NightNotificationLayout.COMPACT;
                                default -> NightNotificationLayout.BOTTOM_RIGHT;
                            };
                            sync.run();
                        })
                        .choice("Bottom Right", LucideIcon.BELL, "Stacks in the bottom right corner.")
                        .choice("Top Right", LucideIcon.COMPASS, "Stacks in the top right corner.")
                        .choice("Centre", LucideIcon.FOCUS, "Centred above the hotbar.")
                        .choice("Compact", LucideIcon.FEATHER, "Smaller single line alerts.");

                    card.select("nl_notif_pos_all", "Position", List.of("Bottom Right", "Top Right", "Top Left", "Bottom Left", "Centre", "Compact"), state.notificationLayout.ordinal(), LucideIcon.COMPASS, "Includes top left and bottom left corners.", idx -> {
                        state.notificationLayout = NightNotificationLayout.fromIndex(idx);
                        sync.run();
                    });
                    card.slider("nl_notif_dur", "Duration", state.notificationDuration, 1.0f, 5.0f, 0.1f, "s", 1, LucideIcon.CLOCK, "How long each alert stays on screen.", v -> { state.notificationDuration = v; sync.run(); });
                });
            }

            if (sounds != null) {
                tab.card("nl_audio", "Sounds", LucideIcon.BELL, card -> {
                    card.subtitle("Menu click sounds and volume")
                        .summary("Pick a click sound style, change volume, or mute menu sounds.")
                        .bindable(false)
                        .toggleable(false)
                        .selectedChoice(Math.min(3, sounds.getProfile().ordinal()))
                        .onChoiceChanged(idx -> { sounds.setProfile(StudioSoundSink.Profile.fromIndex(idx)); sync.run(); })
                        .choice("Glass", LucideIcon.SPARKLES, "Clean soft clicks and chimes.")
                        .choice("Keys", LucideIcon.BOX, "Deeper keyboard switch sound.")
                        .choice("Quiet", LucideIcon.FEATHER, "Light subtle ticks.")
                        .choice("Vanilla", LucideIcon.CPU, "Standard Minecraft button click.");

                    card.toggle("nl_sound_on", "Menu Sounds", sounds.isEnabled(), LucideIcon.BELL, "Turns all menu sounds on or off.", v -> { sounds.setEnabled(v); sync.run(); });
                    card.slider("nl_sound_vol", "Volume", sounds.getVolume() * 100f, 0f, 150f, 5f, "%", 0, LucideIcon.SLIDERS_HORIZONTAL, "Overall menu sound volume.", v -> { sounds.setVolume(v / 100f); sync.run(); });
                    card.toggle("nl_sound_chimes", "Toggle Chimes", sounds.isToggleChimes(), LucideIcon.SPARKLES, "Plays a short tone when cards turn on or off.", v -> { sounds.setToggleChimes(v); sync.run(); });
                    card.action("nl_sound_test", "Test Sound", "Play", "Played test sound", false, LucideIcon.BELL, "Play a sample sound.", sounds::playNotify);
                });
            }

            tab.card("nl_profiles_prefs", "Profiles", LucideIcon.SAVE, card -> {
                card.subtitle("Saved setups, auto save, and theme reset")
                    .summary("Save or load named setups and manage general menu behaviour.")
                    .bindable(false)
                    .toggleable(false);

                if (state != null) {
                    card.toggle("nl_autosave", "Auto Save", state.autoSave, LucideIcon.SAVE, "Saves your changes automatically.", v -> state.autoSave = v);
                    card.toggle("nl_smart_esc", "Step Back on Escape", state.smartEscape, LucideIcon.ARROW_LEFT, "Clears search or open views before closing the menu.", v -> state.smartEscape = v);
                }
                card.toggle("nl_toasts_on", "Confirmation Popups", theme.toastsEnabled(), LucideIcon.CHECK, "Shows small confirmation messages along the bottom edge.", v -> { theme.setToastsEnabled(v); sync.run(); });

                if (configStore != null && state != null) {
                    card.separator("nl_prof_sep", "Saved Profiles", "Save and switch between setups", LucideIcon.SAVE);
                    card.text("nl_prof_name", "Profile Name", state.activeProfileName, "default, survival, builder", 28, false, LucideIcon.TAG, "Name of the profile file.", v -> state.activeProfileName = v).fullWidth(true);
                    card.action("nl_prof_save", "Save Profile", "Save", "Profile saved", false, LucideIcon.SAVE, "Saves current settings under this profile name.", () -> configStore.saveProfile(state.activeProfileName));
                    card.action("nl_prof_load", "Load Profile", "Load", "Profile loaded", false, LucideIcon.LOG_IN, "Loads settings from this profile name.", () -> {
                        configStore.loadProfile(state.activeProfileName);
                        sync.run();
                    });
                }

                card.action("nl_reset_theme", "Reset Theme", "Reset", "Theme reset to defaults", true, LucideIcon.REPEAT, "Click twice to reset all theme colours and sizes.", () -> {
                    theme.resetDefaults();
                    if (cardStyleRef[0] != null) {
                        cardStyleRef[0].select(theme.cardStyle().ordinal());
                    }
                    if (builtCatRef[0] != null) {
                        for (NightTab t : builtCatRef[0].tabs()) {
                            for (NightCard c : t.cards()) {
                                if ("nl_layout_style".equals(c.id())) {
                                    c.setSelectedChoiceInternal(theme.layoutStyle().ordinal());
                                }
                            }
                        }
                    }
                    sync.run();
                }).fullWidth(true);
            });
        });

        NightCategory built = cat.build();
        builtCatRef[0] = built;
        return built;
    }
}

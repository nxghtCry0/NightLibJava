// src/main/java/dev/nightlib/client/NightDevShowcase.java
package dev.nightlib.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.NightApp;
import dev.nightlib.NightLib;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.asset.NightIcon;
import dev.nightlib.bind.BindMode;
import dev.nightlib.hud.NightHudAnchor;
import dev.nightlib.hud.NightHudElement;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.model.NightControl;
import dev.nightlib.model.TabLayoutMode;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.NightLayoutStyle;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Locale;

final class NightDevShowcase {
    private static NightApp showcaseApp;

    private NightDevShowcase() {
    }

    static void registerIfNoAppsPresent() {
        if (!NightLib.apps().isEmpty() || showcaseApp != null) {
            return;
        }
        if ("false".equalsIgnoreCase(System.getProperty("nightlib.showcase", "true"))) {
            return;
        }

        NightCatalog showcaseCatalog = NightCatalog.builder()
            .category("showcase_controls", "Mods", LucideIcon.SLIDERS_HORIZONTAL, c -> {
                c.group("Mods & Options");

                c.tab("tab_widgets", "Controls", LucideIcon.SLIDERS_HORIZONTAL, tab -> {
                    tab.card("demo_sliders", "Sliders & Binds", LucideIcon.SLIDERS_HORIZONTAL, card -> {
                        NightControl.RangeSlider delayRange = new NightControl.RangeSlider(
                            "demo_delay_range", "Delay Range", 45f, 115f, 0f, 250f, 5f,
                            "ms", 0, "Minimum and maximum delay range.", LucideIcon.CLOCK, null
                        ).tooltip("Drag either handle to set the minimum and maximum delay.");

                        card.subtitle("Range sliders, step snapping, and number input")
                            .summary("Right click or double click any slider number to type an exact value, or scroll with the mouse wheel.")
                            .toggleable(false)
                            .pinned(true)
                            .quickControl(delayRange)
                            .choice("Auto", LucideIcon.ZAP, "Adjusts timing automatically.")
                            .choice("Smooth", LucideIcon.FEATHER, "Evens out sudden changes.")
                            .choice("Fixed", LucideIcon.SHIELD, "Stays locked to your exact values.")
                            .choice("Custom", LucideIcon.SLIDERS_HORIZONTAL, "Uses the manual sliders below.");

                        card.separator("sep_timing", "Sliders", "Scroll or right click a value to type", LucideIcon.CLOCK);
                        card.control(delayRange.fullWidth(true));
                        card.slider("demo_fov", "Angle", 120f, 15f, 360f, 5f, "°", 0, LucideIcon.COMPASS, "Snaps in 5 degree steps.", null);
                        card.slider("demo_smooth", "Speed", 1.85f, 0.10f, 5.00f, 0.05f, "x", 2, LucideIcon.WIND, "Two decimal places.", null);

                        card.separator("sep_subbinds", "Keybinds", "Supports Toggle, Hold, and Auto", LucideIcon.MOUSE);
                        card.keybind("demo_hold_bind", "Quick Key", "demo_hold_override", true, LucideIcon.MOUSE, "Right click the bind button to pick Toggle, Hold, or Auto.", null);
                        card.select("demo_priority", "Sort Order", List.of("Nearest", "Crosshair", "Lowest Health", "Recent"), 0, LucideIcon.FOCUS, "Left click for next, right click for previous.", null);
                    });

                    tab.card("demo_visuals", "Colours", NightIcon.ofItem(Items.AMETHYST_SHARD), card -> {
                        NightControl.ColorPicker primaryCol = new NightControl.ColorPicker(
                            "demo_outline_col", "Outline Colour", 0xDC3B82F6, true,
                            "Colour picker with hue, opacity, and hex input.", LucideIcon.PALETTE, null
                        );
                        card.subtitle("Colour picker with opacity and hex codes")
                            .summary("Click any colour swatch to pick a colour, adjust opacity, or paste a hex code.")
                            .toggleable(false)
                            .quickControl(primaryCol)
                            .controls(primaryCol);
                        card.color("demo_fill_col", "Fill Colour", 0x552ED89A, true, LucideIcon.DROPLET, "Translucent fill colour with alpha preview.", null);
                        card.toggle("demo_team_col", "Match Theme Colour", false, LucideIcon.SPARKLES, "Uses your active NightLib accent colour instead.", null);
                    });

                    tab.card("demo_inputs", "Text & Actions", LucideIcon.TAG, card -> {
                        NightControl.Text tagInput = new NightControl.Text(
                            "demo_watermark_tag", "HUD Label", "NightLib", "Enter label...",
                            28, false, "Supports typing, Ctrl+C and Ctrl+V, and a clear button.", LucideIcon.TAG, null
                        );
                        card.subtitle("Text boxes, hidden fields, and confirm buttons")
                            .summary("Type text, paste from clipboard, hide secret keys, or require a second click before resetting.")
                            .toggleable(false)
                            .optionsLabel("Edit")
                            .quickControl(tagInput)
                            .control(tagInput.fullWidth(true));
                        card.text("demo_secret", "Secret Key", "", "Paste secret key...", 64, true, LucideIcon.SHIELD, "Hidden password field.", null).fullWidth(true);
                        card.action("demo_safe_reset", "Clear Cache", "Clear", "Cache cleared", true, LucideIcon.DANGER, "Click twice to confirm.", null).fullWidth(true);
                    });

                    tab.card("demo_world", "Blocks & Items", NightIcon.ofBlock(Blocks.CRYING_OBSIDIAN, 0xFFA855F7), card -> {
                        card.subtitle("High resolution block and item icons")
                            .summary("Cards, choices, and controls can display any vanilla or modded item and block.")
                            .toggleable(false)
                            .choice("Obsidian", NightIcon.ofBlock(Blocks.OBSIDIAN, 0xFF6D28D9), "Obsidian block.")
                            .choice("Anchor", NightIcon.ofBlock(Blocks.RESPAWN_ANCHOR, 0xFFA855F7), "Respawn anchor.")
                            .choice("Crystal", NightIcon.ofItem(Items.END_CRYSTAL), "End crystal.")
                            .choice("Totem", NightIcon.ofItem(Items.TOTEM_OF_UNDYING), "Totem of undying.");
                    });
                });

                c.tab("tab_utility", "Utility", LucideIcon.ZAP, tab -> {
                    tab.card("cmp_sprint", "Auto Sprint", LucideIcon.FEATHER, card -> card
                        .subtitle("Keeps sprinting while you hold forward")
                        .summary("Automatically sprints whenever you walk forward.")
                        .enabled(true)
                        .pinned(true));
                    tab.card("cmp_fullbright", "Fullbright", LucideIcon.SUN, card -> card
                        .subtitle("Brightens dark caves and night lighting")
                        .summary("Raises gamma indoors and underground.")
                        .enabled(true)
                        .slider("cmp_fb_level", "Brightness", 100f, 25f, 100f, 5f, "%", 0, LucideIcon.SUN, "Target brightness level.", null));
                    tab.card("cmp_zoom", "Camera Zoom", NightIcon.ofItem(Items.SPYGLASS), card -> {
                        card.subtitle("Smooth scroll zoom without spyglass overlay")
                            .summary("Tap once to stay zoomed, or hold your bound key to zoom and release.")
                            .defaultBindMode(BindMode.AUTO)
                            .enabled(true);
                        card.slider("cmp_zoom_fov", "Zoom Factor", 4.0f, 1.5f, 10.0f, 0.5f, "x", 1, LucideIcon.SEARCH, "Default zoom magnification.", null);
                        card.toggle("cmp_zoom_smooth", "Smooth Camera", true, LucideIcon.FEATHER, "Dampens mouse movement while zoomed.", null);
                    });
                    tab.card("cmp_time", "Time Changer", LucideIcon.CLOCK, card -> card
                        .subtitle("Client side sky time override")
                        .summary("Sets the local sky time without affecting the server.")
                        .bindable(false)
                        .choice("Day", LucideIcon.SUN, "Bright midday sky.")
                        .choice("Sunset", LucideIcon.FLAME, "Warm evening light.")
                        .choice("Midnight", LucideIcon.SPARKLES, "Clear starlit night."));
                    tab.card("cmp_weather", "Weather Control", LucideIcon.WIND, card -> card
                        .subtitle("Clear rain or snow on your screen")
                        .summary("Overrides local weather particles and sky fog.")
                        .bindable(false)
                        .enabled(true));
                    tab.card("cmp_grass", "Better Grass", NightIcon.ofBlock(Blocks.GRASS_BLOCK, 0xFF4ADE80), card -> card
                        .subtitle("Connects grass textures on steep hills")
                        .summary("Blends grass side textures with neighbouring grass blocks.")
                        .bindable(false)
                        .enabled(true));
                });

                c.tab("tab_compact", "Compact Rows", LucideIcon.LAYERS, tab -> {
                    tab.layoutMode(TabLayoutMode.COMPACT_LIST)
                        .footerHint("Compact mode fits more items on screen using single row cards.");
                    tab.card("cmp_nametags", "Name Tags", LucideIcon.USER, card -> card.subtitle("Shows distance and health above players"));
                    tab.card("cmp_chat_time", "Chat Timestamps", LucideIcon.CLOCK, card -> card.subtitle("Adds a quiet time label before chat messages").bindable(false).enabled(true));
                    tab.card("cmp_borderless", "Hitbox Outlines", LucideIcon.CUBOID, card -> card.subtitle("Custom colour and thickness for F3+B entity boxes"));
                    tab.card("cmp_hud_hint", "HUD Layout", LucideIcon.LAYERS, card -> card
                        .subtitle("Move, resize, and change opacity of on screen widgets")
                        .toggleable(false)
                        .actionLabel("Edit HUD")
                        .onAction(() -> {
                            if (showcaseApp != null) showcaseApp.openHudEditor();
                        }));
                });
            })
            .category("showcase_overlays", "Overlays", LucideIcon.EYE, c -> {
                c.group("Mods & Options");
                c.tab("tab_hud_cards", "Widgets", LucideIcon.LAYERS, tab -> {
                    tab.card("ov_coords", "Coordinates", LucideIcon.COMPASS, card -> card
                        .subtitle("Live X, Y, Z position and facing direction")
                        .summary("Displays your block coordinates and cardinal direction on screen.")
                        .bindable(false)
                        .enabled(true));
                    tab.card("ov_armour", "Armour Status", NightIcon.ofItem(Items.DIAMOND_CHESTPLATE), card -> card
                        .subtitle("Shows equipped armour durability bars")
                        .summary("Displays your helmet, chestplate, leggings, and boots next to the hotbar.")
                        .bindable(false)
                        .enabled(true));
                    tab.card("ov_potions", "Active Effects", NightIcon.ofItem(Items.POTION), card -> card
                        .subtitle("Clean timer list for active status effects")
                        .summary("Shows remaining potion time without shifting inventory screens.")
                        .bindable(false));
                    tab.card("ov_open_editor", "Open HUD Editor", LucideIcon.FOCUS, card -> card
                        .subtitle("Drag widgets, snap to grid, and edit opacity")
                        .summary("Open the full screen HUD editor. Right click any widget to adjust opacity or size.")
                        .toggleable(false)
                        .actionLabel("Edit HUD")
                        .onAction(() -> {
                            if (showcaseApp != null) showcaseApp.openHudEditor();
                        }));
                });
            })
            .build();

        NightHudElement coordsElement = new NightHudElement(
            "nl_coords_pill", "Coordinates", LucideIcon.COMPASS,
            NightHudAnchor.BOTTOM_LEFT, 10f, -10f, true
        ) {
            private final NightControl.Toggle showDir = toggleSetting("nl_coords_dir", "Show Direction", true, null);
            private final NightControl.Toggle showBg = toggleSetting("nl_coords_bg", "Background", true, null);

            private String formatCoords() {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null) {
                    return showDir.get() ? "XYZ  0, 64, 0  •  N" : "XYZ  0, 64, 0";
                }
                String base = String.format(Locale.ROOT, "XYZ  %d, %d, %d", mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ());
                if (!showDir.get()) {
                    return base;
                }
                String dir = switch (mc.player.getDirection()) {
                    case NORTH -> "N";
                    case SOUTH -> "S";
                    case WEST -> "W";
                    case EAST -> "E";
                    default -> "";
                };
                return dir.isEmpty() ? base : (base + "  •  " + dir);
            }

            @Override
            public float measureWidth(NightTheme theme, boolean previewInEditor) {
                return SatoshiFont.width(formatCoords(), 5.3f, SatoshiWeight.SEMIBOLD) + 26.0f;
            }

            @Override
            public float measureHeight(NightTheme theme, boolean previewInEditor) {
                return 19.0f;
            }

            @Override
            public void renderContent(GuiGraphicsExtractor graphics, NightTheme theme, float w, float h, float alpha, boolean previewInEditor) {
                String posTxt = formatCoords();
                float r = Math.min(h * 0.5f, 8.5f * theme.cornerRadiusScale());
                if (showBg.get()) {
                    NightRender.drawGlassCard(
                        graphics, 0f, 0f, w, h, r,
                        theme.windowTopColor(Math.round(228f * alpha)),
                        theme.windowBottomColor(Math.round(240f * alpha)),
                        NightColor.argb(Math.round(48f * alpha), 220, 230, 248),
                        NightColor.argb(Math.round(20f * alpha), 200, 212, 236)
                    );
                }
                NightRender.drawIcon(graphics, LucideIcon.COMPASS, 6.5f, (h - 9.5f) * 0.5f, 9.5f, NightColor.multiplyAlpha(theme.accentColor(), alpha));
                SatoshiFont.draw(graphics, posTxt, 19.5f, (h - 5.3f) * 0.5f, 5.3f, TextGradient.silver(0.95f * alpha, theme), SatoshiWeight.SEMIBOLD);
            }
        };

        showcaseApp = NightApp.builder("nightlib-showcase", "NightLib")
            .openKey(InputConstants.KEY_RSHIFT)
            .layoutStyle(NightLayoutStyle.CLIENT)
            .catalog(showcaseCatalog)
            .searchPrompts(List.of("Search mods..."))
            .hudElement(NightHudElement.watermark(
                "nl_watermark",
                () -> showcaseCatalog.getText("demo_watermark_tag", "NightLib"),
                LucideIcon.SPARKLES
            ))
            .hudElement(NightHudElement.activeCardsList("nl_active_list", showcaseCatalog))
            .hudElement(coordsElement)
            .register();

        NightLib.LOGGER.info("NightLib demo registered (press Right Shift in game to open).");
    }
}

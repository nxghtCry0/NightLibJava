---
description: Build a multi-category, multi-tab NightLib feature suite with TabLayoutMode, NightSection, NightHeaderAccessory, NightBinding, and a custom NightDashboardProvider.
---

# Full Feature Suite

When your mod grows beyond a handful of toggles, NightLib gives you a full hierarchy — **Categories -> Tabs -> Cards -> Choices & Controls** — plus custom `NightSection` panels, live `NightHeaderAccessory` badges, two-way `NightBinding` hooks into your own config POJO, and an Overview dashboard.

## Architecture Overview

```text
NightApp (CLIENT or CLASSIC layout)
├── NightDashboardProvider (Overview screen — NightClientOverview or custom)
├── Category ("Combat", group = "Gameplay")
│   ├── Tab ("Targeting", TabLayoutMode.AUTO_GRID)
│   │   ├── topSection (optional NightSection banner)
│   │   └── Cards (toggles, choices, quickControl, sub-controls, headerAccessory)
│   └── Tab ("Compact", TabLayoutMode.COMPACT_LIST)
├── Category ("Visuals", group = "Gameplay")
│   └── Tab ("World", TabLayoutMode.TWO_COLUMN)
│       └── Cards (ColorPicker, RangeSlider, NightIcon.ofBlock / ofItem)
└── Category ("Settings", group = "Personalisation") — auto-added by NightApp
```

## Complete Multi-Tab Suite Recipe

This example binds directly to a custom `ModSettings` state object using `NightBinding.of(...)`, attaches a custom `NightSection` status banner to a tab, adds `NightHeaderAccessory` indicators to cards, uses multiple `TabLayoutMode` layouts, and supplies a custom `NightDashboardProvider`.

```java
package com.example.suitesample;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.NightApp;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.asset.NightIcon;
import dev.nightlib.bind.BindMode;
import dev.nightlib.model.NightBinding;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.model.NightControl;
import dev.nightlib.model.NightDashboardProvider;
import dev.nightlib.model.NightHeaderAccessory;
import dev.nightlib.model.NightHitRect;
import dev.nightlib.model.NightScreenActions;
import dev.nightlib.model.NightSection;
import dev.nightlib.model.NightSessionTracker;
import dev.nightlib.model.TabLayoutMode;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.NightCardStyle;
import dev.nightlib.theme.NightLayoutStyle;
import dev.nightlib.theme.NightTheme;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

public final class FeatureSuiteMod implements ClientModInitializer {
    public static final class ModSettings {
        public boolean showTooltips = true;
        public boolean debugOverlay = false;
        public float renderDistanceBoost = 1.25f;
        public int highlightColor = 0xCC3B82F6;
        public int secondaryColor = 0xCC2ED89A;
    }

    private static final ModSettings SETTINGS = new ModSettings();
    private static NightApp app;

    @Override
    public void onInitializeClient() {
        NightCatalog catalog = buildCatalog();

        app = NightApp.builder("feature-suite", "Feature Suite")
            .openKey(InputConstants.KEY_RSHIFT)
            .layoutStyle(NightLayoutStyle.CLIENT)
            .cardStyle(NightCardStyle.AUTO)
            .sidebarBrandTitle("SUITE")
            .sidebarSubtitle("Fabric 26.3")
            .panelSize(760f, 460f)
            .catalog(catalog)
            .dashboard(new SuiteDashboardProvider(catalog))
            .searchPrompts(List.of("Search modules...", "Try 'range' or 'compact'..."))
            .customizeUiConfig(cfg -> cfg
                .resizeBounds(560f, 960f, 360f, 660f)
                .saveToastMessage("Suite config saved")
                .onCardToggle((card, enabled) -> {
                    if ("mod_sprint".equals(card.id()) && !enabled) {
                        SETTINGS.debugOverlay = false;
                    }
                })
            )
            .register();
    }

    private static NightCatalog buildCatalog() {
        return NightCatalog.builder()
            .category("cat_gameplay", "Gameplay", LucideIcon.ZAP, cat -> {
                cat.group("Core Modules");

                // Tab 1: AUTO_GRID with a custom topSection banner and rich cards
                cat.tab("tab_movement", "Movement", LucideIcon.FEATHER, tab -> {
                    tab.layoutMode(TabLayoutMode.AUTO_GRID)
                        .topSection(new QuickStatusBanner())
                        .footerHint("Right-click any card to configure sub-options or pin it.");

                    tab.card("mod_sprint", "Smart Sprint", LucideIcon.FEATHER, card -> {
                        // Two-way NightBinding into your own POJO field
                        NightBinding<Boolean> debugBind = NightBinding.of(
                            () -> SETTINGS.debugOverlay,
                            val -> SETTINGS.debugOverlay = val
                        );
                        NightControl.RangeSlider stepRange = new NightControl.RangeSlider(
                            "sprint_delay", "Activation Delay", 25f, 80f, 0f, 200f, 5f,
                            "ms", 0, "Randomised delay window before sprinting resumes.", LucideIcon.CLOCK, null
                        ).tooltip("Drag both handles to set min and max delay.");

                        card.subtitle("Keeps sprint active across terrain changes")
                            .summary("Automatically resumes sprinting after knockback, water exits, or menu closes.")
                            .keywords("run speed movement auto")
                            .enabled(true)
                            .pinned(true)
                            .quickControl(stepRange)
                            .headerAccessory(NightHeaderAccessory.liveBadge(() ->
                                Math.round(stepRange.low()) + "-" + Math.round(stepRange.high()) + "ms"
                            ))
                            .choice("Legit", LucideIcon.SHIELD, "Only sprints while pressing forward.")
                            .choice("Omni", LucideIcon.WIND, "Maintains momentum in all horizontal directions.")
                            .choice("Burst", LucideIcon.ZAP, "Short sprint pulses for tight jumps.");

                        card.separator("sep_timing", "Timing", "Delay and responsiveness", LucideIcon.CLOCK);
                        card.control(stepRange.fullWidth(true));
                        card.toggleBound("sprint_debug", "Debug Telemetry", debugBind, LucideIcon.CPU, "Logs sprint transitions.");
                    });

                    tab.card("mod_zoom", "Spyglass Zoom", NightIcon.ofItem(Items.SPYGLASS), card -> {
                        card.subtitle("Smooth scroll zoom with hybrid bind mode")
                            .summary("Tap once to lock zoom, or hold the bound key and release to snap back.")
                            .defaultBindMode(BindMode.AUTO)
                            .enabled(true);

                        NightControl.Slider zoomMag = card.slider(
                            "zoom_mag", "Magnification", 4.0f, 1.5f, 12.0f, 0.5f,
                            "x", 1, LucideIcon.SEARCH, "Base zoom level.", null
                        ).formatter(v -> String.format(Locale.ROOT, "%.1fx FOV", v));

                        BooleanSupplier highZoom = () -> zoomMag.get() >= 6.0f;
                        card.toggle(
                            "zoom_cinematic", "Cinematic Dampening", true,
                            LucideIcon.EYE, "Only shown at 6.0x magnification or above.", null
                        ).visibleWhen(highZoom);
                    });
                });

                // Tab 2: COMPACT_LIST for dense single-row switches and action cards
                cat.tab("tab_utilities", "Utilities", LucideIcon.LAYERS, tab -> {
                    tab.layoutMode(TabLayoutMode.COMPACT_LIST)
                        .footerHint("Compact list packs more toggles into a single screen.");

                    tab.card("util_timestamps", "Chat Timestamps", LucideIcon.CLOCK, card -> card
                        .subtitle("Prefixes incoming chat lines with [HH:mm]")
                        .bindable(false)
                        .enabled(true)
                        .badgeText("QOL"));

                    tab.card("util_nametags", "Compact Nametags", LucideIcon.USER, card -> card
                        .subtitle("Shows player distance and hearts cleanly")
                        .badgeText("HUD"));

                    tab.card("util_open_hud", "Arrange HUD", LucideIcon.FOCUS, card -> card
                        .subtitle("Launch the full-screen drag-and-snap HUD editor")
                        .toggleable(false)
                        .actionLabel("Edit HUD")
                        .onAction(() -> {
                            if (app != null) {
                                app.openHudEditor();
                            }
                        }));
                });
            })
            .category("cat_visuals", "Visuals", LucideIcon.EYE, cat -> {
                cat.group("Core Modules");

                // Tab 3: TWO_COLUMN with dual color swatches and block/item icons
                cat.tab("tab_highlights", "Highlights", NightIcon.ofBlock(Blocks.AMETHYST_BLOCK, 0xFFA855F7), tab -> {
                    tab.layoutMode(TabLayoutMode.TWO_COLUMN);

                    tab.card("vis_outlines", "Block Outlines", NightIcon.ofBlock(Blocks.CRYING_OBSIDIAN, 0xFFA855F7), card -> {
                        card.subtitle("Custom colour pair for targeted block edges")
                            .summary("Click either swatch in the card detail view to edit colours and opacity.")
                            .headerAccessory(NightHeaderAccessory.dualColorSwatch(
                                t -> new int[]{SETTINGS.highlightColor, SETTINGS.secondaryColor}
                            ));

                        card.color("vis_primary_col", "Primary Edge", SETTINGS.highlightColor, true, LucideIcon.PALETTE, "Main outline colour.", col -> SETTINGS.highlightColor = col);
                        card.color("vis_secondary_col", "Secondary Edge", SETTINGS.secondaryColor, true, LucideIcon.DROPLET, "Secondary gradient colour.", col -> SETTINGS.secondaryColor = col);
                        card.select("vis_blend_mode", "Line Style", List.of("Solid", "Pulse", "Dual Gradient"), 2, LucideIcon.SPARKLES, "Edge rendering mode.", null);
                    });

                    tab.card("vis_blocks", "Tracked Blocks", NightIcon.ofItem(Items.END_CRYSTAL), card -> {
                        card.subtitle("Choose which block family to highlight")
                            .toggleable(false)
                            .choice("Obsidian", NightIcon.ofBlock(Blocks.OBSIDIAN, 0xFF6D28D9), "Standard obsidian.")
                            .choice("Anchor", NightIcon.ofBlock(Blocks.RESPAWN_ANCHOR, 0xFFA855F7), "Respawn anchors.")
                            .choice("Diamond", NightIcon.ofBlock(Blocks.DIAMOND_ORE, 0xFF22D3EE), "Diamond ore veins.");

                        NightBinding<Float> distBind = NightBinding.of(
                            () -> SETTINGS.renderDistanceBoost,
                            v -> SETTINGS.renderDistanceBoost = v
                        );
                        card.control(new NightControl.Slider(
                            "vis_dist_boost", "Distance Scale", distBind,
                            0.5f, 3.0f, 0.25f, "x", 2,
                            "Scales highlight visibility distance.",
                            LucideIcon.COMPASS
                        ));
                    });
                });
            })
            .build();
    }

    /**
     * Custom NightSection rendered above the card grid in the Movement tab.
     */
    private static final class QuickStatusBanner implements NightSection {
        private NightHitRect actionBtn = NightHitRect.EMPTY;

        @Override
        public float measureHeight(MeasureContext context) {
            return 34.0f;
        }

        @Override
        public void render(RenderContext ctx) {
            GuiGraphicsExtractor graphics = ctx.graphics();
            NightTheme theme = ctx.theme();
            float x = ctx.areaX();
            float y = ctx.startY();
            float w = ctx.areaW();
            float h = 30.0f;
            float r = 9.0f * theme.cornerRadiusScale();

            NightRender.drawThemedGlassCard(
                graphics, x, y, w, h, r,
                34f, 18f, 56f, 24f,
                ctx.alpha(), 0.25f, 0f, theme
            );
            NightRender.drawIcon(
                graphics, LucideIcon.SPARKLES,
                x + 10f, y + (h - 10f) * 0.5f, 10f,
                NightColor.multiplyAlpha(theme.accentColor(), ctx.alpha())
            );
            SatoshiFont.draw(
                graphics,
                "Movement Suite Active  •  Right-click any card for fine controls",
                x + 25f, y + (h - 5.4f) * 0.5f, 5.4f,
                TextGradient.silver(0.95f * ctx.alpha(), theme),
                SatoshiWeight.MEDIUM
            );

            float btnW = 62f;
            float btnH = 18f;
            actionBtn = new NightHitRect(x + w - btnW - 8f, y + (h - btnH) * 0.5f, btnW, btnH);
            boolean hov = ctx.interactive() && actionBtn.contains(ctx.mouseX(), ctx.mouseY());
            NightRender.drawThemedGlassCard(
                graphics, actionBtn.x(), actionBtn.y(), actionBtn.w(), actionBtn.h(), 6f,
                36f, 20f, 58f, 26f, ctx.alpha(), hov ? 0.55f : 0.2f, hov ? 1f : 0f, theme
            );
            SatoshiFont.drawCentered(
                graphics, "Save Now",
                actionBtn.centerX(), actionBtn.y() + (btnH - 4.8f) * 0.5f, 4.8f,
                TextGradient.accent(ctx.alpha(), theme.accentColor(), theme),
                SatoshiWeight.SEMIBOLD
            );
        }

        @Override
        public boolean onMouseClicked(NightScreenActions actions, float localX, float localY, int button) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && actionBtn.contains(localX, localY)) {
                actions.triggerAutoSave();
                actions.showToast("Configuration saved");
                actions.sounds().playNotify();
                actions.spawnRipple(localX, localY);
                return true;
            }
            return false;
        }

        @Override
        public void clearHitboxes() {
            actionBtn = NightHitRect.EMPTY;
        }
    }

    /**
     * Custom NightDashboardProvider replacing the default NightClientOverview.
     */
    private static final class SuiteDashboardProvider implements NightDashboardProvider {
        private final NightCatalog catalog;

        SuiteDashboardProvider(NightCatalog catalog) {
            this.catalog = catalog;
        }

        @Override
        public boolean hasActiveStatus() {
            return catalog.activeCardCount() > 0;
        }

        @Override
        public Snapshot buildSnapshot(Minecraft mc) {
            String playerName = (mc != null && mc.getUser() != null) ? mc.getUser().getName() : "Player";
            int active = catalog.activeCardCount();
            int total = Math.max(1, catalog.toggleableCardCount());
            float activeRatio = (float) active / (float) total;

            LocationBadge location = NightSessionTracker.isInWorld()
                ? new LocationBadge(
                    "XYZ " + NightSessionTracker.lastBlockX() + ", " + NightSessionTracker.lastBlockY() + ", " + NightSessionTracker.lastBlockZ(),
                    NightSessionTracker.lastBlockX() + " " + NightSessionTracker.lastBlockY() + " " + NightSessionTracker.lastBlockZ(),
                    NightSessionTracker.currentDimension() + "  •  " + NightSessionTracker.currentBiome()
                )
                : null;

            List<StatCard> stats = List.of(
                new StatCard("Active Modules", active + " / " + total, "Currently enabled", activeRatio, LucideIcon.ZAP),
                new StatCard("Distance", NightSessionTracker.formatMetres(NightSessionTracker.totalMetres()), "Session travel", 0.5f, LucideIcon.FOOTPRINTS),
                new StatCard("Biomes", NightSessionTracker.visitedBiomeCount() + " Visited", NightSessionTracker.elevationSummary(), Math.clamp(NightSessionTracker.visitedBiomeCount() / 8.0f, 0f, 1f), LucideIcon.GLOBE),
                new StatCard("Session", NightSessionTracker.formatDuration(NightSessionTracker.sessionSeconds()), "Time online", 0.75f, LucideIcon.CLOCK)
            );

            long now = System.currentTimeMillis();
            List<ActivityItem> activity = NightSessionTracker.recentActivity(4).stream()
                .map(e -> new ActivityItem(e.title(), e.detail(), e.formatTimeAgo(now), e.icon()))
                .toList();

            List<DashboardAction> actions = List.of(
                new DashboardAction("Edit HUD", "Position screen overlays", LucideIcon.LAYERS, false, false, (act, lx, ly) -> act.openHudEditor()),
                new DashboardAction("Save All", "Flush config to disk", LucideIcon.SAVE, false, false, (act, lx, ly) -> {
                    act.triggerAutoSave();
                    act.showToast("Saved Feature Suite");
                    act.sounds().playNotify();
                }),
                new DashboardAction("Disable All", "Turn off every module", LucideIcon.POWER, false, true, (act, lx, ly) -> {
                    int off = catalog.disableMatching(c -> !c.id().startsWith("nl_"));
                    act.showToast("Disabled " + off + " modules");
                })
            );

            return new Snapshot(
                playerName,
                "Feature Suite  •  " + NightSessionTracker.currentWorldName(),
                active + " Active",
                location,
                stats,
                activity,
                actions,
                true
            );
        }
    }
}
```

## Choosing a `TabLayoutMode`

Each `NightTab` can pick its own layout mode via `tab.layoutMode(...)`:

| `TabLayoutMode` | Behavior | Best For |
| --- | --- | --- |
| `TabLayoutMode.AUTO_GRID` | Responsive grid (default) adapting columns to panel width | General module tabs |
| `TabLayoutMode.TWO_COLUMN` | Fixed 2-column card grid | Rich cards with sliders/color pickers |
| `TabLayoutMode.THREE_COLUMN` | Fixed 3-column card grid | Compact visual tiles on wide panels |
| `TabLayoutMode.SINGLE_COLUMN` | Full-width stacked cards | Detailed forms and long descriptions |
| `TabLayoutMode.COMPACT_LIST` | Dense single-row horizontal list items | Large lists of simple toggles and actions |

## Using the Built-In `NightClientOverview`

You do not have to write a custom `NightDashboardProvider` unless you want custom stats or branding. `NightApp` already attaches `NightClientOverview` by default (`includeOverview(true)`). If you are assembling `NightUiConfig` manually, wire it in one line:

```java
import dev.nightlib.screen.NightClientOverview;
import dev.nightlib.screen.NightUiConfig;

NightUiConfig uiConfig = NightUiConfig.builder(catalog)
    .dashboard(new NightClientOverview(catalog, configStore::save))
    .build();
```

`NightClientOverview` automatically reads `NightSessionTracker` (ticked every client tick on `ClientTickEvents.END_CLIENT_TICK` by `NightLibClient`), displays live coordinates with click-to-copy, session distance, explored biomes, jumps/swings, world day/time, pinned & active quick cards, recent activity, and quick action buttons (`Copy Coords`, `Edit HUD`, `Save Setup`, `Turn All Off`).

## Sharing a Control Across Cards

Use `NightCatalogBuilder#sharedToggle` or `sharedSlider` when the same control should appear inside more than one card and stay synchronized:

```java
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.model.NightCatalogBuilder;
import dev.nightlib.model.NightControl;

NightCatalogBuilder builder = NightCatalog.builder();
NightControl.Toggle masterDebug = builder.sharedToggle(
    "shared_debug_boxes",
    "Show Debug Bounds",
    false,
    LucideIcon.CUBOID,
    "Draws bounding volumes for active visual modules.",
    null
);

NightCatalog sharedCatalog = builder.category("visuals", "Visuals", LucideIcon.EYE, cat -> cat
    .tab("main", "Main", tab -> {
        tab.card("card_a", "Entity ESP", LucideIcon.USER, card -> card.control(masterDebug));
        tab.card("card_b", "Storage ESP", LucideIcon.BOX, card -> card.control(masterDebug));
    })
).build();
```

{% hint style="info" %}
`NightCatalog` indexes every card and control by unique string `id`. Keep IDs globally unique across categories and tabs (except when intentionally reusing the exact same shared `NightControl` instance).
{% endhint %}

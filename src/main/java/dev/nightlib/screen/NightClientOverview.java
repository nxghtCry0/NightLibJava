// src/main/java/dev/nightlib/screen/NightClientOverview.java
package dev.nightlib.screen;

import dev.nightlib.asset.LucideIcon;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.model.NightDashboardProvider;
import dev.nightlib.model.NightSessionTracker;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class NightClientOverview implements NightDashboardProvider {
    private final NightCatalog catalog;
    private final Runnable onSave;

    public NightClientOverview(NightCatalog catalog, Runnable onSave) {
        this.catalog = catalog;
        this.onSave = onSave;
    }

    @Override
    public boolean hasActiveStatus() {
        return NightSessionTracker.isInWorld() || (catalog != null && catalog.activeCardCount() > 0);
    }

    @Override
    public Snapshot buildSnapshot(Minecraft mc) {
        String user = (mc != null && mc.getUser() != null) ? mc.getUser().getName() : "Player";
        boolean inWorld = mc != null && mc.player != null && mc.level != null;
        boolean visited = NightSessionTracker.hasVisitedWorld();

        String subtitle;
        LocationBadge location;

        if (inWorld) {
            int x = NightSessionTracker.lastBlockX();
            int y = NightSessionTracker.lastBlockY();
            int z = NightSessionTracker.lastBlockZ();
            String facing = NightSessionTracker.lastFacing();
            String dim = NightSessionTracker.currentDimension();
            String biome = NightSessionTracker.currentBiome();
            String worldName = NightSessionTracker.currentWorldName();

            subtitle = worldName + "  •  " + dim + (!"Unknown".equals(biome) ? " (" + biome + ")" : "");
            String coordsLabel = "XYZ  " + x + ", " + y + ", " + z + "  •  " + facing;
            String clipText = x + " " + y + " " + z + " (" + dim + ")";
            String healthStr = Math.round(NightSessionTracker.lastHealth()) + " HP";
            String speedStr = String.format(Locale.ROOT, "%.1f m/s", NightSessionTracker.smoothedSpeedMps());
            String subDetail = "Lvl " + NightSessionTracker.lastXpLevel() + "  •  " + healthStr + "  •  " + speedStr;
            location = new LocationBadge(coordsLabel, clipText, subDetail);
        } else if (visited) {
            int x = NightSessionTracker.lastBlockX();
            int y = NightSessionTracker.lastBlockY();
            int z = NightSessionTracker.lastBlockZ();
            String dim = NightSessionTracker.currentDimension();
            subtitle = "In Main Menu  •  Last in " + dim;
            location = new LocationBadge(
                "Last XYZ  " + x + ", " + y + ", " + z,
                x + " " + y + " " + z + " (" + dim + ")",
                "Click to copy last coordinates"
            );
        } else {
            subtitle = "In Main Menu  •  Join a world to track coordinates and progress";
            location = new LocationBadge("Not in a world yet", "", "Coordinates appear here once you spawn");
        }

        long sessionSec = NightSessionTracker.sessionSeconds();
        long worldSec = NightSessionTracker.inWorldSeconds();
        String badge = "Session " + NightSessionTracker.formatDuration(sessionSec);

        double totalDist = NightSessionTracker.totalMetres();
        double walkM = NightSessionTracker.walkedMetres();
        double sprintM = NightSessionTracker.sprintedMetres();
        float distProg = totalDist <= 0.5
            ? 0.0f
            : (float) Math.clamp(totalDist < 1000.0 ? (totalDist / 1000.0) : ((totalDist % 5000.0) / 5000.0), 0.06, 1.0);
        String distDetail = totalDist < 1.0
            ? "Walk, sprint, or fly in a world"
            : (NightSessionTracker.formatMetres(walkM) + " walk  •  " + NightSessionTracker.formatMetres(sprintM) + " sprint");

        int biomes = NightSessionTracker.visitedBiomeCount();
        String exploreVal = biomes == 1 ? "1 Biome" : (biomes + " Biomes");
        String exploreDetail = NightSessionTracker.elevationSummary();
        float exploreProg = Math.clamp(biomes / 8.0f, biomes > 0 ? 0.12f : 0.0f, 1.0f);

        int swings = NightSessionTracker.swingCount();
        int jumps = NightSessionTracker.jumpCount();
        int totalActs = swings + jumps;
        String actVal = totalActs == 1 ? "1 Action" : (totalActs + " Actions");
        String actDetail = swings + (swings == 1 ? " swing  •  " : " swings  •  ") + jumps + (jumps == 1 ? " jump" : " jumps");
        float actProg = Math.clamp(totalActs / 200.0f, totalActs > 0 ? 0.08f : 0.0f, 1.0f);

        String timeVal = inWorld || visited
            ? ("Day " + NightSessionTracker.currentWorldDay())
            : NightSessionTracker.formatDuration(sessionSec);
        String timeDetail = inWorld
            ? (NightSessionTracker.formatClockTime(NightSessionTracker.currentDayTicks()) + " in game  •  " + NightSessionTracker.formatDuration(worldSec) + " played")
            : (worldSec > 0 ? (NightSessionTracker.formatDuration(worldSec) + " spent in worlds") : "Menu session time");
        float dayProg = inWorld
            ? Math.clamp(NightSessionTracker.currentDayTicks() / 24000.0f, 0.05f, 1.0f)
            : Math.clamp(sessionSec / 1800.0f, 0.05f, 1.0f);

        List<StatCard> stats = List.of(
            new StatCard("Distance", NightSessionTracker.formatMetres(totalDist), distDetail, distProg, LucideIcon.FOOTPRINTS),
            new StatCard("Explored", exploreVal, exploreDetail, exploreProg, LucideIcon.GLOBE),
            new StatCard("Activity", actVal, actDetail, actProg, LucideIcon.HAND),
            new StatCard("World Time", timeVal, timeDetail, dayProg, LucideIcon.CLOCK)
        );

        long nowMs = System.currentTimeMillis();
        List<NightSessionTracker.ActivityEntry> rawActivity = NightSessionTracker.recentActivity(5);
        List<ActivityItem> activityItems = new ArrayList<>(rawActivity.size());
        for (NightSessionTracker.ActivityEntry entry : rawActivity) {
            activityItems.add(new ActivityItem(
                entry.title(),
                entry.detail(),
                entry.formatTimeAgo(nowMs),
                entry.icon()
            ));
        }

        List<DashboardAction> actions = new ArrayList<>();
        if (inWorld || visited) {
            String copyClip = location.clipboardText();
            actions.add(new DashboardAction(
                "Copy Coords",
                inWorld ? ("Copy XYZ " + NightSessionTracker.lastBlockX() + ", " + NightSessionTracker.lastBlockY() + ", " + NightSessionTracker.lastBlockZ()) : "Copy last position",
                LucideIcon.COMPASS,
                false,
                false,
                (act, lx, ly) -> {
                    if (!copyClip.isEmpty()) {
                        Minecraft.getInstance().keyboardHandler.setClipboard(copyClip);
                        act.showToast("Copied " + copyClip);
                        act.sounds().playNotify();
                    }
                }
            ));
        }
        actions.add(new DashboardAction(
            "Edit HUD",
            "Arrange and fade screen widgets",
            LucideIcon.LAYERS,
            false,
            false,
            (act, lx, ly) -> act.openHudEditor()
        ));
        if (onSave != null) {
            actions.add(new DashboardAction(
                "Save Setup",
                "Write settings & profiles to disk",
                LucideIcon.SAVE,
                false,
                false,
                (act, lx, ly) -> {
                    onSave.run();
                    NightSessionTracker.recordEvent("Saved configuration", "Settings written to disk", LucideIcon.SAVE);
                    act.showToast("Settings saved");
                    act.sounds().playNotify();
                }
            ));
        }
        if (catalog != null) {
            actions.add(new DashboardAction(
                "Turn All Off",
                "Disable active mods",
                LucideIcon.POWER,
                false,
                true,
                (act, lx, ly) -> {
                    int off = catalog.disableMatching(c -> !c.id().startsWith("nl_"));
                    if (off > 0) {
                        NightSessionTracker.recordEvent("Turned off " + off + (off == 1 ? " mod" : " mods"), "Quick reset from Overview", LucideIcon.POWER);
                    }
                    act.showToast("Turned off " + off + (off == 1 ? " card" : " cards"));
                }
            ));
        }

        return new Snapshot(
            user,
            subtitle,
            badge,
            location,
            stats,
            activityItems,
            actions,
            true
        );
    }
}

// src/main/java/dev/nightlib/model/NightDashboardProvider.java
package dev.nightlib.model;

import dev.nightlib.asset.NightIcon;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.util.List;

public interface NightDashboardProvider {
    @FunctionalInterface
    interface ActionHandler {
        void onClick(NightScreenActions actions, float localX, float localY);
    }

    record LocationBadge(
        String coordsLabel,
        String clipboardText,
        String subDetail
    ) {}

    record StatCard(
        String label,
        String value,
        String detail,
        float progress,
        NightIcon icon
    ) {}

    record ActivityItem(
        String title,
        String detail,
        String timeAgo,
        NightIcon icon
    ) {}

    record DashboardAction(
        String title,
        String subtitle,
        NightIcon icon,
        boolean active,
        boolean danger,
        ActionHandler onClick
    ) {}

    record Snapshot(
        String title,
        String subtitle,
        String badgeText,
        LocationBadge location,
        List<StatCard> stats,
        List<ActivityItem> recentActivity,
        List<DashboardAction> actions,
        boolean showPinnedAndActive
    ) {
        public Snapshot(
            String title,
            String subtitle,
            String badgeText,
            List<StatCard> stats,
            List<DashboardAction> actions
        ) {
            this(title, subtitle, badgeText, null, stats, List.of(), actions, true);
        }
    }

    default Identifier avatarSkin(Minecraft mc) {
        return null;
    }

    default boolean hasActiveStatus() {
        return false;
    }

    Snapshot buildSnapshot(Minecraft mc);
}

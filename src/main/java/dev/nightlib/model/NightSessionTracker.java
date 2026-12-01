// src/main/java/dev/nightlib/model/NightSessionTracker.java
package dev.nightlib.model;

import dev.nightlib.asset.LucideIcon;
import dev.nightlib.asset.NightIcon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class NightSessionTracker {
    public record ActivityEntry(String title, String detail, NightIcon icon, long timestampMillis) {
        public String formatTimeAgo(long nowMillis) {
            long sec = Math.max(0L, (nowMillis - timestampMillis) / 1000L);
            if (sec < 10L) return "Just now";
            if (sec < 60L) return sec + "s ago";
            long min = sec / 60L;
            if (min < 60L) return min + "m ago";
            long hr = min / 60L;
            return hr + "h " + (min % 60L) + "m ago";
        }
    }

    private static final long SESSION_START_MS = System.currentTimeMillis();
    private static final int MAX_ACTIVITY = 12;

    private static long inWorldTicks = 0L;
    private static boolean hasPositionSample = false;
    private static boolean wasInWorld = false;
    private static double prevX;
    private static double prevY;
    private static double prevZ;
    private static boolean prevOnGround = true;
    private static boolean prevSwinging = false;
    private static String prevDimensionKey = "";

    private static boolean hasVisitedWorld = false;
    private static int lastBlockX = 0;
    private static int lastBlockY = 64;
    private static int lastBlockZ = 0;
    private static String lastFacing = "North";
    private static String currentDimension = "Overworld";
    private static String currentBiome = "Unknown";
    private static String currentWorldName = "In Main Menu";
    private static long currentWorldDay = 1L;
    private static long currentDayTicks = 0L;
    private static double smoothedSpeedMps = 0.0;
    private static float lastHealth = 20.0f;
    private static int lastFood = 20;
    private static int lastXpLevel = 0;

    private static double walkedMetres = 0.0;
    private static double sprintedMetres = 0.0;
    private static double otherMetres = 0.0;
    private static double nextDistanceMilestone = 500.0;

    private static int jumpCount = 0;
    private static int swingCount = 0;
    private static int worldsJoined = 0;
    private static int highestY = Integer.MIN_VALUE;
    private static int lowestY = Integer.MAX_VALUE;
    private static boolean loggedDeepCave = false;
    private static boolean loggedHighPeak = false;

    private static final Set<String> visitedBiomes = new LinkedHashSet<>();
    private static final Set<String> visitedDimensions = new LinkedHashSet<>();
    private static final Deque<ActivityEntry> activityLog = new ArrayDeque<>();

    private NightSessionTracker() {
    }

    public static synchronized void tick(Minecraft mc) {
        if (mc == null) {
            return;
        }
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;

        if (player == null || level == null) {
            if (wasInWorld) {
                wasInWorld = false;
                hasPositionSample = false;
                smoothedSpeedMps = 0.0;
                currentWorldName = "In Main Menu";
            }
            return;
        }

        inWorldTicks++;
        hasVisitedWorld = true;

        String dimPath = level.dimension().identifier().getPath();
        String dimLabel = formatDimensionName(dimPath);
        currentDimension = dimLabel;
        visitedDimensions.add(dimLabel);

        String worldLabel = resolveWorldLabel(mc);
        currentWorldName = worldLabel;

        int bx = player.getBlockX();
        int by = player.getBlockY();
        int bz = player.getBlockZ();
        lastBlockX = bx;
        lastBlockY = by;
        lastBlockZ = bz;
        lastFacing = switch (player.getDirection()) {
            case NORTH -> "North";
            case SOUTH -> "South";
            case WEST -> "West";
            case EAST -> "East";
            default -> "Up";
        };

        lastHealth = player.getHealth();
        lastFood = player.getFoodData().getFoodLevel();
        lastXpLevel = player.experienceLevel;

        long gameTime = level.getLevelData().getGameTime();
        currentWorldDay = Math.max(1L, (gameTime / 24000L) + 1L);
        currentDayTicks = Math.floorMod(gameTime, 24000L);

        if (!wasInWorld) {
            wasInWorld = true;
            worldsJoined++;
            prevDimensionKey = dimPath;
            pushActivityInternal("Joined " + worldLabel, dimLabel + "  •  XYZ " + bx + ", " + by + ", " + bz, LucideIcon.GLOBE);
        } else if (!dimPath.equals(prevDimensionKey)) {
            prevDimensionKey = dimPath;
            hasPositionSample = false;
            pushActivityInternal("Entered " + dimLabel, "XYZ " + bx + ", " + by + ", " + bz, LucideIcon.PORTAL_ARROW);
        }

        if (by > highestY) {
            highestY = by;
            if (by >= 160 && !loggedHighPeak) {
                loggedHighPeak = true;
                pushActivityInternal("Climbed to Y " + by, "High altitude in " + dimLabel, LucideIcon.COMPASS);
            }
        }
        if (by < lowestY) {
            lowestY = by;
            if (by <= -32 && !loggedDeepCave) {
                loggedDeepCave = true;
                pushActivityInternal("Reached Deepslate at Y " + by, "Deep underground in " + dimLabel, LucideIcon.CUBOID);
            }
        }

        if ((inWorldTicks % 20L) == 1L) {
            try {
                BlockPos pos = new BlockPos(bx, by, bz);
                Holder<Biome> biomeHolder = level.getBiome(pos);
                String biomeName = biomeHolder.unwrapKey()
                    .map(k -> formatSnakeCase(k.identifier().getPath()))
                    .orElse("Unknown");
                currentBiome = biomeName;
                if (!"Unknown".equals(biomeName) && visitedBiomes.add(biomeName)) {
                    if (visitedBiomes.size() == 1 || visitedBiomes.size() <= 6 || (visitedBiomes.size() % 3 == 0)) {
                        pushActivityInternal(
                            "Visited " + biomeName,
                            visitedBiomes.size() + (visitedBiomes.size() == 1 ? " biome explored" : " biomes explored"),
                            LucideIcon.COMPASS
                        );
                    }
                }
            } catch (Exception ignored) {
            }
        }

        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        if (hasPositionSample) {
            double dx = x - prevX;
            double dy = y - prevY;
            double dz = z - prevZ;
            double horizDist = Math.hypot(dx, dz);
            double fullDist = Math.sqrt(dx * dx + dy * dy + dz * dz);

            if (fullDist < 18.0) {
                double instSpeed = horizDist * 20.0;
                smoothedSpeedMps = smoothedSpeedMps * 0.80 + instSpeed * 0.20;

                if (horizDist > 0.003) {
                    if (!player.onGround() || player.isSwimming()) {
                        otherMetres += fullDist;
                    } else if (player.isSprinting()) {
                        sprintedMetres += horizDist;
                    } else {
                        walkedMetres += horizDist;
                    }

                    double total = totalMetres();
                    if (total >= nextDistanceMilestone) {
                        pushActivityInternal(
                            "Travelled " + formatMetres(nextDistanceMilestone),
                            dimLabel + " session distance",
                            LucideIcon.FOOTPRINTS
                        );
                        if (nextDistanceMilestone < 1000.0) {
                            nextDistanceMilestone = 1000.0;
                        } else if (nextDistanceMilestone < 2500.0) {
                            nextDistanceMilestone = 2500.0;
                        } else {
                            nextDistanceMilestone += 2500.0;
                        }
                    }
                }
            } else {
                smoothedSpeedMps = 0.0;
            }

            if (prevOnGround && !player.onGround() && dy > 0.16) {
                jumpCount++;
            }
        } else {
            hasPositionSample = true;
        }

        boolean swingingNow = player.isSwinging();
        if (swingingNow && !prevSwinging) {
            swingCount++;
        }

        prevX = x;
        prevY = y;
        prevZ = z;
        prevOnGround = player.onGround();
        prevSwinging = swingingNow;
    }

    public static synchronized void recordEvent(String title, String detail, NightIcon icon) {
        if (title == null || title.isBlank()) {
            return;
        }
        pushActivityInternal(title, detail != null ? detail : "", icon != null ? icon : LucideIcon.CHECK);
    }

    private static void pushActivityInternal(String title, String detail, NightIcon icon) {
        long now = System.currentTimeMillis();
        ActivityEntry head = activityLog.peekFirst();
        if (head != null && head.title.equals(title) && (now - head.timestampMillis) < 4000L) {
            activityLog.pollFirst();
        }
        activityLog.addFirst(new ActivityEntry(title, detail, icon, now));
        while (activityLog.size() > MAX_ACTIVITY) {
            activityLog.removeLast();
        }
    }

    public static synchronized List<ActivityEntry> recentActivity(int limit) {
        List<ActivityEntry> out = new ArrayList<>(Math.min(limit, activityLog.size()));
        int i = 0;
        for (ActivityEntry e : activityLog) {
            if (i++ >= limit) break;
            out.add(e);
        }
        return out;
    }

    public static long sessionSeconds() {
        return Math.max(0L, (System.currentTimeMillis() - SESSION_START_MS) / 1000L);
    }

    public static synchronized long inWorldSeconds() {
        return inWorldTicks / 20L;
    }

    public static synchronized boolean isInWorld() {
        return wasInWorld;
    }

    public static synchronized boolean hasVisitedWorld() {
        return hasVisitedWorld;
    }

    public static synchronized int lastBlockX() { return lastBlockX; }
    public static synchronized int lastBlockY() { return lastBlockY; }
    public static synchronized int lastBlockZ() { return lastBlockZ; }
    public static synchronized String lastFacing() { return lastFacing; }
    public static synchronized String currentDimension() { return currentDimension; }
    public static synchronized String currentBiome() { return currentBiome; }
    public static synchronized String currentWorldName() { return currentWorldName; }
    public static synchronized long currentWorldDay() { return currentWorldDay; }
    public static synchronized long currentDayTicks() { return currentDayTicks; }
    public static synchronized double smoothedSpeedMps() { return smoothedSpeedMps; }
    public static synchronized float lastHealth() { return lastHealth; }
    public static synchronized int lastFood() { return lastFood; }
    public static synchronized int lastXpLevel() { return lastXpLevel; }

    public static synchronized double walkedMetres() { return walkedMetres; }
    public static synchronized double sprintedMetres() { return sprintedMetres; }
    public static synchronized double otherMetres() { return otherMetres; }
    public static synchronized double totalMetres() { return walkedMetres + sprintedMetres + otherMetres; }

    public static synchronized int jumpCount() { return jumpCount; }
    public static synchronized int swingCount() { return swingCount; }
    public static synchronized int worldsJoined() { return worldsJoined; }
    public static synchronized int visitedBiomeCount() { return visitedBiomes.size(); }
    public static synchronized int visitedDimensionCount() { return visitedDimensions.size(); }

    public static synchronized String elevationSummary() {
        if (highestY == Integer.MIN_VALUE || lowestY == Integer.MAX_VALUE) {
            return "No terrain recorded yet";
        }
        return "Y " + lowestY + " to Y " + highestY;
    }

    public static String formatDuration(long totalSeconds) {
        if (totalSeconds < 60L) {
            return totalSeconds + "s";
        }
        long mins = totalSeconds / 60L;
        long secs = totalSeconds % 60L;
        if (mins < 60L) {
            return mins + "m " + String.format(Locale.ROOT, "%02ds", secs);
        }
        long hrs = mins / 60L;
        long remMins = mins % 60L;
        return hrs + "h " + remMins + "m";
    }

    public static String formatMetres(double metres) {
        if (metres < 1000.0) {
            return Math.round(metres) + " m";
        }
        return String.format(Locale.ROOT, "%.2f km", metres / 1000.0);
    }

    public static String formatClockTime(long dayTicks) {
        long hours = ((dayTicks / 1000L) + 6L) % 24L;
        long minutes = (dayTicks % 1000L) * 60L / 1000L;
        return String.format(Locale.ROOT, "%02d:%02d", hours, minutes);
    }

    private static String resolveWorldLabel(Minecraft mc) {
        ServerData server = mc.getCurrentServer();
        if (server != null) {
            if (server.name != null && !server.name.isBlank() && !"Minecraft Server".equalsIgnoreCase(server.name)) {
                return server.name;
            }
            if (server.ip != null && !server.ip.isBlank()) {
                return server.ip;
            }
            return "Multiplayer";
        }
        if (mc.hasSingleplayerServer()) {
            IntegratedServer sp = mc.getSingleplayerServer();
            if (sp != null && sp.getWorldData() != null) {
                String lvlName = sp.getWorldData().getLevelName();
                if (lvlName != null && !lvlName.isBlank()) {
                    return lvlName;
                }
            }
            return "Singleplayer";
        }
        return "Local World";
    }

    private static String formatDimensionName(String path) {
        if (path == null || path.isEmpty()) return "Overworld";
        return switch (path) {
            case "overworld" -> "Overworld";
            case "the_nether" -> "The Nether";
            case "the_end" -> "The End";
            default -> formatSnakeCase(path);
        };
    }

    private static String formatSnakeCase(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        String[] parts = raw.split("_");
        StringBuilder sb = new StringBuilder(raw.length() + 4);
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1).toLowerCase(Locale.ROOT));
            }
        }
        return sb.toString();
    }
}

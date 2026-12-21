package net.structureradar;

import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

/**
 * Counts how far you have moved since you started a trip, and how much of an
 * optional goal distance is left. Only horizontal movement counts.
 */
final class TripTracker {
    /** A single-tick jump bigger than this is a teleport or warp, not walking, so it is ignored. */
    private static final double TELEPORT_JUMP = 100.0D;

    private static boolean active = false;
    private static int goal = 0;
    private static String dimension = "";
    private static double startX;
    private static double startZ;
    private static double lastX;
    private static double lastZ;
    private static double traveled;

    private TripTracker() {
    }

    static boolean active() {
        return active;
    }

    static int goal() {
        return goal;
    }

    static void start(MinecraftClient client, int goalBlocks) {
        if (client.player == null || client.world == null) {
            return;
        }
        active = true;
        goal = goalBlocks;
        traveled = 0.0D;
        dimension = client.world.getRegistryKey().getValue().toString();
        startX = client.player.getX();
        startZ = client.player.getZ();
        lastX = startX;
        lastZ = startZ;
    }

    static void stop() {
        active = false;
    }

    static void tick(MinecraftClient client) {
        if (!active || client.player == null || client.world == null) {
            return;
        }

        double x = client.player.getX();
        double z = client.player.getZ();
        String currentDimension = client.world.getRegistryKey().getValue().toString();

        if (!currentDimension.equals(dimension)) {
            // Changed dimension: measure from here instead.
            dimension = currentDimension;
            startX = x;
            startZ = z;
            lastX = x;
            lastZ = z;
            return;
        }

        double step = Math.hypot(x - lastX, z - lastZ);
        if (step < TELEPORT_JUMP) {
            traveled += step;
        }
        lastX = x;
        lastZ = z;
    }

    /** Lines to show on the HUD or in chat. */
    static List<String> lines(MinecraftClient client) {
        List<String> lines = new ArrayList<>();
        if (!active || client.player == null) {
            return lines;
        }

        double fromStart = Math.hypot(client.player.getX() - startX, client.player.getZ() - startZ);
        lines.add("Trip: " + Math.round(traveled) + " traveled, " + Math.round(fromStart) + " from start");
        if (goal > 0) {
            double left = Math.max(0.0D, goal - fromStart);
            if (left <= 0.0D) {
                lines.add("Goal " + goal + ": reached!");
            } else {
                lines.add("Goal " + goal + ": " + Math.round(left) + " blocks left");
            }
        }
        return lines;
    }
}

package net.structureradar;

import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Remembers every structure found this session. Only used from the client thread. */
final class StructureStore {
    static final class Entry {
        final StructureType type;
        final String dimension;
        double x;
        double y;
        double z;
        int hits = 1;

        Entry(StructureType type, String dimension, double x, double y, double z) {
            this.type = type;
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();

    private StructureStore() {
    }

    static void add(StructureType type, String dimension, BlockPos pos) {
        double px = pos.getX() + 0.5D;
        double py = pos.getY();
        double pz = pos.getZ() + 0.5D;
        double mergeSq = (double) type.mergeRadius() * type.mergeRadius();

        for (Entry entry : ENTRIES) {
            if (entry.type != type || !entry.dimension.equals(dimension)) {
                continue;
            }
            double dx = entry.x - px;
            double dz = entry.z - pz;
            if (dx * dx + dz * dz <= mergeSq) {
                // Same structure: nudge the stored position towards the centre of all hits.
                entry.x = (entry.x * entry.hits + px) / (entry.hits + 1);
                entry.y = (entry.y * entry.hits + py) / (entry.hits + 1);
                entry.z = (entry.z * entry.hits + pz) / (entry.hits + 1);
                entry.hits++;
                return;
            }
        }
        ENTRIES.add(new Entry(type, dimension, px, py, pz));
    }

    static double horizontalDistance(Entry entry, double px, double pz) {
        double dx = entry.x - px;
        double dz = entry.z - pz;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** Structures in this dimension within {@code radius} blocks (horizontally), nearest first. */
    static List<Entry> nearby(String dimension, double px, double pz, int radius) {
        List<Entry> result = new ArrayList<>();
        for (Entry entry : ENTRIES) {
            if (entry.dimension.equals(dimension)
                    && entry.hits >= entry.type.minHits()
                    && horizontalDistance(entry, px, pz) <= radius) {
                result.add(entry);
            }
        }
        result.sort(Comparator.comparingDouble(entry -> horizontalDistance(entry, px, pz)));
        return result;
    }

    static void clear() {
        ENTRIES.clear();
    }
}

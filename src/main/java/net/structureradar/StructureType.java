package net.structureradar;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;

import java.util.function.Predicate;

/**
 * The things the radar knows about. Most are spotted by a block that only
 * generates (or practically only generates) inside that structure.
 */
enum StructureType {
    // Reinforced deepslate is the unbreakable frame of the ancient city centre.
    ANCIENT_CITY("Ancient City", "minecraft:overworld", 96, 1, 0xFF55FFFF,
            state -> state.isOf(Blocks.REINFORCED_DEEPSLATE)),

    // Trial spawners and vaults are not obtainable in survival, so they only come from chambers.
    TRIAL_CHAMBER("Trial Chamber", "minecraft:overworld", 64, 1, 0xFFFFD700,
            state -> state.isOf(Blocks.TRIAL_SPAWNER) || state.isOf(Blocks.VAULT)),

    // End cities are built out of purpur. A few hits are required so one placed block does not count.
    END_CITY("End City", "minecraft:the_end", 96, 12, 0xFFFF55FF,
            state -> state.isOf(Blocks.PURPUR_PILLAR) || state.isOf(Blocks.PURPUR_BLOCK)),

    // The dragon head on the prow of an End city ship.
    END_SHIP("End Ship", "minecraft:the_end", 32, 1, 0xFF55FF55,
            state -> state.isOf(Blocks.DRAGON_HEAD) || state.isOf(Blocks.DRAGON_WALL_HEAD)),

    // Elytra sitting in an item frame. Found by looking at entities, not blocks.
    ELYTRA("ELYTRA", "minecraft:the_end", 8, 1, 0xFFFFFF55, null);

    private final String label;
    private final String dimension;
    private final int mergeRadius;
    private final int minHits;
    private final int color;
    private final Predicate<BlockState> matcher;

    StructureType(String label, String dimension, int mergeRadius, int minHits, int color,
                  Predicate<BlockState> matcher) {
        this.label = label;
        this.dimension = dimension;
        this.mergeRadius = mergeRadius;
        this.minHits = minHits;
        this.color = color;
        this.matcher = matcher;
    }

    String label() {
        return label;
    }

    String dimension() {
        return dimension;
    }

    /** Marker blocks closer together than this (horizontally) count as the same structure. */
    int mergeRadius() {
        return mergeRadius;
    }

    /** How many marker hits are needed before the structure is shown. */
    int minHits() {
        return minHits;
    }

    /** HUD text colour (ARGB). */
    int color() {
        return color;
    }

    /** Block test for this type, or null if the type is found some other way. */
    Predicate<BlockState> matcher() {
        return matcher;
    }
}

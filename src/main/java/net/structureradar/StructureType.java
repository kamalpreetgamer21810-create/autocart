package net.structureradar;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;

import java.util.function.Predicate;

/**
 * The structures the radar knows about. Each one is spotted by a block that
 * only generates (or practically only generates) inside that structure.
 */
enum StructureType {
    // Reinforced deepslate is the unbreakable frame of the ancient city centre.
    ANCIENT_CITY("Ancient City", "minecraft:overworld", 96,
            state -> state.isOf(Blocks.REINFORCED_DEEPSLATE)),

    // Trial spawners and vaults are not obtainable in survival, so they only come from chambers.
    TRIAL_CHAMBER("Trial Chamber", "minecraft:overworld", 64,
            state -> state.isOf(Blocks.TRIAL_SPAWNER) || state.isOf(Blocks.VAULT)),

    // The dragon head on the prow of an End city ship.
    END_SHIP("End Ship", "minecraft:the_end", 32,
            state -> state.isOf(Blocks.DRAGON_HEAD) || state.isOf(Blocks.DRAGON_WALL_HEAD));

    private final String label;
    private final String dimension;
    private final int mergeRadius;
    private final Predicate<BlockState> matcher;

    StructureType(String label, String dimension, int mergeRadius, Predicate<BlockState> matcher) {
        this.label = label;
        this.dimension = dimension;
        this.mergeRadius = mergeRadius;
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

    Predicate<BlockState> matcher() {
        return matcher;
    }
}

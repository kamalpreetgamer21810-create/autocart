package net.structureradar;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayDeque;

/**
 * Looks through chunks the client has already received. Nothing is sent to the
 * server and no extra data is requested, so it only ever sees what the game
 * already has loaded.
 */
final class ChunkScanner {
    private static final int MAX_QUEUE = 4096;
    private static final int CHUNKS_PER_TICK = 4;
    private static final ArrayDeque<WorldChunk> QUEUE = new ArrayDeque<>();

    private ChunkScanner() {
    }

    static void enqueue(WorldChunk chunk) {
        if (QUEUE.size() < MAX_QUEUE) {
            QUEUE.add(chunk);
        }
    }

    static void clear() {
        QUEUE.clear();
    }

    static void tick(MinecraftClient client) {
        if (client.world == null) {
            QUEUE.clear();
            return;
        }
        for (int i = 0; i < CHUNKS_PER_TICK && !QUEUE.isEmpty(); i++) {
            scan(QUEUE.poll());
        }
    }

    private static void scan(WorldChunk chunk) {
        if (chunk == null) {
            return;
        }

        String dimension = chunk.getWorld().getRegistryKey().getValue().toString();
        ChunkPos chunkPos = chunk.getPos();
        ChunkSection[] sections = chunk.getSectionArray();

        for (StructureType type : StructureType.values()) {
            if (type.matcher() == null || !type.dimension().equals(dimension)) {
                continue;
            }

            for (int index = 0; index < sections.length; index++) {
                ChunkSection section = sections[index];
                // hasAny checks the section's block palette first, so empty or boring sections are skipped fast.
                if (section == null || section.isEmpty() || !section.hasAny(type.matcher())) {
                    continue;
                }

                int baseY = chunk.getBottomY() + index * 16;
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        for (int x = 0; x < 16; x++) {
                            if (type.matcher().test(section.getBlockState(x, y, z))) {
                                StructureStore.add(type, dimension, new BlockPos(
                                        chunkPos.getStartX() + x,
                                        baseY + y,
                                        chunkPos.getStartZ() + z));
                            }
                        }
                    }
                }
            }
        }
    }
}

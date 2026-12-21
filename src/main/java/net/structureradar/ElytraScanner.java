package net.structureradar;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.item.Items;

/**
 * Looks for item frames that hold an elytra. It only reads entities the
 * client already knows about, so it works as far as the server sends them.
 */
final class ElytraScanner {
    private static final int INTERVAL_TICKS = 20;
    private static int cooldown = 0;

    private ElytraScanner() {
    }

    static void tick(MinecraftClient client) {
        if (client.world == null) {
            return;
        }
        if (cooldown-- > 0) {
            return;
        }
        cooldown = INTERVAL_TICKS;

        String dimension = client.world.getRegistryKey().getValue().toString();
        if (!StructureType.ELYTRA.dimension().equals(dimension)) {
            return;
        }

        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof ItemFrameEntity frame && frame.getHeldItemStack().isOf(Items.ELYTRA)) {
                StructureStore.add(StructureType.ELYTRA, dimension, frame.getBlockPos());
            }
        }
    }
}

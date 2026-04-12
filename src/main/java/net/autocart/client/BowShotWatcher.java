package net.autocart.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;

final class BowShotWatcher {
    private static boolean wasDrawingBow;
    private static BlockHitResult lastBlockTarget;

    private BowShotWatcher() {
    }

    static void tick(MinecraftClient client, CartMode mode) {
        if (mode != CartMode.BOW || CartSequence.isRunning()) {
            reset();
            return;
        }

        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) {
            reset();
            return;
        }

        boolean drawingBow = client.options.useKey.isPressed()
                && player.getMainHandStack().isOf(Items.BOW)
                && CartSequence.hasFlame(player, player.getMainHandStack());

        if (drawingBow && client.crosshairTarget instanceof BlockHitResult blockHit) {
            lastBlockTarget = blockHit;
        }

        // Триггер на отпускание — стрела уже летит, мод ставит рельсу и вагонетку
        if (wasDrawingBow && !drawingBow && lastBlockTarget != null) {
            CartSequence.startAfterManualShot(client, lastBlockTarget);
            reset();
            return;
        }

        wasDrawingBow = drawingBow;
    }

    private static void reset() {
        wasDrawingBow = false;
        lastBlockTarget = null;
    }
}
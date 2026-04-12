package net.autocart.client;

import net.autocart.AutoCart;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

final class CartSequence {
    private static State state = State.IDLE;
    private static int actionTimer;
    private static int originalSlot;
    private static int railSlot = -1;
    private static int bowSlot = -1;
    private static int tntMinecartSlot = -1;
    private static BlockHitResult targetHit;
    private static BlockPos railPos;
    private static boolean autoShoot;
    private static boolean useKeyHeld;
    private static float originalPitch;
    private static float originalYaw;

    private CartSequence() {
    }

    static boolean isRunning() {
        return state != State.IDLE;
    }

    static void startBind(MinecraftClient client) {
        if (state != State.IDLE) return;

        if (!(client.crosshairTarget instanceof BlockHitResult blockHit)
                || client.crosshairTarget.getType() != HitResult.Type.BLOCK) {
            AutoCartClient.notifyPlayer("Наведи прицел на блок для рельсы.");
            return;
        }

        if (prepare(client, blockHit, true)) {
            state = State.PLACING_RAIL;
            actionTimer = 0;
        }
    }

    static void startAfterManualShot(MinecraftClient client, BlockHitResult blockHit) {
        if (state != State.IDLE) return;

        if (prepare(client, blockHit, false)) {
            // Для bow режима используем быстрое "пакетное" размещение
            state = State.PLACING_RAIL_FAST;
            actionTimer = 0;
        }
    }

    static void tick(MinecraftClient client) {
        if (state == State.IDLE) return;

        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.interactionManager == null) {
            reset(client);
            return;
        }

        PlayerInventory inventory = player.getInventory();
        actionTimer++;

        try {
            switch (state) {
                case PLACING_RAIL -> {
                    // Тик 1: свап на рельсу + нажать useKey
                    if (actionTimer == 1) {
                        selectSlot(inventory, railSlot);
                        aimAtPlacementTarget(player);
                        client.options.useKey.setPressed(true);
                        useKeyHeld = true;
                    }
                    // Тик 2: отпустить
                    if (actionTimer == 2) {
                        releaseUseKey(client);
                    }
                    // Тик 3: даем 1 тик на размещение рельсы, потом к вагонетке
                    if (actionTimer == 3) {
                        state = State.PLACING_MINECART;
                        actionTimer = 0;
                    }
                }
                case PLACING_RAIL_FAST -> {
                    // Быстрое "пакетное" размещение для bow режима
                    if (actionTimer == 1) {
                        // Ставим рельсу
                        selectSlot(inventory, railSlot);
                        aimAtPlacementTarget(player);
                        client.interactionManager.interactBlock(player, Hand.MAIN_HAND, targetHit);
                        
                        // Сразу переходим к вагонетке
                        state = State.PLACING_MINECART_FAST;
                        actionTimer = 0;
                    }
                }
                case PLACING_MINECART -> {
                    // Тик 1: свап + прицел + нажать useKey
                    if (actionTimer == 1) {
                        selectSlot(inventory, tntMinecartSlot);
                        aimAtRailForMinecart(player);
                        client.options.useKey.setPressed(true);
                        useKeyHeld = true;
                    }
                    // Тик 2: держим прицел
                    if (actionTimer == 2) {
                        aimAtRailForMinecart(player);
                    }
                    // Тик 3: отпустить и завершить
                    if (actionTimer == 3) {
                        releaseUseKey(client);
                        if (autoShoot) {
                            state = State.DRAWING_BOW;
                        } else {
                            state = State.DONE;
                        }
                        actionTimer = 0;
                    }
                }
                case PLACING_MINECART_FAST -> {
                    // Быстрое "пакетное" размещение вагонетки
                    if (actionTimer == 1) {
                        selectSlot(inventory, tntMinecartSlot);
                        aimAtRailForMinecart(player);
                        
                        // Создаем BlockHitResult для рельсы
                        BlockHitResult railHit = new BlockHitResult(
                            new Vec3d(railPos.getX() + 0.5D, railPos.getY() + 0.0625D, railPos.getZ() + 0.5D),
                            targetHit.getSide(),
                            railPos,
                            false
                        );
                        
                        client.interactionManager.interactBlock(player, Hand.MAIN_HAND, railHit);
                        
                        state = State.DONE;
                        actionTimer = 0;
                    }
                }
                case DRAWING_BOW -> {
                    // Только для bind — мод сам стреляет
                    if (actionTimer == 1) {
                        selectSlot(inventory, bowSlot);
                        aimAtRailForArrow(player);
                        client.options.useKey.setPressed(true);
                        useKeyHeld = true;
                    }
                    if (actionTimer >= 2) {
                        aimAtRailForArrow(player);
                    }
                    if (actionTimer >= 6) {
                        releaseUseKey(client);
                        state = State.DONE;
                        actionTimer = 0;
                    }
                }
                case DONE -> {
                    if (actionTimer >= 1) {
                        restoreRotation(player);
                        selectSlot(inventory, originalSlot);
                        reset(client);
                    }
                }
                case IDLE -> {
                }
            }
        } catch (Exception exception) {
            AutoCart.LOGGER.error("AutoCart sequence failed", exception);
            reset(client);
        }
    }

    static boolean hasFlame(ClientPlayerEntity player, ItemStack stack) {
        if (!stack.isOf(Items.BOW) || !stack.hasEnchantments()) {
            return false;
        }

        Registry<Enchantment> enchantments = player.getEntityWorld()
                .getRegistryManager()
                .getOrThrow(RegistryKeys.ENCHANTMENT);
        Enchantment flame = enchantments.get(Enchantments.FLAME);
        if (flame == null) return false;

        RegistryEntry<Enchantment> flameEntry = enchantments.getEntry(flame);
        return stack.getEnchantments().getLevel(flameEntry) > 0;
    }

    private static boolean prepare(MinecraftClient client, BlockHitResult blockHit, boolean shouldAutoShoot) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) return false;

        PlayerInventory inventory = player.getInventory();
        railSlot = findRail(inventory);
        tntMinecartSlot = findTntMinecart(inventory);
        bowSlot = shouldAutoShoot ? findFlameBow(player, inventory) : -1;

        if (railSlot == -1 || tntMinecartSlot == -1 || (shouldAutoShoot && bowSlot == -1)) {
            AutoCartClient.notifyPlayer(shouldAutoShoot
                    ? "Нужны рельсы, TNT-вагонетка и лук с Flame в хотбаре."
                    : "Нужны рельсы и TNT-вагонетка в хотбаре.");
            return false;
        }

        targetHit = blockHit;
        railPos = blockHit.getBlockPos().offset(blockHit.getSide());
        autoShoot = shouldAutoShoot;
        originalSlot = inventory.getSelectedSlot();
        originalPitch = player.getPitch();
        originalYaw = player.getYaw();
        useKeyHeld = false;
        return true;
    }

    private static int findRail(PlayerInventory inventory) {
        for (int slot = 0; slot < PlayerInventory.HOTBAR_SIZE; slot++) {
            if (inventory.getStack(slot).isIn(ItemTags.RAILS)) return slot;
        }
        return -1;
    }

    private static int findTntMinecart(PlayerInventory inventory) {
        for (int slot = 0; slot < PlayerInventory.HOTBAR_SIZE; slot++) {
            if (inventory.getStack(slot).isOf(Items.TNT_MINECART)) return slot;
        }
        return -1;
    }

    private static int findFlameBow(ClientPlayerEntity player, PlayerInventory inventory) {
        for (int slot = 0; slot < PlayerInventory.HOTBAR_SIZE; slot++) {
            if (hasFlame(player, inventory.getStack(slot))) return slot;
        }
        return -1;
    }

    private static void selectSlot(PlayerInventory inventory, int slot) {
        if (slot >= 0 && slot < PlayerInventory.HOTBAR_SIZE) {
            inventory.setSelectedSlot(slot);
        }
    }

    private static void aimAtPlacementTarget(ClientPlayerEntity player) {
        aimAt(player, targetHit.getPos(), false);
    }

    private static void aimAtRailForArrow(ClientPlayerEntity player) {
        aimAt(player, new Vec3d(railPos.getX() + 0.5D, railPos.getY() + 0.35D, railPos.getZ() + 0.5D), true);
    }

    private static void aimAtRailForMinecart(ClientPlayerEntity player) {
        // Используем исходную точку прицеливания - там уже стоит рельса
        // Просто целимся на рельсу используя позицию где она размещена
        Vec3d railTarget = new Vec3d(
            railPos.getX() + 0.5D,
            railPos.getY() + 0.0625D, // Высота рельсы (1 пиксель = 0.0625)
            railPos.getZ() + 0.5D
        );
        aimAt(player, railTarget, false);
    }

    private static void aimAt(ClientPlayerEntity player, Vec3d target, boolean compensateArrowDrop) {
        Vec3d eyePos = player.getEyePos();
        double dx = target.x - eyePos.x;
        double dy = target.y - eyePos.y;
        double dz = target.z - eyePos.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) (MathHelper.atan2(dz, dx) * MathHelper.DEGREES_PER_RADIAN) - 90.0F;
        float pitch = (float) (-(MathHelper.atan2(dy, horizontal) * MathHelper.DEGREES_PER_RADIAN));
        float distance = (float) Math.sqrt(horizontal * horizontal + dy * dy);

        if (compensateArrowDrop && distance > 1.0F) {
            pitch -= MathHelper.clamp(distance * 2.5F, 4.0F, 18.0F);
        }

        player.setYaw(yaw);
        player.setPitch(MathHelper.clamp(pitch, -89.0F, 89.0F));
    }

    private static void restoreRotation(ClientPlayerEntity player) {
        player.setYaw(originalYaw);
        player.setPitch(originalPitch);
    }

    private static void releaseUseKey(MinecraftClient client) {
        if (useKeyHeld && client.options != null) {
            client.options.useKey.setPressed(false);
            useKeyHeld = false;
        }
    }

    private static void reset(MinecraftClient client) {
        releaseUseKey(client);
        state = State.IDLE;
        actionTimer = 0;
        railSlot = -1;
        bowSlot = -1;
        tntMinecartSlot = -1;
        targetHit = null;
        railPos = null;
        autoShoot = false;
        originalPitch = 0.0F;
        originalYaw = 0.0F;
    }

    private enum State {
        IDLE,
        PLACING_RAIL,
        PLACING_RAIL_FAST,
        PLACING_MINECART,
        PLACING_MINECART_FAST,
        DRAWING_BOW,
        DONE
    }
}
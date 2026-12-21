package net.structureradar;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class StructureRadarClient implements ClientModInitializer {
    public static final String MOD_ID = "structureradar";

    private static KeyBinding toggleKey;

    @Override
    public void onInitializeClient() {
        // Unbound by default so it never fights with another key. Bind it in Controls if you want one.
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.structureradar.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                KeyBinding.Category.create(Identifier.of(MOD_ID, "main"))
        ));

        ClientChunkEvents.CHUNK_LOAD.register((world, chunk) -> ChunkScanner.enqueue(chunk));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ChunkScanner.clear();
            StructureStore.clear();
            TripTracker.stop();
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                RadarHud.setEnabled(!RadarHud.enabled());
            }
            ChunkScanner.tick(client);
            ElytraScanner.tick(client);
            TripTracker.tick(client);
        });

        HudElementRegistry.addLast(Identifier.of(MOD_ID, "radar"), RadarHud::render);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("radar")
                        .executes(context -> {
                            context.getSource().sendFeedback(Text.literal(
                                    "Structure Radar is " + (RadarHud.enabled() ? "ON" : "OFF")
                                            + ", radius " + RadarHud.radius() + " blocks."
                                            + " Commands: toggle, list, clear, radius <blocks>,"
                                            + " trip start [goal], trip reset, trip stop."));
                            return 1;
                        })
                        .then(ClientCommandManager.literal("toggle").executes(context -> {
                            RadarHud.setEnabled(!RadarHud.enabled());
                            context.getSource().sendFeedback(Text.literal(
                                    "Structure Radar " + (RadarHud.enabled() ? "ON" : "OFF")));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("list").executes(context -> {
                            sendList(context.getSource());
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("clear").executes(context -> {
                            StructureStore.clear();
                            context.getSource().sendFeedback(Text.literal("Cleared found structures."));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("radius")
                                .then(ClientCommandManager.argument("blocks", IntegerArgumentType.integer(50, 5000))
                                        .executes(context -> {
                                            int blocks = IntegerArgumentType.getInteger(context, "blocks");
                                            RadarHud.setRadius(blocks);
                                            context.getSource().sendFeedback(Text.literal(
                                                    "Radius set to " + blocks + " blocks."));
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("trip")
                                .executes(context -> {
                                    sendTrip(context.getSource());
                                    return 1;
                                })
                                .then(ClientCommandManager.literal("start")
                                        .executes(context -> startTrip(context.getSource(), 0))
                                        .then(ClientCommandManager.argument("goal", IntegerArgumentType.integer(10, 100000))
                                                .executes(context -> startTrip(context.getSource(),
                                                        IntegerArgumentType.getInteger(context, "goal")))))
                                .then(ClientCommandManager.literal("reset")
                                        .executes(context -> startTrip(context.getSource(), TripTracker.goal())))
                                .then(ClientCommandManager.literal("stop").executes(context -> {
                                    TripTracker.stop();
                                    context.getSource().sendFeedback(Text.literal("Trip stopped."));
                                    return 1;
                                })))
                )
        );
    }

    private static int startTrip(FabricClientCommandSource source, int goal) {
        TripTracker.start(MinecraftClient.getInstance(), goal);
        source.sendFeedback(Text.literal(goal > 0
                ? "Trip started with a goal of " + goal + " blocks."
                : "Trip started."));
        return 1;
    }

    private static void sendTrip(FabricClientCommandSource source) {
        List<String> lines = TripTracker.lines(MinecraftClient.getInstance());
        if (lines.isEmpty()) {
            source.sendFeedback(Text.literal("No trip running. Use /radar trip start 300 to count 300 blocks."));
            return;
        }
        for (String line : lines) {
            source.sendFeedback(Text.literal(line));
        }
    }

    private static void sendList(FabricClientCommandSource source) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) {
            return;
        }

        String dimension = client.world.getRegistryKey().getValue().toString();
        double px = client.player.getX();
        double pz = client.player.getZ();
        List<StructureStore.Entry> found = StructureStore.nearby(dimension, px, pz, RadarHud.radius());

        if (found.isEmpty()) {
            source.sendFeedback(Text.literal(
                    "Nothing found yet. Only chunks your game has loaded get scanned, so move around."));
            return;
        }

        for (StructureStore.Entry entry : found) {
            long distance = Math.round(StructureStore.horizontalDistance(entry, px, pz));
            source.sendFeedback(Text.literal(entry.type.label() + ": "
                    + Math.round(entry.x) + " " + Math.round(entry.y) + " " + Math.round(entry.z)
                    + " (" + distance + " blocks away)"));
        }
    }
}

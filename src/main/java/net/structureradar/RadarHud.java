package net.structureradar;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.List;

final class RadarHud {
    static final int DEFAULT_RADIUS = 800;
    private static final int MAX_LINES = 6;

    private static boolean enabled = true;
    private static int radius = DEFAULT_RADIUS;

    private RadarHud() {
    }

    static boolean enabled() {
        return enabled;
    }

    static void setEnabled(boolean value) {
        enabled = value;
    }

    static int radius() {
        return radius;
    }

    static void setRadius(int value) {
        radius = value;
    }

    static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || client.player == null || client.world == null || client.options.hudHidden) {
            return;
        }

        String dimension = client.world.getRegistryKey().getValue().toString();
        double px = client.player.getX();
        double pz = client.player.getZ();
        List<StructureStore.Entry> found = StructureStore.nearby(dimension, px, pz, radius);

        TextRenderer font = client.textRenderer;
        int y = 4;
        context.drawTextWithShadow(font,
                "Structure Radar: " + found.size() + " within " + radius + "m",
                4, y, 0xFFFFAA00);
        y += 11;

        int shown = 0;
        for (StructureStore.Entry entry : found) {
            if (shown++ >= MAX_LINES) {
                break;
            }
            long distance = Math.round(StructureStore.horizontalDistance(entry, px, pz));
            String line = entry.type.label() + "  "
                    + Math.round(entry.x) + " " + Math.round(entry.y) + " " + Math.round(entry.z)
                    + "  (" + distance + "m)";
            context.drawTextWithShadow(font, line, 4, y, entry.type.color());
            y += 10;
        }

        List<String> trip = TripTracker.lines(client);
        if (!trip.isEmpty()) {
            y += 4;
            for (String line : trip) {
                context.drawTextWithShadow(font, line, 4, y, 0xFF55FFFF);
                y += 10;
            }
        }
    }
}

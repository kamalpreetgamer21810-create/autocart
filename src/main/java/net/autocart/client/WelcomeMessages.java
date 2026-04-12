package net.autocart.client;

import net.autocart.AutoCart;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Util;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

final class WelcomeMessages {
    private static final URI QSTARLAB = URI.create("https://t.me/qstarlab");
    private static final URI PRICEROSET = URI.create("https://t.me/priceroset");
    private static final URI ROSET = URI.create("https://e-z.bio/roseT");
    private static boolean sessionWelcomeShown;

    private WelcomeMessages() {
    }

    static void tick(MinecraftClient client) {
        if (!sessionWelcomeShown && client.player != null && client.world != null) {
            sessionWelcomeShown = true;
            sendWelcome(client.player);
        }
    }

    static void openFirstLaunchLink() {
        Path marker = FabricLoader.getInstance().getConfigDir().resolve("autocart-first-launch.done");
        try {
            Files.createDirectories(marker.getParent());
            if (Files.notExists(marker)) {
                Files.writeString(marker, "opened", StandardOpenOption.CREATE_NEW);
                Util.getOperatingSystem().open(ROSET);
            }
        } catch (Exception exception) {
            AutoCart.LOGGER.warn("Could not process AutoCart first-launch link", exception);
        }
    }

    private static void sendWelcome(ClientPlayerEntity player) {
        player.sendMessage(Text.literal(""), false);
        player.sendMessage(Text.literal("✦ AutoCart ✦")
                .formatted(Formatting.GOLD, Formatting.BOLD), false);
        player.sendMessage(Text.literal("▸ Сделано Telegram-каналом ")
                .formatted(Formatting.GRAY)
                .append(link("@qstarlab", QSTARLAB, Formatting.AQUA)), false);
        player.sendMessage(Text.literal("▸ Больше модов в приватке ")
                .formatted(Formatting.GRAY)
                .append(link("@priceroset", PRICEROSET, Formatting.LIGHT_PURPLE)), false);
        player.sendMessage(Text.literal(""), false);
        player.sendMessage(Text.literal("Как пользоваться:")
                .formatted(Formatting.YELLOW, Formatting.BOLD), false);
        player.sendMessage(Text.literal("• /cartmod bow ")
                .formatted(Formatting.GREEN)
                .append(Text.literal("— режим по умолчанию: выстрели Flame-луком, AutoCart поставит рельсу и TNT-вагонетку.")
                        .formatted(Formatting.GRAY)), false);
        player.sendMessage(Text.literal("  ⚠ Bow режим использует быстрое размещение и может не работать на Grim AC")
                .formatted(Formatting.RED), false);
        player.sendMessage(Text.literal("• /cartmod bind ")
                .formatted(Formatting.GREEN)
                .append(Text.literal("— нажми бинд AutoCart (по умолчанию V), мод сам сделает действие.")
                        .formatted(Formatting.GRAY)), false);
        player.sendMessage(Text.literal("• Нужно в хотбаре: ")
                .formatted(Formatting.YELLOW)
                .append(Text.literal("рельсы, TNT-вагонетка, Flame-лук.")
                        .formatted(Formatting.WHITE)), false);
    }

    private static MutableText link(String text, URI uri, Formatting color) {
        return Text.literal(text).formatted(color, Formatting.UNDERLINE)
                .styled(style -> style.withClickEvent(new ClickEvent.OpenUrl(uri)));
    }
}

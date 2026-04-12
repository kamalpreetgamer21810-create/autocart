package net.autocart.client;

import net.autocart.AutoCart;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class AutoCartClient implements ClientModInitializer {
    private static final Text PREFIX = Text.literal("[AutoCart] ");
    private static CartMode mode = CartMode.BOW;
    private static KeyBinding activateKey;

    @Override
    public void onInitializeClient() {
        activateKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autocart.activate",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                KeyBinding.Category.create(Identifier.of(AutoCart.MOD_ID, "main"))
        ));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("cartmod")
                        .executes(context -> {
                            notifyPlayer("Текущий режим: " + mode.commandName() + ". Используй /cartmod bow или /cartmod bind.");
                            return 1;
                        })
                        .then(ClientCommandManager.literal("bow").executes(context -> setMode(CartMode.BOW)))
                        .then(ClientCommandManager.literal("bind").executes(context -> setMode(CartMode.BIND)))
                )
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            WelcomeMessages.tick(client);

            while (activateKey.wasPressed()) {
                if (mode == CartMode.BIND) {
                    CartSequence.startBind(client);
                } else {
                    notifyPlayer("Сейчас включен bow: выстрели из лука, чтобы запустить AutoCart.");
                }
            }

            BowShotWatcher.tick(client, mode);
            CartSequence.tick(client);
        });

        WelcomeMessages.openFirstLaunchLink();
    }

    static void notifyPlayer(String message) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            client.player.sendMessage(PREFIX.copy().append(message), true);
        }
    }

    private static int setMode(CartMode newMode) {
        mode = newMode;
        notifyPlayer("Режим: " + mode.commandName());
        return 1;
    }
}

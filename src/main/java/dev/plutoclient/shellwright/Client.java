package dev.plutoclient.shellwright;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;

public final class Client implements ClientModInitializer {
    private boolean requested;
    private final Tool tool = new Tool();

    @Override public void onInitializeClient() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.shellwright.open", GLFW.GLFW_KEY_UNKNOWN, "key.categories.misc"));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
            dispatcher.register(ClientCommandManager.literal("shellwright").executes(context -> {
                requested = true;
                return 1;
            })));
        // Wait for chat to close before assigning the replacement screen.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.wasPressed()) requested = true;
            if (requested) {
                requested = false;
                if (mc.currentScreen == null && mc.player != null) mc.setScreen(tool);
            }
        });
        System.getLogger("Shellwright").log(System.Logger.Level.INFO, "Shellwright 1.0.0 registered /shellwright and key binding");
    }
}

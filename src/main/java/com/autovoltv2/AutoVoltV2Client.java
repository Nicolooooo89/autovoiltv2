package com.autovoltv2;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Entrypoint client-side di AutoVoltV2.
 *
 * Tasti (identici alla mod di riferimento su Modrinth):
 * - G: attiva/disattiva rapidamente la mod (Actionbar di conferma).
 * - K: apre il menù di configurazione in gioco.
 * In alternativa al tasto K, il menù è apribile anche col comando "/autovoltv2".
 */
public class AutoVoltV2Client implements ClientModInitializer {

    private ModConfig config;
    private VaultDetector vaultDetector;
    private KeyBinding toggleKeyBinding;
    private KeyBinding configKeyBinding;

    @Override
    public void onInitializeClient() {
        this.config = ModConfig.load();
        this.vaultDetector = new VaultDetector(config);

        this.toggleKeyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autovoltv2.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "category.autovoltv2.main"
        ));

        this.configKeyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autovoltv2.config",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "category.autovoltv2.main"
        ));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("autovoltv2")
                        .executes(context -> {
                            openConfigScreen();
                            return 1;
                        }))
        );

        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
    }

    private void onClientTick(MinecraftClient client) {
        while (toggleKeyBinding.wasPressed()) {
            toggleMod(client);
        }

        while (configKeyBinding.wasPressed()) {
            openConfigScreen();
        }

        if (client.player != null) {
            vaultDetector.tick(client);
        }
    }

    private void openConfigScreen() {
        MinecraftClient client = MinecraftClient.getInstance();
        client.setScreen(new ConfigScreen(client.currentScreen, config));
    }

    private void toggleMod(MinecraftClient client) {
        config.isEnabled = !config.isEnabled;
        config.save();

        if (config.showActionbarFeedback && client.player != null) {
            String status = config.isEnabled ? "§aATTIVATA" : "§cDISATTIVATA";
            client.player.sendMessage(
                    Text.literal("§7[§bAutoVoltV2§7] Mod " + status),
                    true
            );
        }
    }
}

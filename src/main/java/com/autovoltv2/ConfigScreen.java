package com.autovoltv2;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/**
 * Menù di configurazione in-game per AutoVoltV2.
 * Apribile con il tasto K oppure con il comando "/autovoltv2".
 *
 * Sezioni:
 * - Generale: mod attiva, feedback Actionbar.
 * - Tipi di Vault: normali / Ominous.
 * - Whitelist chiavi: quali item in mano attivano la mod.
 * - Filtro oggetto: apri solo se l'oggetto in rotazione è tra quelli scelti
 *   (preset rapidi Mace / Heavy Core / Trident / Libro Incantato con Wind Burst),
 *   più un campo per aggiungere ID item custom.
 */
public class ConfigScreen extends Screen {

    private static final int ROW_HEIGHT = 22;
    private static final int WIDGET_WIDTH = 280;

    private final Screen parent;
    private final ModConfig config;
    private TextFieldWidget customItemField;

    public ConfigScreen(Screen parent, ModConfig config) {
        super(Text.literal("AutoVoltV2 - Configurazione"));
        this.parent = parent;
        this.config = config;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int left = centerX - WIDGET_WIDTH / 2;
        int halfWidth = (WIDGET_WIDTH - 8) / 2;
        int y = 30;

        // --- Generale ---
        addToggle(left, y, WIDGET_WIDTH, "Mod attiva", config.isEnabled, v -> config.isEnabled = v);
        y += ROW_HEIGHT;
        addToggle(left, y, WIDGET_WIDTH, "Messaggi Actionbar", config.showActionbarFeedback, v -> config.showActionbarFeedback = v);
        y += ROW_HEIGHT;
        addToggle(left, y, WIDGET_WIDTH, "Mostra oggetto in rotazione", config.showDisplayItemActionbar, v -> config.showDisplayItemActionbar = v);
        y += ROW_HEIGHT + 6;

        // --- Tipi di Vault ---
        addToggle(left, y, halfWidth, "Vault normali", config.autoOpenNormalVault, v -> config.autoOpenNormalVault = v);
        addToggle(left + halfWidth + 8, y, halfWidth, "Ominous Vault", config.autoOpenOminousVault, v -> config.autoOpenOminousVault = v);
        y += ROW_HEIGHT + 6;

        // --- Whitelist chiavi ---
        addToggle(left, y, halfWidth, "Trial Key", config.allowTrialKey, v -> config.allowTrialKey = v);
        addToggle(left + halfWidth + 8, y, halfWidth, "Ominous Trial Key", config.allowOminousTrialKey, v -> config.allowOminousTrialKey = v);
        y += ROW_HEIGHT + 6;

        // --- Filtro oggetto in rotazione ---
        addToggle(left, y, WIDGET_WIDTH, "Filtro oggetto (apri solo se...)", config.itemFilterEnabled, v -> config.itemFilterEnabled = v);
        y += ROW_HEIGHT;

        addToggle(left, y, halfWidth, "Preset: Mace", config.presetMace, v -> config.presetMace = v);
        addToggle(left + halfWidth + 8, y, halfWidth, "Preset: Heavy Core", config.presetHeavyCore, v -> config.presetHeavyCore = v);
        y += ROW_HEIGHT;

        addToggle(left, y, halfWidth, "Preset: Trident", config.presetTrident, v -> config.presetTrident = v);
        addToggle(left + halfWidth + 8, y, halfWidth, "Preset: Libro Incant.", config.presetEnchantedBook, v -> config.presetEnchantedBook = v);
        y += ROW_HEIGHT;

        addToggle(left, y, WIDGET_WIDTH, "Libro: richiedi Wind Burst", config.requireWindBurstOnBooks, v -> config.requireWindBurstOnBooks = v);
        y += ROW_HEIGHT + 6;

        // --- Whitelist custom (item ID testuale) ---
        this.customItemField = new TextFieldWidget(this.textRenderer, left, y, WIDGET_WIDTH - 70, 20,
                Text.literal("es. minecraft:diamond"));
        this.customItemField.setPlaceholder(Text.literal("es. minecraft:diamond"));
        this.addDrawableChild(customItemField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Aggiungi"), button -> {
                    String value = customItemField.getText().trim();
                    if (!value.isEmpty() && !config.customItemFilterWhitelist.contains(value)) {
                        config.customItemFilterWhitelist.add(value);
                    }
                    customItemField.setText("");
                })
                .dimensions(left + WIDGET_WIDTH - 65, y, 65, 20)
                .build());
        y += ROW_HEIGHT + 4;

        this.addDrawableChild(ButtonWidget.builder(
                        Text.literal("Rimuovi ultimo (" + config.customItemFilterWhitelist.size() + ")"),
                        button -> {
                            if (!config.customItemFilterWhitelist.isEmpty()) {
                                config.customItemFilterWhitelist.remove(config.customItemFilterWhitelist.size() - 1);
                                this.clearAndInit(); // ridisegna il menù per aggiornare il contatore
                            }
                        })
                .dimensions(left, y, WIDGET_WIDTH, 20)
                .build());
        y += ROW_HEIGHT + 10;

        // --- Chiudi e salva ---
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Salva e chiudi"), button -> this.close())
                .dimensions(left, y, WIDGET_WIDTH, 20)
                .build());
    }

    private void addToggle(int x, int y, int width, String label, boolean initial, java.util.function.Consumer<Boolean> onChange) {
        this.addDrawableChild(CyclingButtonWidget.onOffBuilder(initial)
                .build(x, y, width, 20, Text.literal(label), (button, value) -> onChange.accept(value)));
    }

    @Override
    public void close() {
        config.save();
        if (this.client != null) {
            this.client.setScreen(parent);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 10, 0xFFFFFF);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

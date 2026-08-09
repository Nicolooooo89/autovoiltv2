package com.autovoltv2;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Configurazione persistente salvata in .minecraft/config/autovoltv2.json.
 * Modificabile a mano nel JSON oppure dal menù in-game (tasto K o comando "/autovoltv2").
 */
public class ModConfig {

    private static final String FILE_NAME = "autovoltv2.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // --- Generale ---
    public boolean isEnabled = true;
    public boolean showActionbarFeedback = true;
    public int cooldownTicks = 10;

    // --- Tipi di Vault da auto-aprire ---
    public boolean autoOpenNormalVault = true;
    public boolean autoOpenOminousVault = true;

    // --- Whitelist chiavi (cosa devi avere in mano per attivare la mod) ---
    public boolean allowTrialKey = true;
    public boolean allowOminousTrialKey = true;
    public List<String> customKeyWhitelist = new ArrayList<>();

    // --- Filtro oggetto in rotazione nella Vault (come nella mod originale) ---
    /** Se true, la Vault viene apri solo se l'oggetto in rotazione soddisfa il filtro sotto. */
    public boolean itemFilterEnabled = false;

    // Preset rapidi per gli oggetti più cercati (spuntabili dal menù).
    public boolean presetMace = true;
    public boolean presetHeavyCore = true;
    public boolean presetTrident = false;
    public boolean presetEnchantedBook = false;

    /** Se true e presetEnchantedBook è attivo, richiede specificamente l'incantesimo Wind Burst. */
    public boolean requireWindBurstOnBooks = true;

    /** Whitelist personalizzata di ID item (es. "minecraft:diamond"), oltre ai preset sopra. */
    public List<String> customItemFilterWhitelist = new ArrayList<>();

    /** Se true, mostra in Actionbar il nome dell'oggetto attualmente in rotazione nella Vault guardata. */
    public boolean showDisplayItemActionbar = true;

    // ---------------------------------------------------------

    public static ModConfig load() {
        Path configPath = getConfigPath();

        if (!Files.exists(configPath)) {
            ModConfig def = new ModConfig();
            def.save();
            return def;
        }

        try (Reader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8)) {
            ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
            if (loaded == null) {
                ModConfig def = new ModConfig();
                def.save();
                return def;
            }
            if (loaded.customKeyWhitelist == null) loaded.customKeyWhitelist = new ArrayList<>();
            if (loaded.customItemFilterWhitelist == null) loaded.customItemFilterWhitelist = new ArrayList<>();
            return loaded;
        } catch (IOException e) {
            System.err.println("[AutoVoltV2] Errore nel caricamento della configurazione, uso i default.");
            e.printStackTrace();
            return new ModConfig();
        }
    }

    public void save() {
        Path configPath = getConfigPath();
        try {
            Files.createDirectories(configPath.getParent());
            try (Writer writer = Files.newBufferedWriter(configPath, StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            System.err.println("[AutoVoltV2] Errore nel salvataggio della configurazione.");
            e.printStackTrace();
        }
    }

    private static Path getConfigPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }
}

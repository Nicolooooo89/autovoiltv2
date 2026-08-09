package com.autovoltv2;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/**
 * Classe core della mod.
 *
 * Flusso per ogni tick:
 * 1) Controlli economici (toggle, cooldown) -> uscita rapida se non serve fare nulla.
 * 2) Il giocatore deve avere in mano una chiave whitelisted (nessuno swap automatico).
 * 3) Raycast: deve guardare un blocco Vault di un tipo abilitato.
 * 4) (Opzionale) Actionbar: mostra il nome dell'oggetto attualmente in rotazione.
 * 5) (Opzionale) Filtro oggetto: se attivo, la Vault viene apri solo se l'oggetto
 *    in rotazione soddisfa la whitelist (preset + custom + eventuale Wind Burst).
 * 6) Interazione + cooldown.
 */
public class VaultDetector {

    private final ModConfig config;
    private int cooldownRemaining = 0;

    public VaultDetector(ModConfig config) {
        this.config = config;
    }

    public void tick(MinecraftClient client) {
        if (!config.isEnabled) {
            return;
        }

        if (cooldownRemaining > 0) {
            cooldownRemaining--;
            return;
        }

        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) {
            return;
        }

        // La mod si attiva SOLO se il giocatore ha già in mano una chiave valida.
        ItemStack heldStack = player.getMainHandStack();
        if (!isWhitelistedKey(heldStack)) {
            return;
        }

        HitResult target = client.crosshairTarget;
        if (target == null || target.getType() != HitResult.Type.BLOCK) {
            return;
        }

        BlockHitResult blockHit = (BlockHitResult) target;
        Block targetBlock = client.world.getBlockState(blockHit.getBlockPos()).getBlock();

        boolean isNormalVault = config.autoOpenNormalVault && targetBlock == Blocks.VAULT;
        boolean isOminousVault = config.autoOpenOminousVault && targetBlock == Blocks.OMINOUS_VAULT;

        if (!isNormalVault && !isOminousVault) {
            return;
        }

        // --- Lettura (best effort) dell'oggetto in rotazione, per Actionbar e filtro ---
        ItemStack displayedItem = ItemStack.EMPTY;
        if (config.showDisplayItemActionbar || config.itemFilterEnabled) {
            BlockEntity blockEntity = client.world.getBlockEntity(blockHit.getBlockPos());
            displayedItem = VaultDisplayItemReader.getDisplayedItem(blockEntity);
        }

        if (config.showDisplayItemActionbar && !displayedItem.isEmpty()) {
            player.sendMessage(Text.literal("§7Vault: §b" + displayedItem.getName().getString()), true);
        }

        // --- Filtro oggetto: se attivo, apri solo se l'item in rotazione è whitelisted ---
        if (config.itemFilterEnabled) {
            // Se non riusciamo a leggere l'oggetto in rotazione, per sicurezza NON blocchiamo
            // l'apertura (fail-open): meglio una Vault aperta di troppo che la mod che sembra
            // "non funzionare" per un dettaglio interno del gioco fuori dal nostro controllo.
            if (!displayedItem.isEmpty() && !matchesItemFilter(displayedItem)) {
                return;
            }
        }

        ActionResult result = client.interactionManager.interactBlock(player, Hand.MAIN_HAND, blockHit);

        if (result.isAccepted()) {
            if (result.shouldSwingHand()) {
                player.swingHand(Hand.MAIN_HAND);
            }
            cooldownRemaining = config.cooldownTicks;
        }
    }

    /** Chiave in mano valida secondo whitelist vanilla + custom. */
    private boolean isWhitelistedKey(ItemStack heldStack) {
        if (heldStack.isEmpty()) {
            return false;
        }
        if (config.allowTrialKey && heldStack.isOf(Items.TRIAL_KEY)) {
            return true;
        }
        if (config.allowOminousTrialKey && heldStack.isOf(Items.OMINOUS_TRIAL_KEY)) {
            return true;
        }
        if (!config.customKeyWhitelist.isEmpty()) {
            String itemId = Registries.ITEM.getId(heldStack.getItem()).toString();
            return config.customKeyWhitelist.contains(itemId);
        }
        return false;
    }

    /** Oggetto in rotazione valido secondo i preset + whitelist custom + eventuale Wind Burst. */
    private boolean matchesItemFilter(ItemStack displayedItem) {
        if (config.presetMace && displayedItem.isOf(Items.MACE)) {
            return true;
        }
        if (config.presetHeavyCore && displayedItem.isOf(Items.HEAVY_CORE)) {
            return true;
        }
        if (config.presetTrident && displayedItem.isOf(Items.TRIDENT)) {
            return true;
        }
        if (config.presetEnchantedBook && displayedItem.isOf(Items.ENCHANTED_BOOK)) {
            if (!config.requireWindBurstOnBooks) {
                return true;
            }
            return hasEnchantment(displayedItem, Enchantments.WIND_BURST);
        }
        if (!config.customItemFilterWhitelist.isEmpty()) {
            String itemId = Registries.ITEM.getId(displayedItem.getItem()).toString();
            if (config.customItemFilterWhitelist.contains(itemId)) {
                return true;
            }
        }
        return false;
    }

    /** Controlla se lo stack ha l'incantesimo indicato tra quelli "stored" (es. libro incantato). */
    private boolean hasEnchantment(ItemStack stack, RegistryEntry<Enchantment> targetEnchantment) {
        ItemEnchantmentsComponent enchantments = stack.get(DataComponentTypes.STORED_ENCHANTMENTS);
        if (enchantments == null) {
            return false;
        }
        for (RegistryEntry<Enchantment> entry : enchantments.getEnchantments()) {
            if (entry.equals(targetEnchantment)) {
                return true;
            }
        }
        return false;
    }
}

package com.autovoltv2;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Legge, con un approccio "best effort", l'oggetto che sta attualmente
 * ruotando/lampeggiando sopra una Vault (la stessa informazione che il
 * gioco usa per il rendering client-side dell'item "in preview").
 *
 * ATTENZIONE (leggi questo commento prima di lamentarti se non funziona):
 * Questo dato vive in un campo interno del VaultBlockEntity che serve solo
 * al rendering e NON fa parte dell'API pubblica stabile di Fabric/Yarn.
 * Il nome esatto del campo/metodo può cambiare tra build di mappings anche
 * a parità di versione di Minecraft. Per questo la lettura è fatta via
 * reflection con più tentativi e fallback sicuro: se non riesce a trovare
 * nulla, restituisce semplicemente ItemStack.EMPTY (nessun crash, la mod
 * continua a funzionare, semplicemente il filtro "per oggetto" resta
 * inattivo finché non aggiorni i nomi qui sotto guardando le mappings Yarn
 * reali del tuo ambiente (es. con un decompilatore o linked sources in IntelliJ).
 *
 * Se vuoi renderla al 100% affidabile, il modo corretto e stabile è un
 * piccolo Mixin con un @Accessor sul campo "sharedData"/"displayItem" del
 * VaultBlockEntity mappato per la tua build Yarn esatta.
 */
public final class VaultDisplayItemReader {

    private static boolean loggedFailureOnce = false;

    private VaultDisplayItemReader() {
    }

    public static ItemStack getDisplayedItem(BlockEntity vaultBlockEntity) {
        if (vaultBlockEntity == null) {
            return ItemStack.EMPTY;
        }

        try {
            // Tentativo 1: un metodo "getSharedData()" (o simile) che espone un oggetto
            // con dentro un campo ItemStack (es. "displayItem").
            Object dataHolder = tryInvokeNoArgMethod(vaultBlockEntity,
                    "getSharedData", "method_57426", "sharedData");

            if (dataHolder == null) {
                // Tentativo 2: magari il campo è direttamente sul block entity.
                dataHolder = vaultBlockEntity;
            }

            ItemStack found = findFirstItemStackField(dataHolder);
            if (found != null && !found.isEmpty()) {
                return found;
            }
        } catch (Exception e) {
            logFailureOnce(e);
        }

        return ItemStack.EMPTY;
    }

    private static Object tryInvokeNoArgMethod(Object target, String... candidateNames) {
        for (String name : candidateNames) {
            try {
                Method method = target.getClass().getMethod(name);
                method.setAccessible(true);
                Object result = method.invoke(target);
                if (result != null) {
                    return result;
                }
            } catch (Exception ignored) {
                // Provo il nome successivo.
            }
        }
        return null;
    }

    private static ItemStack findFirstItemStackField(Object holder) {
        if (holder == null) {
            return null;
        }
        for (Field field : holder.getClass().getDeclaredFields()) {
            if (ItemStack.class.isAssignableFrom(field.getType())) {
                try {
                    field.setAccessible(true);
                    Object value = field.get(holder);
                    if (value instanceof ItemStack stack && !stack.isEmpty()) {
                        return stack;
                    }
                } catch (Exception ignored) {
                    // Campo non leggibile, si prova il prossimo.
                }
            }
        }
        return null;
    }

    private static void logFailureOnce(Exception e) {
        if (!loggedFailureOnce) {
            loggedFailureOnce = true;
            System.err.println("[AutoVoltV2] Impossibile leggere l'item in rotazione della Vault "
                    + "(feature 'itemFilterEnabled'). Il filtro per oggetto resterà inattivo. "
                    + "Vedi i commenti in VaultDisplayItemReader.java per come risolverlo con un Mixin dedicato.");
        }
    }
}

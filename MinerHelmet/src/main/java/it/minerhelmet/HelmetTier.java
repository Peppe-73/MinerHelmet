package it.minerhelmet;

import com.hypixel.hytale.protocol.ColorLight;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;

/**
 * I tre livelli dell'elmetto. Qui si regolano luce e bonus di scavo.
 *
 * Luce: ColorLight(raggio, rosso, verde, blu). Nella documentazione delle API
 * la torcia d'esempio usa raggio 8 e RGB (15, 10, 5), quindi i canali
 * colore sembrano andare da 0 a 15. Se in gioco la luce risulta troppo
 * debole, prova valori più alti (fino a 127, il massimo di un byte).
 */
public enum HelmetTier {

    // Cuoio + candela: luce calda e corta
    LEATHER("Armor_MinerHelmet_Leather_Head", 6, 14, 9, 4, 1.15f),

    // Ferro + lanterna a olio: luce più ampia
    IRON("Armor_MinerHelmet_Iron_Head", 9, 15, 12, 7, 1.30f),

    // Cobalto + cristallo: luce fredda, la più ampia
    COBALT("Armor_MinerHelmet_Cobalt_Head", 12, 10, 13, 15, 1.50f);

    private final String itemId;
    private final byte radius;
    private final byte red;
    private final byte green;
    private final byte blue;
    private final float miningMultiplier;

    HelmetTier(String itemId, int radius, int red, int green, int blue, float miningMultiplier) {
        this.itemId = itemId;
        this.radius = (byte) radius;
        this.red = (byte) red;
        this.green = (byte) green;
        this.blue = (byte) blue;
        this.miningMultiplier = miningMultiplier;
    }

    public String getItemId() {
        return itemId;
    }

    /** Moltiplicatore del danno ai blocchi di pietra/minerale (1.30 = +30%). */
    public float getMiningMultiplier() {
        return miningMultiplier;
    }

    /** Crea una nuova ColorLight (una per entità, così non condividono lo stato). */
    public ColorLight newLight() {
        return new ColorLight(radius, red, green, blue);
    }

    public static HelmetTier fromItemId(String id) {
        if (id == null) {
            return null;
        }
        for (HelmetTier tier : values()) {
            if (tier.itemId.equals(id)) {
                return tier;
            }
        }
        return null;
    }

    /**
     * Cerca un elmetto da minatore negli slot armatura.
     * Si scorrono tutti gli slot invece di fidarsi dell'indice 0, perché
     * l'ordine degli slot non è documentato ufficialmente. Un oggetto con
     * ArmorSlot "Head" può comunque stare solo nello slot della testa.
     */
    public static HelmetTier findWorn(ItemContainer armor) {
        if (armor == null) {
            return null;
        }
        short capacity = armor.getCapacity();
        for (short slot = 0; slot < capacity; slot++) {
            ItemStack stack = armor.getItemStack(slot);
            if (ItemStack.isEmpty(stack) || stack.isBroken()) {
                continue;
            }
            HelmetTier tier = fromItemId(stack.getItemId());
            if (tier != null) {
                return tier;
            }
        }
        return null;
    }
}

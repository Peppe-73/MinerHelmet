package it.minerhelmet;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.DamageBlockEvent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

/**
 * Punto 3: bonus di scavo.
 *
 * Quando un giocatore colpisce un blocco di pietra o minerale indossando
 * l'elmetto, il danno al blocco viene moltiplicato: il blocco si rompe
 * prima. Su terra, legno ecc. non cambia nulla.
 */
public class HelmetMiningSystem extends EntityEventSystem<EntityStore, DamageBlockEvent> {

    /**
     * Prefissi degli ID dei blocchi che contano come "da miniera".
     * Nei file del gioco le rocce iniziano con "Rock_" e i minerali con "Ore_".
     * Aggiungine altri se servono.
     */
    private static final String[] MINEABLE_PREFIXES = {"Rock_", "Ore_"};

    public HelmetMiningSystem() {
        super(DamageBlockEvent.class);
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(Player.getComponentType());
    }

    @Override
    public void handle(int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                       CommandBuffer<EntityStore> commandBuffer, DamageBlockEvent event) {

        if (event.isCancelled() || !isMineable(event.getBlockType())) {
            return;
        }

        Player player = chunk.getComponent(index, Player.getComponentType());
        if (player == null || player.getInventory() == null) {
            return;
        }

        HelmetTier tier = HelmetTier.findWorn(player.getInventory().getArmor());
        if (tier != null) {
            event.setDamage(event.getDamage() * tier.getMiningMultiplier());
        }
    }

    private static boolean isMineable(BlockType blockType) {
        if (blockType == null || blockType.getId() == null) {
            return false;
        }
        String id = blockType.getId();
        for (String prefix : MINEABLE_PREFIXES) {
            if (id.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}

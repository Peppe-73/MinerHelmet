package it.minerhelmet;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.DelayedEntitySystem;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.DynamicLight;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Punto 1: luce dinamica.
 *
 * Il campo "Light" di un oggetto vale solo quando lo tieni in mano o è a
 * terra, non quando è indossato. Per questo il plugin controlla 4 volte al
 * secondo cosa ha in testa ogni giocatore e gli aggiunge/rimuove il
 * componente DynamicLight.
 */
public class HelmetLightSystem extends DelayedEntitySystem<EntityStore> {

    private static final float INTERVAL_SECONDS = 0.25f;

    /**
     * Giocatori a cui abbiamo dato noi la luce, e con quale livello.
     * Serve per non togliere luci aggiunte da altri plugin.
     */
    private final Map<Ref<EntityStore>, HelmetTier> litByUs = new ConcurrentHashMap<>();

    public HelmetLightSystem() {
        super(INTERVAL_SECONDS);
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(Player.getComponentType());
    }

    @Override
    public void tick(float dt, int index, ArchetypeChunk<EntityStore> chunk,
                     Store<EntityStore> store, CommandBuffer<EntityStore> commandBuffer) {

        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        Player player = chunk.getComponent(index, Player.getComponentType());
        if (player == null || player.getInventory() == null) {
            return;
        }

        HelmetTier worn = HelmetTier.findWorn(player.getInventory().getArmor());
        HelmetTier previous = litByUs.get(ref);
        DynamicLight current = chunk.getComponent(index, DynamicLight.getComponentType());

        if (worn != null) {
            if (current == null) {
                // Nessuna luce: la aggiungiamo noi
                commandBuffer.addComponent(ref, DynamicLight.getComponentType(),
                        new DynamicLight(worn.newLight()));
                litByUs.put(ref, worn);
            } else if (previous != worn) {
                // Cambio di livello (o c'era già un'altra luce): aggiorniamo il colore
                current.setColorLight(worn.newLight());
                litByUs.put(ref, worn);
            }
        } else if (previous != null) {
            // Elmetto tolto: rimuoviamo solo la luce che avevamo messo noi
            if (current != null) {
                commandBuffer.removeComponent(ref, DynamicLight.getComponentType());
            }
            litByUs.remove(ref);
        }
    }
}

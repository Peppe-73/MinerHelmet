package it.minerhelmet;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;

/**
 * Classe principale. Gli oggetti (i 3 elmetti e le ricette) sono definiti
 * nei JSON dell'asset pack incluso nel jar; qui registriamo solo la logica.
 */
public class MinerHelmetPlugin extends JavaPlugin {

    public MinerHelmetPlugin(JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        getEntityStoreRegistry().registerSystem(new HelmetLightSystem());
        getEntityStoreRegistry().registerSystem(new HelmetMiningSystem());
    }
}

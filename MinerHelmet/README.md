# MinerHelmet – Elmetti da minatore per Hytale

Tre elmetti con **luce dinamica** (si accende quando li indossi) e un **bonus di scavo** su pietra e minerali, in una progressione a tre livelli.

| Livello | Banco | Ingredienti | Luce (raggio) | Bonus scavo | Vita / Resist. |
|---|---|---|---|---|---|
| Cuoio (candela) | Banco da lavoro | 3 cuoio leggero, 2 fibre, 1 essenza di fuoco | 6, calda | +15% | +5 / 3% |
| Ferro (lanterna) | Banco dell'armaiolo, liv. 1 | elmetto di cuoio, 4 lingotti di ferro, 2 cuoio leggero, 2 essenze di fuoco | 9, gialla | +30% | +9 / 5% |
| Cobalto (cristallo) | Banco dell'armaiolo, liv. 2 | elmetto di ferro, 6 lingotti di cobalto, 2 cuoio pesante, 3 essenze di fulmine | 12, fredda | +50% | +12 / 6% |

Ogni livello richiede quello precedente come ingrediente, quindi si fa la progressione senza buttare via niente.

## Struttura

```
MinerHelmet/
├── build.gradle.kts
├── libs/                      ← qui va HytaleServer.jar (non incluso)
└── src/main/
    ├── java/it/minerhelmet/
    │   ├── MinerHelmetPlugin.java   classe principale, registra i sistemi
    │   ├── HelmetTier.java          i 3 livelli: luce e bonus (modifica qui)
    │   ├── HelmetLightSystem.java   accende/spegne la luce sul giocatore
    │   └── HelmetMiningSystem.java  aumenta il danno ai blocchi Rock_/Ore_
    └── resources/
        ├── manifest.json
        └── Server/
            ├── Item/Items/          i 3 elmetti con ricette (JSON)
            └── Languages/           nomi in inglese e italiano
```

## Compilare

1. Installa **Java 25** e IntelliJ IDEA (va bene la Community).
2. Copia `HytaleServer.jar` nella cartella `libs/`. Su Windows lo trovi in
   `%appdata%\Hytale\install\release\package\game\latest\Server\HytaleServer.jar`
3. Apri la cartella in IntelliJ come progetto Gradle ed esegui il task `jar`
   (oppure `gradle jar` da terminale).
4. Il plugin esce in `build/libs/MinerHelmet-1.0.0.jar`.

## Installare

Copia il jar in `%appdata%\Hytale\mods` (giocatore singolo) oppure nella cartella `mods/` del server, poi riavvia.
Per provarlo in creativo, cerca "Miner" nell'inventario creativo.

## Da controllare al primo avvio

Hytale è in Early Access e il codice non è stato provato contro un server vero, quindi alcune cose vanno verificate:

- **ServerVersion** nel `manifest.json` è `"*"`: funziona ma dà un avviso nel log. Metti la versione esatta del tuo server per toglierlo.
- **Intensità della luce**: se è troppo debole o troppo forte, cambia i numeri in `HelmetTier.java` (raggio e R, G, B).
- **ID degli ingredienti** (`Ingredient_Fire_Essence`, `Ingredient_Lightning_Essence`, ecc.): se una ricetta non compare, controlla l'ID esatto nell'Asset Editor e correggilo nel JSON.
- **Blocchi che contano per il bonus**: per ora quelli il cui ID inizia con `Rock_` o `Ore_`. Puoi aggiungerne altri in `HelmetMiningSystem.java`.
- **Cartella degli asset nel jar**: qui `Server/` sta alla radice del jar, come nella guida di hytalemodding.dev. Se gli elmetti non appaiono, prova a spostarla sotto `assets/`.

## Grafica

Per ora ogni elmetto usa il modello e l'icona dell'elmo vanilla da cui eredita (cuoio leggero, ferro, cobalto), quindi funziona subito senza grafica personalizzata.
Per un modello vero da minatore:

1. Crealo in **Blockbench** con il plugin Hytale (casco + lampada frontale).
2. Mettilo in `src/main/resources/Common/Items/MinerHelmet/` insieme alla texture, e l'icona in `Common/Icons/ItemsGenerated/`.
3. Aggiungi a ciascun JSON `"Model"`, `"Texture"` e `"Icon"` con i percorsi nuovi.

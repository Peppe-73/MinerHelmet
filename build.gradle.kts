plugins {
    java
}

group = "it.minerhelmet"
version = "1.0.0"

java {
    toolchain {
        // Hytale richiede Java 25 per i plugin
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

// Versione del server Hytale contro cui compilare.
// "latest.release" = l'ultima pubblicata. Per fissarne una precisa:
//   gradle jar -PhytaleVersion=2026.01.28-87d03be09
val hytaleVersion: String = (findProperty("hytaleVersion") as String?) ?: "latest.release"

repositories {
    mavenCentral()
    // Repository ufficiale di Hytale
    maven("https://maven.hytale.com/release") {
        content { includeGroup("com.hypixel.hytale") }
    }
    // Mirror della community, usato se quello ufficiale non risponde
    maven("https://repo.codemc.io/repository/hytale/") {
        content { includeGroup("com.hypixel.hytale") }
    }
}

dependencies {
    val localJar = file("libs/HytaleServer.jar")
    if (localJar.exists()) {
        // Se hai copiato il jar in libs/, si usa quello
        compileOnly(files(localJar))
    } else {
        // Altrimenti si scarica dal repository Maven
        compileOnly("com.hypixel.hytale:Server:$hytaleVersion")
    }
}

tasks.jar {
    archiveFileName.set("MinerHelmet-${project.version}.jar")

    // Blocca la compilazione se manca il manifest: senza, Hytale rifiuta il plugin
    doFirst {
        val manifest = file("src/main/resources/manifest.json")
        if (!manifest.exists()) {
            throw GradleException(
                "Manca src/main/resources/manifest.json! " +
                "Caricalo in quella cartella esatta del repository."
            )
        }
    }
}

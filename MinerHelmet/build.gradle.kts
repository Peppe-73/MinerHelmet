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

repositories {
    mavenCentral()
}

dependencies {
    // Copia qui HytaleServer.jar dalla tua installazione (vedi README.md).
    // compileOnly: il server lo fornisce già a runtime, non va incluso nel jar.
    compileOnly(files("libs/HytaleServer.jar"))
}

tasks.jar {
    archiveFileName.set("MinerHelmet-${project.version}.jar")
}

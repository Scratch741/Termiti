import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Testovací sestavení (debug, perf, náhled animací) zůstávají pod starým názvem, ať v telefonu nepřijdou o postup.
androidComponents {
    onVariants { v ->
        if (v.buildType != "release") v.applicationId.set(
            if (v.buildType == "debug" && project.hasProperty("fxPreview")) "com.example.termiti.fx" else "com.example.termiti.debug")
    }
}

android {
    namespace = "com.example.termiti"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        // Název balíčku v Obchodě Play: po prvním nahrání už NEJDE změnit. Kód zůstává v com.example.termiti (namespace).
        applicationId = "com.scratch.darkmage"
        minSdk = 26
        targetSdk = 36
        // Verzování: versionName = SemVer (MAJOR.MINOR.PATCH), hra je v beta fázi (0.x).
        // versionCode MUSÍ růst o 1 při každém vydaném buildu (požadavek Androidu pro update).
        versionCode = 60
        versionName = "0.12.10"
        // Nešifrované spojení smí jen zkušební buildy (místní server přes adb, viz --es server)
        manifestPlaceholders["cleartext"] = "true"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val props = Properties().apply {
        rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
    }
    val keystorePath = props["KEYSTORE_PATH"] as? String

    if (keystorePath != null) {
        signingConfigs {
            create("release") {
                storeFile     = file(keystorePath)
                storePassword = props["KEYSTORE_PASSWORD"] as? String ?: ""
                keyAlias      = props["KEY_ALIAS"]         as? String ?: ""
                keyPassword   = props["KEY_PASSWORD"]      as? String ?: ""
            }
        }
    }

    buildTypes {
        release {
            // R8: zmenšení a optimalizace kódu (pravidla v proguard-rules.pro – výčty se čtou
            // podle názvu). Zdroje se NEzmenšují: obrázky se hledají přes getIdentifier podle jména.
            isMinifyEnabled = true
            manifestPlaceholders["cleartext"] = "false"
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("release")
        }
        debug {
            // -PfxPreview: náhled animací (tools/fx_nahled.sh) vedle nainstalované hry, její data nechá být
            applicationIdSuffix = if (project.hasProperty("fxPreview")) ".fx" else ".debug"
        }
        // Měření plynulosti: stejná aplikace jako debug (balíček .debug, ladicí klíč, data
        // zůstanou), ale bez ladicího režimu – Compose v debuggable buildu běží výrazně pomaleji
        // a lag v něm neodpovídá tomu, co uvidí hráč. ./gradlew installPerf
        create("perf") {
            initWith(getByName("debug"))
            isDebuggable = false
            // stejně jako release – měří se to, co dostanou hráči
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            matchingFallbacks += listOf("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    testOptions {
        // android.util.Log a spol. v JVM testech vrací výchozí hodnoty místo výjimky
        // "not mocked" – CardRepository loguje chyby parsování.
        unitTests.isReturnDefaultValues = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// Testovací build jde nainstalovat i na Android 7 (Galaxy S8). Vydání pro Play zůstává od Androidu 8.
androidComponents {
    beforeVariants(selector().withBuildType("perf")) { it.minSdk = 24 }
}

tasks.withType<com.android.build.gradle.tasks.PackageApplication>().configureEach {
    if (name.endsWith("Release")) {
        doLast {
            val ver = android.defaultConfig.versionName ?: "0.0.0"
            outputDirectory.get().asFile
                .listFiles { f -> f.extension == "apk" }
                ?.forEach { apk -> apk.renameTo(File(apk.parent, "darkmage-$ver-release.apk")) }
        }
    }
}

// ── Synchronizace karet ze serveru ───────────────────────────────────────────
// Před každým buildem vygeneruje app/src/main/assets/cards.json z server/game/cards.js.
// Vyžaduje Node.js v PATH. Pokud node není dostupný, build pokračuje s poslední
// verzí cards.json (committed v repozitáři).
val syncCards by tasks.registering {
    group = "build"
    description = "Generates cards.json from server/game/cards.js"
    val outFile = file("src/main/assets/cards.json")
    val scriptFile = rootProject.file("server/game/export_cards_json.js")
    outputs.file(outFile)
    inputs.file(scriptFile)
    inputs.file(rootProject.file("server/game/cards.js"))
    doLast {
        outFile.parentFile.mkdirs()
        try {
            val process = ProcessBuilder("node", scriptFile.absolutePath)
                .redirectErrorStream(false)
                .start()
            val output = process.inputStream.readBytes()
            val exitCode = process.waitFor()
            if (exitCode != 0) {
                logger.warn("syncCards: node exited with $exitCode, using existing cards.json")
            } else {
                outFile.writeBytes(output)
                logger.lifecycle("syncCards: cards.json updated (${outFile.length()} bytes)")
            }
        } catch (e: Exception) {
            logger.warn("syncCards: node not available (${e.message}), using existing cards.json")
        }
    }
}
tasks.named("preBuild") { dependsOn(syncCards) }

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    testImplementation(libs.junit)
    // android.jar má org.json jen jako stub ("Stub!") – skutečná implementace pro JVM testy,
    // které načítají cards.json přes CardRepository (EngineSimulation).
    testImplementation("org.json:json:20240303")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    // WebSocket pro Online multiplayer
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
// Serializace profilu a questů (PlayerProfileManager, QuestManager)
    implementation(libs.kotlinx.serialization.json)
    // Přihlášení a záloha postupu do účtu Google (CloudSave)
    implementation(libs.play.services.games)
}
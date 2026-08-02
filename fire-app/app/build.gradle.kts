plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val releaseKeystorePath = providers.environmentVariable("MAX_PUZZLES_KEYSTORE_PATH").orNull
val releaseKeystorePassword = providers.environmentVariable("MAX_PUZZLES_KEYSTORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("MAX_PUZZLES_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("MAX_PUZZLES_KEY_PASSWORD").orNull
val hasReleaseSigning = listOf(
    releaseKeystorePath,
    releaseKeystorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
).all { !it.isNullOrBlank() }

android {
    namespace = "com.maxpuzzles.fire"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.maxpuzzles.fire"
        minSdk = 22
        targetSdk = 35
        versionCode = 11
        versionName = "1.5.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(requireNotNull(releaseKeystorePath))
                storePassword = requireNotNull(releaseKeystorePassword)
                keyAlias = requireNotNull(releaseKeyAlias)
                keyPassword = requireNotNull(releaseKeyPassword)
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures { compose = true }

    sourceSets.getByName("main").assets.srcDir("../../ios-app/MaxPuzzles/Resources/Sounds")

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    lint {
        // Fire OS compatibility is validated against this pinned, known-good AndroidX set.
        disable += "GradleDependency"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.02.00"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.02.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}

val verifyPortedContent by tasks.registering {
    group = "verification"
    description = "Checks the audited iOS content packs embedded in the Fire app."
    doLast {
        val assets = file("src/main/assets")
        val drawables = file("src/main/res/drawable-nodpi")
        val rawAudio = file("src/main/res/raw")
        val sharedVictoryTrack = file("../../ios-app/MaxPuzzles/Resources/Sounds/victory_music.m4a")
        val dotJson = assets.resolve("dot_catalog.json").readText()
        val starJson = assets.resolve("star_words.json").readText()
        val cometJson = assets.resolve("comet_glyphs.json").readText()
        check(Regex("\"id\":\"reference-").findAll(dotJson).count() == 84) {
            "Dot catalog must contain exactly 84 audited puzzles"
        }
        check(Regex("\"mask\":\"dot_mask_").findAll(dotJson).count() == 406) {
            "Dot catalog must contain exactly 406 semantic masks"
        }
        check(drawables.listFiles().orEmpty().count { it.name.startsWith("dot_art_") } == 84)
        check(drawables.listFiles().orEmpty().count { it.name.startsWith("dot_mask_") } == 406)
        check(Regex("\"character\":").findAll(cometJson).count() == 62) {
            "Comet catalog must contain exactly 62 glyphs"
        }
        check(rawAudio.listFiles().orEmpty().count { it.name.startsWith("phoneme_") && it.extension == "m4a" } == 44) {
            "Comet Writer must contain all 44 reviewed British-English phoneme recordings"
        }
        check(sharedVictoryTrack.isFile) { "Circuit Challenge must package the iOS victory track" }
        fun wordArrayCount(key: String): Int {
            val body = Regex("\\\"$key\\\":\\[(.*?)]").find(starJson)?.groupValues?.get(1)
                ?: error("Star catalog is missing $key")
            return Regex("\\\"[^\\\"]+\\\"").findAll(body).count()
        }
        check(wordArrayCount("starter") == 24)
        check(wordArrayCount("soundPatterns") == 24)
        check(wordArrayCount("tricky") == 45)
        check(wordArrayCount("days") == 7)
        check(wordArrayCount("mixed") == 100)
        check(Regex("\\\"[^\\\"]+\\\":\\\"[^\\\"]+\\\"")
            .findAll(starJson.substringAfter("\"contexts\":{")).count() == 100) {
            "Star catalog must contain exactly 100 authored contexts"
        }
        check(Regex("We |The |I |Our |Please |A |My |It |They |She |He |Bees |Can |Mum ")
            .findAll(starJson).count() >= 80) {
            "Star catalog is missing authored context sentences"
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(verifyPortedContent)
}

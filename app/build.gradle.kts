import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    // The compiler plugin that writes the serializers. Without it every @Serializable class has
    // no generated serializer, and kotlinx falls back to a reflective lookup by type that fails at
    // runtime with "Serializer for class 'x' is not found" (1.0.16 shipped like that).
    alias(libs.plugins.kotlin.serialization)
}

// The release keystore never enters the repo. CI writes this file from a secret
// before assembleRelease; a workstation writes it by hand. Absent, release
// builds are unsigned rather than silently signed with the debug key.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

// The commit the screenshot harness stamps its renders with, and whether the tree it drew from
// was clean. A render set that cannot say which commit drew it is one the conformance script
// refuses to check, so an unknown answer has to be sayable rather than silently absent.
val gitSha: String = runCatching {
    providers.exec { commandLine("git", "rev-parse", "HEAD") }.standardOutput.asText.get().trim()
}.getOrDefault("")
// Three answers, not two: a status read that fails must not look like a clean tree. Untracked
// files are asked for explicitly, because status.showUntrackedFiles=no in someone's config would
// otherwise hide a new source file and stamp the renders clean.
val gitState: String = runCatching {
    val status = providers.exec {
        commandLine("git", "status", "--porcelain", "--untracked-files=all")
    }.standardOutput.asText.get().trim()
    if (status.isEmpty()) "clean" else "dirty"
}.getOrDefault("unknown")

android {
    namespace = "com.eyadmkv.nagham"
    compileSdk = 37
    // Compose 1.13 (BOM 2026.12.00) requires the 37.1 platform.
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "com.eyadmkv.nagham"
        minSdk = 26
        targetSdk = 35
        versionCode = 21
        versionName = "1.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Only the locales the app ships. Everything else falls back to ar.
        androidResources.localeFilters += listOf("ar", "en")
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            // Robolectric reads the merged manifest and resources, so it needs
            // them on the unit-test classpath.
            isIncludeAndroidResources = true
            all {
                // The screenshot harness draws 1080x2340 bitmaps through Robolectric's native
                // graphics, and the player screen is a whole Compose tree with haze and a
                // decoding cover on top of that. Each frame is about 10 MB and the suite now
                // draws close to sixty of them: at 1250m the JVM threw OutOfMemoryError partway
                // through PlayerScreenshotTest, which failed every class after it and then left
                // the worker wedged. 3g holds the frames still in flight plus the Compose trees
                // behind them, and every capture now recycles its bitmap, so this is headroom
                // rather than the working set.
                it.maxHeapSize = "3g"
                it.testLogging {
                    events("passed", "skipped", "failed")
                }
                // MockK instruments the class under test through a self-attaching agent.
                it.jvmArgs("-Djdk.attach.allowAttachSelf=true", "-XX:+EnableDynamicAgentLoading")
                // A filtered run leaves the screenshots it did not draw from an earlier run in
                // build/screens, and the conformance script would measure that older file and
                // pass without having measured this revision. The directory is emptied before
                // every test run, so what the script sees is only what the run just drew.
                it.doFirst {
                    val screens = it.project.layout.buildDirectory.dir("screens")
                    it.project.delete(screens)
                }
                // What the run stamps its renders with: the commit, and whether the tree it drew
                // from was clean. Empty means git could not be read, which the stamp says out
                // loud instead of guessing a revision.
                it.systemProperty("nagham.gitSha", gitSha)
                it.systemProperty("nagham.gitState", gitState)
                // The screenshots are a declared output, so deleting build/screens makes the task
                // out of date and draws them again instead of leaving the check with no stamp.
                it.outputs.dir(it.project.layout.buildDirectory.dir("screens"))
                // And the task is never restored from cache: a cached run would hand the check a
                // stamp from whichever commit filled the cache.
                it.outputs.cacheIf { false }
                // The commit is an input, not just something the run writes down. Without this a
                // commit that changes no test input leaves the task UP-TO-DATE, and the check
                // would be handed yesterday's stamp for today's HEAD.
                it.inputs.property("nagham.gitSha", gitSha)

            }
        }
    }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
    }
}

dependencies {
    // Frosted glass: the lifted player chrome is built on Haze. Apache-2.0; real blur is a
    // RenderEffect on API 31+, and below that Haze falls back to a translucent scrim, which is
    // what Nagham draws today anyway. See ui/player/PlayerFrost.kt for the decision.
    implementation(libs.haze)
    implementation(libs.haze.materials)
    // Streaming: the protocol lives in InnerTubeX, the app owns the token and the player.
    implementation(libs.innertubex)
    // The library brings ktor-client-core but no engine.
    implementation(libs.ktor.client.okhttp)
    // It also sends every request body as a @Serializable object, which ktor can only serialize
    // with a content converter installed on the client (InnerTubeStreamClient).
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    implementation(libs.media3.common)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation("androidx.palette:palette-ktx:1.0.0")
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.robolectric)
    // The search screen reads the streaming repository where it uses it, and that client cannot
    // be built in this JVM (it targets a newer one), so the harness fakes it. Test scope only.
    testImplementation(libs.mockk)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.truth)
}

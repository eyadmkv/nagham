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

android {
    namespace = "com.eyadmkv.nagham"
    compileSdk = 37
    // Compose 1.13 (BOM 2026.12.00) requires the 37.1 platform.
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "com.eyadmkv.nagham"
        minSdk = 26
        targetSdk = 35
        versionCode = 20
        versionName = "1.0.19"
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
                // Robolectric with native graphics draws a whole Compose screen; the default
                // 512m heap cannot hold one.
                it.maxHeapSize = "1250m"
                it.testLogging {
                    events("passed", "skipped", "failed")
                }
                // MockK instruments the class under test through a self-attaching agent.
                it.jvmArgs("-Djdk.attach.allowAttachSelf=true", "-XX:+EnableDynamicAgentLoading")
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

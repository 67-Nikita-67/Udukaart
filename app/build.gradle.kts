import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.baselineprofile)
}

val localProperties = Properties().apply {

    val file = rootProject.file("local.properties")

    if (file.exists()) {
        file.inputStream().use {
            load(it)
        }
    }
}

val signingProperties = Properties().apply {

    val file = rootProject.file("keystore.properties")

    if (file.exists()) {
        file.inputStream().use {
            load(it)
        }
    }
}

val releaseSigningReady = listOf(
    "storeFile",
    "storePassword",
    "keyAlias",
    "keyPassword"
).all {

    !signingProperties.getProperty(it).isNullOrBlank()
}

val mapsApiKey =
    localProperties.getProperty("MAPS_API_KEY") ?: ""

val diagnosticsOverride =
    providers.gradleProperty("udukaart.diagnostics")
        .map { it.toBooleanStrict() }

val releaseMinify =
    providers.gradleProperty("udukaart.minify")
        .map { it.toBooleanStrict() }
        .orElse(true)

android {

    namespace = "ee.ut.udukaart"

    compileSdk = 36

    defaultConfig {

        manifestPlaceholders["MAPS_API_KEY"] =
            mapsApiKey

        buildConfigField(
            "boolean",
            "HAS_MAPS_KEY",
            mapsApiKey.isNotBlank().toString()
        )

        applicationId = "ee.ut.udukaart"

        minSdk = 29

        targetSdk = 36

        versionCode = 1000099

        versionName = "1.0.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {

        if (releaseSigningReady) {

            create("release") {

                storeFile = rootProject.file(
                    signingProperties.getProperty("storeFile")
                )

                storePassword =
                    signingProperties.getProperty("storePassword")

                keyAlias =
                    signingProperties.getProperty("keyAlias")

                keyPassword =
                    signingProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {

        debug {

            buildConfigField(
                "boolean",
                "DIAGNOSTICS",
                diagnosticsOverride
                    .orElse(true)
                    .get()
                    .toString()
            )
        }

        release {

            isDebuggable = false

            isMinifyEnabled = releaseMinify.get()

            isShrinkResources = releaseMinify.get()

            proguardFiles(
                getDefaultProguardFile(
                    "proguard-android-optimize.txt"
                ),
                "proguard-rules.pro"
            )

            if (releaseSigningReady) {

                signingConfig =
                    signingConfigs.getByName("release")
            }

            buildConfigField(
                "boolean",
                "DIAGNOSTICS",
                diagnosticsOverride
                    .orElse(false)
                    .get()
                    .toString()
            )
        }
    }

    kotlinOptions {

        jvmTarget = "11"
    }

    compileOptions {

        sourceCompatibility =
            JavaVersion.VERSION_11

        targetCompatibility =
            JavaVersion.VERSION_11
    }

    buildFeatures {

        compose = true

        buildConfig = true
    }

    testOptions {

        unitTests.isIncludeAndroidResources = true
    }

    sourceSets["androidTest"]
        .assets.srcDir("$projectDir/schemas")
}

ksp {

    arg(
        "room.schemaLocation",
        "$projectDir/schemas"
    )
}

dependencies {

    implementation(libs.androidx.profileinstaller)

    testImplementation(
        platform(libs.androidx.compose.bom)
    )

    testImplementation(
        "androidx.compose.ui:ui-test-junit4"
    )

    "baselineProfile"(project(":benchmark"))

    debugImplementation(
        "androidx.compose.ui:ui-test-manifest"
    )

    debugImplementation(
        "com.squareup.leakcanary:leakcanary-android:2.14"
    )

    implementation(
        "androidx.work:work-runtime-ktx:2.10.1"
    )

    testImplementation(
        "androidx.work:work-testing:2.10.1"
    )

    implementation(libs.androidx.core.ktx)

    implementation(libs.androidx.lifecycle.runtime.ktx)

    implementation(libs.androidx.activity.compose)

    implementation(
        platform(libs.androidx.compose.bom)
    )

    implementation(libs.androidx.ui)

    implementation(libs.androidx.ui.tooling.preview)

    implementation(libs.androidx.material3)

    implementation(libs.androidx.material.icons)

    implementation(libs.androidx.datastore.preferences)

    implementation(libs.androidx.core.splashscreen)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)

    testImplementation(libs.kotlinx.coroutines.test)

    testImplementation(libs.turbine)

    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.androidx.room.runtime)

    implementation(libs.androidx.room.ktx)

    ksp(libs.androidx.room.compiler)

    testImplementation(libs.robolectric)

    testImplementation(libs.androidx.test.core)

    testImplementation(libs.androidx.room.testing)

    androidTestImplementation(libs.androidx.room.testing)

    androidTestImplementation(libs.androidx.test.runner)

    androidTestImplementation(libs.androidx.test.junit)

    implementation(libs.retrofit)

    implementation(libs.okhttp)

    implementation(libs.okhttp.logging)

    implementation(libs.retrofit.kotlinx.serialization)

    testImplementation(libs.okhttp.mockwebserver)

    implementation(libs.play.services.location)

    implementation(libs.play.services.maps)

    implementation(libs.maps.compose)

    implementation(
        "androidx.exifinterface:exifinterface:1.3.7"
    )

    implementation(
        "io.coil-kt:coil-compose:2.7.0"
    )
}
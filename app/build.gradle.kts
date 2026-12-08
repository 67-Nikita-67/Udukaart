plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}
val diagnosticsOverride =
    providers.gradleProperty("udukaart.diagnostics")
        .map { it.toBooleanStrict() }

android{
    namespace = "ee.ut.udukaart"
    compileSdk = 36

    defaultConfig {
        applicationId = "ee.ut.udukaart"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.7"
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
            isMinifyEnabled = false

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

    kotlinOptions{
        jvmTarget = "11"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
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
}
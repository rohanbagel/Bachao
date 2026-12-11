import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val localProperties = Properties().apply {
    val settingsFile = rootProject.file("local.properties")
    if (settingsFile.isFile) settingsFile.inputStream().use(::load)
}

val supabaseUrl = (providers.environmentVariable("SUPABASE_URL").orNull
    ?: localProperties.getProperty("SUPABASE_URL")).orEmpty().trim()
val supabasePublishableKey = (providers.environmentVariable("SUPABASE_PUBLISHABLE_KEY").orNull
    ?: localProperties.getProperty("SUPABASE_PUBLISHABLE_KEY")).orEmpty().trim()

require(supabaseUrl.isEmpty() || Regex("""https://[a-zA-Z0-9.-]+/?""").matches(supabaseUrl)) {
    "SUPABASE_URL must be the HTTPS project URL."
}
require(supabasePublishableKey.isEmpty() ||
    Regex("""sb_publishable_[a-zA-Z0-9_-]+""").matches(supabasePublishableKey)
) {
    "Use the Supabase publishable key for the Android app."
}

android {
    namespace = "com.rohan.bachao"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.rohan.bachao"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", "\"$supabasePublishableKey\"")
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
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
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

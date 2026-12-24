plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val snakeTheme: String = providers.gradleProperty("snake.theme").getOrElse("CLASSIC").trim().uppercase()
require(snakeTheme in setOf("CLASSIC", "NEON", "RETRO")) {
    "snake.theme must be CLASSIC, NEON or RETRO, not $snakeTheme"
}

android {
    namespace = "com.khl.snakeonwatch"
    compileSdk = 37

    defaultConfig {
        // Keeps the original ID: changing it would install a second app and lose the saved best score.
        applicationId = "com.khl.watchsnake"
        minSdk = 34
        targetSdk = 36
        versionCode = 2
        versionName = "1.1"
        buildConfigField("String", "THEME", "\"$snakeTheme\"")
        manifestPlaceholders["themeIcon"] = "@mipmap/ic_launcher_${snakeTheme.lowercase()}"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Personal sideload build: signed with this computer's debug key.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.wear.compose.material3)
    implementation(libs.wear.compose.foundation)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.datastore.preferences)
    testImplementation(libs.junit)
}

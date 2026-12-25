plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.tsagent.app"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.tsagent.app"
        minSdk = 26
        targetSdk = 34
        versionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull() ?: 1
        versionName = (project.findProperty("versionName") as String?) ?: "0.1"
    }
    // Real signing key (optional): set via GitHub secrets so that updates install over older versions.
    val ks = System.getenv("KEYSTORE_FILE")
    signingConfigs {
        if (ks != null && File(ks).exists()) {
            create("release") {
                storeFile = File(ks)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            // shrink and scramble the code, so the APK is hard to read and copy
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    // QR code and barcode encoding and decoding (pure Java, no camera needed)
    implementation("com.google.zxing:core:3.5.3")
    // Google sign-in for the Google Drive backup
    implementation("com.google.android.gms:play-services-auth:21.2.0")
    // on-device person segmentation for the background remover (free, no internet at run time)
    implementation("com.google.mlkit:segmentation-selfie:16.0.0-beta6")
    // video compression (re-encodes to a smaller size)
    implementation("androidx.media3:media3-transformer:1.4.1")
    implementation("androidx.media3:media3-effect:1.4.1")
    // Firebase Realtime Database for TS Chat (connected at runtime with the TS Chat project settings)
    implementation("com.google.firebase:firebase-database:21.0.0")
    implementation("com.google.firebase:firebase-common:21.0.0")
}

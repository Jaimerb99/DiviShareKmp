import java.util.Properties

plugins {
    // No kotlin-android plugin: Kotlin support is built into AGP 9
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

// Firebase, that wakes the app up when there is news. Without its file the app is the same and asks by itself (see BUILDING.md)
if (file("google-services.json").exists()) apply(plugin = "com.google.gms.google-services")

// Release signing comes from keystore.properties (see BUILDING.md); the file is never committed
val keystoreProperties = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

// DiviShare-v1.1.0-release.aab and DiviShare-v1.1.0-debug.apk instead of androidApp-release.aab
base.archivesName = "DiviShare-v${rootProject.extra["appVersionName"]}"

android {
    namespace = "com.jrb.divishare"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.jrb.divishare"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        // Both come from appVersionName in gradle.properties (see the root build file)
        versionCode = rootProject.extra["appVersionCode"] as Int
        versionName = rootProject.extra["appVersionName"] as String
    }
    signingConfigs {
        if (keystoreProperties.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            // Without a keystore the release APK is signed with the debug key, so it can still be installed to test
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// Google Play rejects a bundle signed with the debug key, so it is not built without the real one
val hasReleaseKeystore = keystoreProperties.isNotEmpty()
tasks.matching { it.name == "bundleRelease" }.configureEach {
    val signed = hasReleaseKeystore
    doFirst {
        check(signed) { "Missing keystore.properties: the bundle for Google Play needs the release key (see BUILDING.md)" }
    }
}

dependencies {
    implementation(projects.composeApp)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.koin.android)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.compose.uiToolingPreview)

    // Needed so Android Studio can render @Preview composables from the shared module
    debugImplementation(libs.compose.uiTooling)
}

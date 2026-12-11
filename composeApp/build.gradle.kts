import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    // AGP 9: Android target of a KMP module comes from this plugin (not com.android.application/library)
    alias(libs.plugins.androidKmpLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)

    alias(libs.plugins.room)
    alias(libs.plugins.ksp)

    alias(libs.plugins.kotlin.serialization)
}

// Exposes appVersionName (gradle.properties) to the shared code, so screens never hardcode the version
val generateAppVersion by tasks.registering {
    val version = rootProject.extra["appVersionName"] as String
    val outputDir = layout.buildDirectory.dir("generated/appVersion")
    inputs.property("version", version)
    outputs.dir(outputDir)
    doLast {
        val file = outputDir.get().asFile.resolve("com/jrb/divishare/AppVersion.kt")
        file.parentFile.mkdirs()
        file.writeText("package com.jrb.divishare\n\n/** Generated from appVersionName in gradle.properties. */\nconst val APP_VERSION = \"$version\"\n")
    }
}

kotlin {

    compilerOptions.freeCompilerArgs.add("-Xexpect-actual-classes") // avoid compilation warning on expect/actual classes

    android {
        // Must differ from the app namespace declared in :androidApp
        namespace = "com.jrb.divishare.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }

        // Required so Compose Multiplatform resources (Res.*) are packaged for Android
        androidResources {
            enable = true
        }
    }

    // Apple x86_64 (iosX64) is no longer supported by Kotlin / Compose Multiplatform
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    jvm("desktop")

    sourceSets {
        val desktopMain by getting

        androidMain.dependencies {
            implementation(libs.koin.android)
            // OkHttp instead of the Android engine, which cannot keep a WebSocket open
            implementation(libs.ktor.client.okhttp)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.work.runtime)
        }
        commonMain.configure { kotlin.srcDir(generateAppVersion) }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.componentsResources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.navigation.compose)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.savedstate)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.auth)
            implementation(libs.ktor.client.websockets)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)

            implementation(libs.material3)
            implementation(libs.compose.materialIconsExtended)

            implementation(libs.androidx.room.runtime)
            implementation(libs.sqlite.bundled)
            api(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            implementation(libs.kotlinx.datetime)

            // Preferences
            implementation(libs.datastore.preferences.core)

            // Images
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
        }
        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.ktor.client.java)
            implementation(libs.webcam.capture)
            implementation(libs.webcam.driver.native)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

// Keep the generated Res class in the same package the sources already import
compose.resources {
    packageOfResClass = "divishare.composeapp.generated.resources"
}

dependencies {
    // Room compiler must be added per target (generated code lives in each target's build dir)
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler) // Apple Silicon iOS simulators
    add("kspIosArm64", libs.androidx.room.compiler) // Real iOS devices
    add("kspDesktop", libs.androidx.room.compiler) // JVM desktop

    // Lets Android Studio render previews of shared code (the KMP library plugin has no debug variant)
    add("androidRuntimeClasspath", libs.compose.uiTooling)
}

compose.desktop {
    application {
        mainClass = "com.jrb.divishare.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "DiviShare"
            // MSI and DMG only accept numeric x.y.z with a major of at least 1
            packageVersion = rootProject.extra["appVersionName"] as String
            description = "Share expenses and settle up with friends"
            vendor = "DiviShare"

            // The packaged runtime only contains the modules listed here: these are the ones the HTTP client,
            // the database and the camera need beyond what the Compose plugin detects
            modules("java.sql", "java.net.http", "jdk.unsupported")

            macOS {
                iconFile.set(project.file("icons/icon.icns"))
                bundleID = "com.jrb.divishare"
                infoPlist {
                    extraKeysRawXml = """
                        <key>NSCameraUsageDescription</key>
                        <string>DiviShare uses the camera to take your profile photo.</string>
                    """.trimIndent()
                }
            }
            windows {
                iconFile.set(project.file("icons/icon.ico"))
                menuGroup = "DiviShare"
                shortcut = true
                // Must never change, so a new installer upgrades the one already installed
                upgradeUuid = "94025e8a-b066-4b4b-b80d-a126d7dd1193"
            }

            linux { iconFile.set(project.file("icons/icon.png")) }
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

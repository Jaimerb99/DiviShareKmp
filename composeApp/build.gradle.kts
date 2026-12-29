import java.security.MessageDigest
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    // AGP 9: Android target of a KMP module comes from this plugin (not com.android.application/library)
    alias(libs.plugins.androidKmpLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)

    alias(libs.plugins.room3)
    alias(libs.plugins.ksp)

    alias(libs.plugins.kotlin.serialization)
}

// The web target is optional (gradle.properties: web=true|false, or -Pweb=false for one build)
val webEnabled = providers.gradleProperty("web").map { it.toBoolean() }.getOrElse(true)

// Values from gradle.properties exposed to the shared code as constants, so the version and the address of the server are
// changed in one place and never written in Kotlin
val generateAppVersion by tasks.registering {
    fun prop(name: String) = providers.gradleProperty(name).get()
    val version = rootProject.extra["appVersionName"] as String
    val environment = prop("apiEnvironment")
    require(environment in setOf("local", "cloud")) { "apiEnvironment must be 'local' or 'cloud', found '$environment'" }
    val apiUrl = prop(if (environment == "cloud") "apiUrlCloud" else "apiUrlLocal")
    val outputDir = layout.buildDirectory.dir("generated/appVersion")
    inputs.property("version", version)
    inputs.property("apiUrl", apiUrl)
    outputs.dir(outputDir)
    doLast {
        val file = outputDir.get().asFile.resolve("com/jrb/divishare/AppVersion.kt")
        file.parentFile.mkdirs()
        file.writeText(
            "package com.jrb.divishare\n\n/** Generated from gradle.properties. */\nconst val APP_VERSION = \"$version\"\n\n" +
                "/** Address of the server, with the final slash. */\nconst val API_URL = \"$apiUrl\"\n"
        )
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

    if (webEnabled) {
        @OptIn(ExperimentalWasmDsl::class)
        wasmJs {
            outputModuleName = "composeApp"
            browser {
                commonWebpackConfig {
                    outputFileName = "composeApp.js"
                }
            }
            binaries.executable()
        }
    }

    sourceSets {
        val desktopMain by getting

        androidMain.dependencies {
            implementation(libs.koin.android)
            // OkHttp instead of the Android engine, which cannot keep a WebSocket open
            implementation(libs.ktor.client.okhttp)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.work.runtime)
            implementation(libs.sqlite.bundled)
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

            implementation(libs.androidx.room3.runtime)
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
            implementation(libs.sqlite.bundled)
            implementation(libs.webcam.capture)
            implementation(libs.webcam.driver.native)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.sqlite.bundled)
        }

        if (webEnabled) {
            wasmJsMain {
                languageSettings.optIn("kotlin.js.ExperimentalWasmJsInterop")
                dependencies {
                    implementation(libs.kotlinx.browser)
                    implementation(libs.ktor.client.js)
                    // The database of the browser: SQLite WASM in a Web Worker, kept in the private file system
                    implementation(libs.sqlite.web)
                    implementation(npm("sqlite-wasm-worker", file("sqlite-wasm-worker")))
                    // The hours of each place in the world, which a browser does not give to kotlinx-datetime
                    implementation(npm("@js-joda/timezone", "2.3.0"))
                }
            }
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
    add("kspAndroid", libs.androidx.room3.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room3.compiler) // Apple Silicon iOS simulators
    add("kspIosArm64", libs.androidx.room3.compiler) // Real iOS devices
    add("kspDesktop", libs.androidx.room3.compiler) // JVM desktop
    if (webEnabled) add("kspWasmJs", libs.androidx.room3.compiler) // Browser

    // Lets Android Studio render previews of shared code (the KMP library plugin has no debug variant)
    add("androidRuntimeClasspath", libs.compose.uiTooling)
}

// The web database needs the worker of AndroidX (scripts/fetch-sqlite-web-worker.sh downloads it once, see docs/WEB.md).
// The check runs only when the web target is compiled, so the other platforms never need it.
if (webEnabled) {
    val checkSqliteWebWorker = tasks.register("checkSqliteWebWorker") {
        val worker = layout.projectDirectory.file("sqlite-wasm-worker/worker.js")
        doLast {
            check(worker.asFile.exists()) {
                "Falta composeApp/sqlite-wasm-worker/worker.js (el worker de SQLite para el navegador). " +
                    "Ejecuta ./scripts/fetch-sqlite-web-worker.sh una vez y vuelve a compilar. Ver docs/WEB.md."
            }
        }
    }
    // Before compiling and before npm installs the worker package, so the message is this one and not an npm error
    val needsWorker = setOf("compileKotlinWasmJs", "kotlinNpmInstall", "kotlinWasmNpmInstall")
    tasks.matching { it.name in needsWorker }.configureEach { dependsOn(checkSqliteWebWorker) }
    rootProject.tasks.matching { it.name in needsWorker }.configureEach { dependsOn(checkSqliteWebWorker) }

    // The service worker (sw.js) keeps the files of the site to open it without a connection. Here it learns which ones they
    // are, with a hash of each so that only what changes is downloaded again
    tasks.matching { it.name == "wasmJsBrowserDistribution" }.configureEach {
        val site = layout.buildDirectory.dir("dist/wasmJs/productionExecutable")
        doLast {
            val root = site.get().asFile
            val worker = root.resolve("sw.js")
            check(worker.exists()) { "No encuentro $worker: sin él la web no abriría sin conexión." }
            val files = root.walkTopDown()
                // emoji.ttf is only downloaded by those who need it (EmojiFont.wasmJs.kt)
                .filter { it.isFile && it != worker && it.name != "emoji.ttf" && it.extension !in setOf("map", "txt") }
                .sortedBy { it.path }
                .joinToString(", ") { file ->
                    val hash = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
                    "[\"${file.relativeTo(root).invariantSeparatorsPath}\", \"${hash.take(16)}\"]"
                }
            worker.writeText(worker.readLines().joinToString("\n") { if (it.startsWith("const FILES = ")) "const FILES = [$files];" else it })
        }
    }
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

room3 {
    schemaDirectory("$projectDir/schemas")
}

plugins {
    // Declared here (apply false) so each plugin is loaded once and shared by all subprojects
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidKmpLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.googleServices) apply false
}

// Single source of truth for the app version: appVersionName in gradle.properties (x.y.z, -PappVersionName overrides it)
val appVersionName = providers.gradleProperty("appVersionName").get()
val versionParts = appVersionName.split(".").map { it.toIntOrNull() }
require(versionParts.size == 3 && versionParts.none { it == null }) {
    "appVersionName must look like x.y.z (digits only), found '$appVersionName'"
}
val (major, minor, patch) = versionParts.map { it!! }
// 1.2.3 -> 10203: grows with every release as long as minor and patch stay below 100
val appVersionCode = major * 10_000 + minor * 100 + patch

extra["appVersionName"] = appVersionName
extra["appVersionCode"] = appVersionCode

// Xcode reads the version from this generated file (included by Config.xcconfig), so iOS follows the same value
val syncIosVersion by tasks.registering {
    val target = layout.projectDirectory.file("iosApp/Configuration/Version.xcconfig")
    val content = "MARKETING_VERSION=$appVersionName\nCURRENT_PROJECT_VERSION=$appVersionCode\n"
    inputs.property("content", content)
    outputs.file(target)
    doLast { target.asFile.writeText(content) }
}

// Any Android build (including the IDE sync-and-build) refreshes it, so it never lags behind gradle.properties
subprojects {
    tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(syncIosVersion) }
}

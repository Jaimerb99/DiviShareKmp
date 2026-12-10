# Building DiviShare for real devices

All commands run from the project root. The app talks to the server set in
`composeApp/src/commonMain/kotlin/com/jrb/divishare/data/remote/config/ApiConfig.kt`
(`BASE_URL`). A device cannot reach `localhost`: to test against a server on your computer use its
address in the local network.

## Android

| Goal | Command | Output |
|:-----|:--------|:-------|
| APK to test (debug) | `./gradlew :androidApp:assembleDebug` | `androidApp/build/outputs/apk/debug/androidApp-debug.apk` |
| APK to share | `./gradlew :androidApp:assembleRelease` | `androidApp/build/outputs/apk/release/androidApp-release.apk` |
| Bundle for Google Play | `./gradlew :androidApp:bundleRelease` | `androidApp/build/outputs/bundle/release/androidApp-release.aab` |

Install on a phone with USB debugging on: `adb install -r <apk>`. Or copy the APK to the phone and open it
(allow installing from that source).

### Signing the release build

Without a keystore the release APK is signed with the debug key: fine to test, not for Google Play.
To sign it for real:

```bash
keytool -genkeypair -v -keystore release.jks -alias divishare -keyalg RSA -keysize 2048 -validity 10000
cp keystore.properties.example keystore.properties   # then fill in the passwords
```

`keystore.properties` and the keystore are ignored by Git. Keep a backup of the keystore: if it is lost, updates
of the same app can no longer be published. Raise the version per build with
`-PappVersionCode=2 -PappVersionName=1.1`.

## iOS

Needs a Mac with Xcode. The Gradle framework is built by the Xcode project itself.

1. Put your Apple team in `iosApp/Configuration/Config.xcconfig` (`TEAM_ID=`).
2. Open `iosApp/iosApp.xcodeproj`, plug the iPhone in, choose it as the destination and press Run.
   The first time, trust the developer on the phone (Settings > General > VPN & Device Management).
3. For TestFlight or ad hoc: Product > Archive, then Distribute App.

Icons (light, dark and tinted) are in `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset`.

## Desktop

An installer is built for the system it runs on: the `.dmg` on macOS, the `.msi` on Windows (needs WiX Toolset 3)
and the `.deb` on Linux. Installers need a JDK 17 or newer with `jpackage`.

| Goal | Command |
|:-----|:--------|
| Run without installing | `./gradlew :composeApp:desktopRun` |
| Installer for this system | `./gradlew :composeApp:packageDistributionForCurrentOS` |
| Only one | `packageDmg`, `packageMsi` or `packageDeb` (same prefix `:composeApp:`) |
| Folder with the app, no installer | `./gradlew :composeApp:createDistributable` |

Output: `composeApp/build/compose/binaries/main/<dmg|msi|deb>/`.

On macOS an app that is not notarized is blocked the first time: open it with right click > Open.
The camera asks for permission the first time it is used.

## Without your own machine (GitHub Actions)

The workflows in `.github/workflows` build the app on clean GitHub runners, so you do not need a Mac for the `.dmg`
or a Windows PC for the `.msi`. Open the **Actions** tab, pick the workflow, press **Run workflow**, and download the
result from the **Artifacts** list of the finished run. They also run when a tag `v*` is pushed.

| Workflow | Produces | Artifact |
|:---------|:---------|:---------|
| Android APK | debug APK (signed with the debug key, installs anywhere) | `DiviShare-android-apk` |
| iOS build check | nothing: it only checks that the simulator build works | - |
| Linux installer | `.deb` | `DiviShare-linux-deb` |
| macOS installer | `.dmg` (not notarized) | `DiviShare-macos-dmg` |
| Windows installer | `.msi` | `DiviShare-windows-msi` |

The release APK/AAB for Google Play and the iOS TestFlight build are not made here: they need your keystore and Apple
account, so they stay local steps (see the Android and iOS sections above).

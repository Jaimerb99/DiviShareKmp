# Building and Releasing DiviShare

All commands run from the project root. The app talks to the server set in
`gradle.properties` (`apiEnvironment`: `cloud` or `local`). A device cannot reach `localhost`: to test against a server on your
computer use its address in the local network.

## Setting up to develop

### Prerequisites

- **JDK 17 or newer** (the Android Studio bundled JBR works).
- **Android Studio** recent enough for AGP 9.5 (the Kotlin Multiplatform plugin is recommended).
- For iOS: a Mac with **Xcode** and an Apple developer team (a free one is enough for a personal device).
- For the desktop installers: see [Desktop](#desktop).

### Clone and open

```bash
git clone https://github.com/<your-user>/DiviShareKmp.git
cd DiviShareKmp
```

Open the folder in Android Studio and let Gradle sync. There is no secret to configure to run the app: it talks to the
public server set in `gradle.properties` (see [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md#3-configuration)).

### Run it

| Platform | How                                                                                                           |
|:---------|:--------------------------------------------------------------------------------------------------------------|
| Web      | `./gradlew :composeApp:wasmJsBrowserDevelopmentRun`, then open `http://localhost:8081` (see [`docs/WEB.md`](docs/WEB.md)) |
| Desktop  | `./gradlew :composeApp:desktopRun` (fastest loop for UI work)                                                 |
| Android  | Run the `androidApp` configuration on an emulator or device, or `./gradlew :androidApp:installDebug`          |
| iOS      | Open `iosApp/iosApp.xcodeproj` in Xcode, choose a simulator or device and press Run                           |

For iOS, put your team in `iosApp/Configuration/Config.xcconfig` (`TEAM_ID=`). The Xcode build phase runs
`./gradlew :composeApp:embedAndSignAppleFrameworkForXcode` by itself, so Gradle does not have to be run first. The version Xcode shows comes from
`Version.xcconfig`, which Gradle keeps up to date (see [Versions and releases](#versions-and-releases)).

### Gradle tasks

| Task                                              | Purpose                                                  |
|:--------------------------------------------------|:---------------------------------------------------------|
| `./gradlew :composeApp:desktopRun`                | Runs the desktop app                                     |
| `./gradlew :androidApp:assembleDebug`             | Debug APK                                                |
| `./gradlew :androidApp:assembleRelease`           | Release APK                                              |
| `./gradlew :androidApp:bundleRelease`             | Android App Bundle for Google Play                       |
| `./gradlew :composeApp:packageDistributionForCurrentOS` | Desktop installer for the current system           |
| `./gradlew :composeApp:desktopTest`               | Runs the shared tests on the JVM                         |
| `./gradlew syncIosVersion`                        | Writes the app version into `iosApp/Configuration/Version.xcconfig` |

### Testing against a local server

Add `-PapiEnvironment=local` to the Gradle command to use `apiUrlLocal` of `gradle.properties` (`http://localhost:8080/`), which works for
the desktop and the browser. A phone or an emulator cannot reach your computer through `localhost`: change `apiUrlLocal` to the address
of your machine in the local network (for the Android emulator, `http://10.0.2.2:8080/`). Plain `http` addresses may need a cleartext
exception on Android and iOS; the production server uses HTTPS.

## Android

| Goal | Command | Output |
|:-----|:--------|:-------|
| APK to test (debug) | `./gradlew :androidApp:assembleDebug` | `androidApp/build/outputs/apk/debug/DiviShare-v<version>-debug.apk` |
| APK to share | `./gradlew :androidApp:assembleRelease` | `androidApp/build/outputs/apk/release/DiviShare-v<version>-release.apk` |
| Bundle for Google Play | `./gradlew :androidApp:bundleRelease` | `androidApp/build/outputs/bundle/release/DiviShare-v<version>-release.aab` |

Install on a phone with USB debugging on: `adb install -r <apk>`. Or copy the APK to the phone and open it
(allow installing from that source).

### Notices at once (Firebase)

Put the `google-services.json` of your Firebase project (package `com.jrb.divishare`) in `androidApp/`. Git ignores it. Without it the app
builds the same and asks for news every 15 minutes or more. The server needs its own key: see `docs/AVISOS.md` in the backend.

### Signing the release build

Without a keystore the release APK is signed with the debug key: fine to test, not for Google Play.
To sign it for real:

```bash
keytool -genkeypair -v -keystore release.jks -alias divishare -keyalg RSA -keysize 2048 -validity 10000
cp keystore.properties.example keystore.properties   # then fill in the passwords
```

`keystore.properties` and the keystore are ignored by Git. Keep a backup of the keystore: if it is lost, updates
of the same app can no longer be published. The version is described in [Versions and releases](#versions-and-releases).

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
result from the **Artifacts** list of the finished run. The files are named `DiviShare-v<version>.<extension>`.

The workflows and what each one produces are listed in [Continuous integration details](#continuous-integration-details).

The release APK/AAB for Google Play and the iOS TestFlight build are not made here: they need your keystore and Apple
account, so they stay local steps (see the Android and iOS sections above).

## Versions and releases

The version lives in one place: `appVersionName` in `gradle.properties` (digits only, `x.y.z`, major at least 1
because of the DMG). Everything else derives from it:

| Target | Value |
|:-------|:------|
| Android `versionName` / desktop `packageVersion` | `appVersionName` |
| Android `versionCode` / iOS build number | `major * 10000 + minor * 100 + patch` (`1.2.3` is `10203`) |
| iOS | `iosApp/Configuration/Version.xcconfig`, generated by `./gradlew syncIosVersion` (any Android build also refreshes it) |
| Release files | `DiviShare-v<version>.apk`, `.deb`, `.dmg`, `.msi` |

To publish a version:

```bash
# 1. Change appVersionName in gradle.properties, then refresh the iOS file and commit both
./gradlew syncIosVersion
git add gradle.properties iosApp/Configuration/Version.xcconfig
git commit -m "chore: release 1.1.0"

# 2. Tag it with a v in front and push
git tag v1.1.0
git push origin HEAD v1.1.0
```

The `Release` workflow starts with the tag, refuses it if it does not match `appVersionName`, builds the four
installers (and checks the iOS build), and attaches them to a GitHub release with generated notes. The APK is the debug
build, signed with the debug key. `-PappVersionName=1.1.0` on a Gradle command overrides the file for a single local build.

## Continuous integration details

Seven workflows in `.github/workflows` build the app on clean machines. Only `web-build.yml` runs by itself, when something of the app changes in `main`.

| Workflow                | Runner           | Command                                                  | Artifact                                  |
|:------------------------|:-----------------|:---------------------------------------------------------|:------------------------------------------|
| `android-apk.yml`       | `ubuntu-latest`  | `./gradlew :androidApp:assembleDebug`                    | `DiviShare-android-apk` (`DiviShare-v<version>.apk`) |
| `ios-build.yml`         | `macos-latest`   | `xcodebuild build` for the simulator, `ARCHS=arm64`      | none (it only checks that the build works) |
| `linux-installer.yml`   | `ubuntu-latest`  | `./gradlew :composeApp:packageDeb`                       | `DiviShare-linux-deb` (`DiviShare-v<version>.deb`) |
| `macos-installer.yml`   | `macos-latest`   | `./gradlew :composeApp:packageDmg`                       | `DiviShare-macos-dmg` (`DiviShare-v<version>.dmg`) |
| `windows-installer.yml` | `windows-latest` | `./gradlew.bat :composeApp:packageMsi`                   | `DiviShare-windows-msi` (`DiviShare-v<version>.msi`) |
| `web-build.yml`         | `ubuntu-latest`  | the production build for the browser                     | `web-app` (the folder to publish, see [`docs/WEB.md`](docs/WEB.md)) |
| `release.yml`           | `ubuntu-latest`  | calls the five above and publishes                       | a GitHub release with the four installers  |

The five that make installers or check iOS start by hand (**Actions > Run workflow**) or when `release.yml` calls them. Each one renames its file with
`.github/scripts/name-release-file.sh`, which reads the version from `gradle.properties`.

- All of them use JDK 21 (Temurin) and `setup-android` with `packages: ''`: `composeApp` also configures the Android target, so Gradle
  needs an SDK with its licenses accepted even for a desktop installer.
- The Android APK is the **debug** build, signed with the debug key, so it needs no secrets and installs on any device. The release
  signing (`keystore.properties`) stays a local step.
- The iOS job is not signed (`CODE_SIGNING_ALLOWED=NO`) and does not produce an `.ipa`: TestFlight and ad hoc builds still go through Xcode.
- The macOS installer is not notarized (see [Desktop](#desktop)). The Windows runner already includes WiX Toolset 3.

# DiviShare

Cross-platform app to split expenses in groups and settle up (in the spirit of Tricount or Splitwise). It is written
100% in Kotlin: **Kotlin Multiplatform** shares the logic and **Compose Multiplatform** shares the interface across
**Android, iOS and Desktop (JVM)**. It is the client of the [DiviShare backend](#17-backend-and-related-projects), a Ktor REST API.

## Table of Contents

1. [Overview](#1-overview)
2. [Features](#2-features)
3. [Tech Stack](#3-tech-stack)
4. [Getting Started](#4-getting-started)
5. [Configuration](#5-configuration)
6. [Project Structure](#6-project-structure)
7. [Architecture](#7-architecture)
8. [Offline-first and Local Accounts](#8-offline-first-and-local-accounts)
9. [Data Layer](#9-data-layer)
10. [Domain Layer](#10-domain-layer)
11. [Presentation Layer](#11-presentation-layer)
12. [Screens and Navigation](#12-screens-and-navigation)
13. [Platform-specific Code](#13-platform-specific-code)
14. [Localization, Theming and Resources](#14-localization-theming-and-resources)
15. [Building and Releasing](#15-building-and-releasing)
16. [Testing](#16-testing)
17. [Backend and Related Projects](#17-backend-and-related-projects)
18. [Known Limitations and Roadmap](#18-known-limitations-and-roadmap)
19. [Code Conventions](#19-code-conventions)
20. [License](#20-license)

---

## 1. Overview

Key design decisions:

- **One codebase for three platforms:** all logic and all UI live in `commonMain`. Only what the platforms really do
  differently (database path, address book, camera and gallery, image compression, device language and country) is
  written per platform with `expect` / `actual`.
- **Offline-first:** every screen reads from a local Room database and DataStore, and the network only refreshes them. The
  app opens, shows groups, expenses and balances, and (for accounts created offline) even lets you create data without a connection.
- **Client-generated UUIDs:** groups, expenses, splits and settlements get their id on the device, exactly what the
  backend expects, so a record created without a connection can be uploaded later without clashing.
- **Money in cents:** amounts are `Long` cents everywhere in the app and in the cache. Decimals only exist at the API
  boundary (the backend uses decimal amounts) and in text fields.
- **The device checks the server:** the balance of a group is computed on the device with the same algorithm as the
  server, and then contrasted with the server's. If they differ, the server's numbers win and the UI says so.
- **MVI everywhere:** each screen has a `Contract` (state, intents, effects), a `ViewModel` and a `Screen`. State flows
  down, intents flow up, navigation and messages are one-shot effects.
- **Ghost members:** a group can include people without an account (only a name). They take part in the balance like
  anyone else, and can later be claimed by a person who joins with an invitation code.

## 2. Features

**Accounts**
- Sign-up in two steps: the app asks the server to send a 6-digit code by email and the account is created only when it is
  entered. Phone and birth date are optional and are sent with the sign-up.
- Login with email and password, with sessions per device (`deviceId`), automatic token refresh and automatic return to
  the login screen when the session can no longer be renewed.
- Password recovery with an emailed PIN, also reachable from Settings (change password) with the email already filled in. It has two screens
  (email, then code and new password) but three server calls: the code is checked with `users/verify-pin` as soon as the sixth digit is typed,
  and `users/reset-password` checks it again when the new password is sent.
- **Offline account:** if the server cannot be reached while signing up, the user can keep using the app with an account that
  only exists on the device, and activate it later (see [section 8](#8-offline-first-and-local-accounts)).
- Profile: name, phone (with country prefix picker), birth date, gender, picture (gallery or camera), personal statistics
  and account deletion from Settings (the server anonymizes the account after a 30-day grace period; the groups keep what the person paid and owed).

**Groups**
- Create groups with a name, one of 24 icons and a currency (taken from the settings), with participants chosen from the
  device contacts (people who already use DiviShare), by searching an account by email, or typed by name.
- Add members later, rename the group, and **leave** a group (the person stays in the history as a former member). The creator can
  **remove** a member: tap the member's card, which shakes and shows a cross in place of the picture, and confirm.
- **Invitation codes:** 8 characters, valid 12 hours, for 1 to 12 uses; a new code replaces the previous one. Whoever joins sees a
  preview and can say "I am this person" to take over an existing placeholder or their own former member.
- The invitation code can be copied with one press.
- Activity log of the group (who created, edited, deleted, joined, left, paid or forgave, added a guest or a receipt), paged, with a Material icon per action and a color per person. Payments read as "A paid B" or "A registered that B paid C", and a payment to a guest is told apart in text and icon.
- **Live updates:** while the app is in front it keeps a WebSocket open (`/live`) and refreshes a group as soon as someone else changes it, without pulling.

**Expenses and balances**
- Expenses with a payer, an amount and a split: equal (the indivisible cents go to the first participants), by percentage or by exact amount.
  The three always add up exactly to the total.
- Live balance per member, suggested transfers ("who pays whom") with a detail of where each balance comes from, and
  registering payments (`PAID`) or forgiving a debt (`WAIVED`). Who may do each thing follows the server's rules.
- **Deleting an expense depends on how much of it was paid back** (rule RN-03, decided by splitting the expense among the people who owe it): if nobody paid
  their share it is deleted and the balances change; if everybody paid it is **archived**, which hides it from the list while its amounts stay in the balances and
  totals; if only some paid, deletion is refused with a message until it is paid in full.
- Receipt photo of an expense: taken or chosen, viewed full screen, kept on the device while offline and uploaded later.
- Total spent per group, plus an approximate value in the user's preferred currency when exchange rates are known.

**Extras**
- Currency calculator with rates published by the server, kept for offline use.
- Settings: default currency, appearance, whether to show previous names of members and the pending-sync mark, change password and delete account.
- Notifications of new expenses, payments and reminders: at once in the browser (Web Push), every 15 minutes or more on Android, without Firebase.
- Invitations with a link or a QR code that open the group in the app or in the browser.
- Reminders of a debt, in the app or with a message.
- Pictures of receipts that can be turned when they come out on their side.
- Categories (suggested from the name), a summary by category and by person, search, and export to a spreadsheet.
- Expenses that repeat every week, month or year.
- Lock with the fingerprint, the face or the code of the phone; the session is kept in the Keystore or the Keychain.
- Adaptive layout: bottom navigation on phones, list and detail side by side on wide windows (tablets, desktop).
- Four themes (follow the system, the opposite of the system, **Dracula** and **Paper**, a sober light one), English and Spanish.

## 3. Tech Stack

Versions come from `gradle/libs.versions.toml`.

| Area                | Technology                                                   | Version                          |
|:--------------------|:-------------------------------------------------------------|:---------------------------------|
| Language            | Kotlin (Multiplatform)                                       | `2.4.21`                         |
| UI                  | Compose Multiplatform, Material 3                            | CMP `1.12.2`, Material3 `1.12.0-alpha03` |
| Icons               | Material Icons Extended                                      | `1.7.3`                          |
| Navigation          | JetBrains `navigation-compose` (type-safe routes)            | `2.9.2`                          |
| Lifecycle           | JetBrains `lifecycle-viewmodel`, `lifecycle-runtime-compose` | `2.11.0`                         |
| Dependency injection| Koin (`core`, `compose`, `compose-viewmodel`, `android`)     | `4.2.0`                          |
| Network             | Ktor Client (`core`, `auth`, `content-negotiation`, `websockets`) | `3.4.1`                     |
| Ktor engines        | `okhttp` (Android), `darwin` (iOS), `java` (Desktop)         | `3.4.1`                          |
| Serialization       | `kotlinx.serialization` JSON                                 | `1.10.0`                         |
| Coroutines          | `kotlinx.coroutines` (Swing dispatcher on Desktop)           | `1.10.2`                         |
| Date and time       | `kotlinx-datetime`                                           | `0.7.1`                          |
| Local database      | Room 3 (KMP) with the bundled SQLite driver (a Web Worker in the browser), KSP | Room `3.0.3`, SQLite `2.7.1`, KSP `2.3.12` |
| Preferences         | DataStore Preferences                                        | `1.3.0`                          |
| Images              | Coil 3 (`coil-compose`, `coil-network-ktor3`)                | `3.6.3`                          |
| Desktop camera      | `webcam-capture` with the native driver (works on Apple Silicon) | `0.3.12`, driver `1.3.1`     |
| Android             | Android Gradle Plugin, Activity Compose, Core SplashScreen   | AGP `9.5.1`, `1.13.0`, `1.0.1`   |
| Build               | Gradle wrapper                                               | `9.6.0`                          |
| Tests               | `kotlin-test`, `kotlinx-coroutines-test`                     | -                                |

Android: `minSdk 24`, `targetSdk 36`, `compileSdk 37`. iOS: deployment target `15.3`, architectures `iosArm64` and
`iosSimulatorArm64` (Intel simulators are not supported by Kotlin/CMP any more).

## 4. Getting Started

### Prerequisites

- **JDK 17 or newer** (the Android Studio bundled JBR works).
- **Android Studio** recent enough for AGP 9.5 (the Kotlin Multiplatform plugin is recommended).
- For iOS: a Mac with **Xcode** and an Apple developer team (a free one is enough for a personal device).
- For the Desktop installers: see [section 15](#15-building-and-releasing).

### Clone and open

```bash
git clone https://github.com/<your-user>/DiviShareKmp.git
cd DiviShareKmp
```

Open the folder in Android Studio and let Gradle sync. There is no secret to configure to run the app: it talks to the
public server set in `ApiConfig` (see [Configuration](#5-configuration)).

### Run it

| Platform | How                                                                                                           |
|:---------|:--------------------------------------------------------------------------------------------------------------|
| Web      | `./gradlew :composeApp:wasmJsBrowserDevelopmentRun`, then open `http://localhost:8081` (see [docs/WEB.md](docs/WEB.md)) |
| Desktop  | `./gradlew :composeApp:desktopRun` (fastest loop for UI work)                                                 |
| Android  | Run the `androidApp` configuration on an emulator or device, or `./gradlew :androidApp:installDebug`          |
| iOS      | Open `iosApp/iosApp.xcodeproj` in Xcode, choose a simulator or device and press Run                           |

For iOS, put your team in `iosApp/Configuration/Config.xcconfig` (`TEAM_ID=`). The Xcode build phase runs
`./gradlew :composeApp:embedAndSignAppleFrameworkForXcode` by itself, so Gradle does not have to be run first.

### Gradle tasks

| Task                                              | Purpose                                                  |
|:--------------------------------------------------|:---------------------------------------------------------|
| `./gradlew :composeApp:desktopRun`                | Runs the desktop app                                     |
| `./gradlew :androidApp:assembleDebug`             | Debug APK                                                |
| `./gradlew :androidApp:assembleRelease`           | Release APK                                              |
| `./gradlew :androidApp:bundleRelease`             | Android App Bundle for Google Play                       |
| `./gradlew :composeApp:packageDistributionForCurrentOS` | Desktop installer for the current system           |
| `./gradlew :composeApp:desktopTest`               | Runs the shared tests on the JVM                         |

The full build guide is in [`BUILDING.md`](BUILDING.md).

### Testing against a local server

A phone or an emulator cannot reach your computer through `localhost`. Change `BASE_URL` in `ApiConfig` to the address of
your machine in the local network (for the Android emulator, `http://10.0.2.2:8080/`). `ApiConfig.LOCAL_API_URL` holds the
`localhost` address for the desktop app. Plain `http` addresses may need a cleartext exception on Android and
iOS; the production server uses HTTPS.

## 5. Configuration

There are no environment variables or `.properties` files to run the app. Everything is in code or in Gradle:

| What                          | Where                                                                                          |
|:------------------------------|:-----------------------------------------------------------------------------------------------|
| Server address                | `data/remote/config/ApiConfig.kt` (`BASE_URL`, currently `https://divishare.duckdns.org/`)     |
| Timeouts                      | `data/remote/ApiClientFactory.kt` (connect 10 s, request 30 s)                                 |
| Public (no token) endpoints   | `data/remote/ApiRoutes.kt` (`publicRoutes`)                                                    |
| Android release signing       | `keystore.properties` (ignored by Git, template in `keystore.properties.example`)              |
| App version (Android)         | `-PappVersionCode=2 -PappVersionName=1.1` on the Gradle command                                |
| App version (Desktop)         | `packageVersion` in `composeApp/build.gradle.kts`                                              |
| iOS team and bundle id        | `iosApp/Configuration/Config.xcconfig` (`TEAM_ID`, `BUNDLE_ID`, `APP_NAME`)                    |
| Reset the desktop preferences | Run the desktop app with the environment variable `CLEAN_START=true`: the DataStore is cleared on startup |

Every request sends `Accept-Language` with the device language, so the server answers its messages (validation errors,
emails) in English or Spanish.

### Permissions

| Platform | Permission                              | Why                                                  |
|:---------|:----------------------------------------|:-----------------------------------------------------|
| Android  | `INTERNET`                              | Talk to the server                                   |
| Android  | `READ_CONTACTS`                         | Find friends who already use the app (asked only when the user taps the button) |
| Android  | `FileProvider` (`file_paths.xml`)       | Lets the camera app write the profile picture        |
| iOS      | `NSContactsUsageDescription`            | Same contact search                                  |
| iOS      | `NSCameraUsageDescription`              | Profile picture                                      |
| macOS    | `NSCameraUsageDescription`              | Profile picture from the webcam (set in `nativeDistributions`) |

## 6. Project Structure

Gradle modules: `:composeApp` (all shared code and the Android/iOS/Desktop targets) and `:androidApp` (the thin Android
application: manifest, icons, `MainActivity`). The iOS host app is the Xcode project in `iosApp`.

```
DiviShareKmp
├── build.gradle.kts, settings.gradle.kts, gradle.properties
├── gradle/libs.versions.toml            # version catalog
├── BUILDING.md                          # how to produce APK / AAB / iOS / desktop installers
├── keystore.properties.example          # template for the Android release signing
├── androidApp                           # Android application module
│   ├── build.gradle.kts                 # signing, versionCode / versionName
│   └── src/main
│       ├── AndroidManifest.xml
│       ├── kotlin/com/jrb/divishare     # MainActivity (splash + edge-to-edge), MyApp (Koin start)
│       └── res                          # adaptive / monochrome launcher icons, theme, FileProvider paths
├── iosApp                               # Xcode project (SwiftUI host that embeds the Compose view)
│   ├── Configuration/Config.xcconfig    # TEAM_ID, BUNDLE_ID, APP_NAME
│   └── iosApp                           # iOSApp.swift, ContentView.swift, Info.plist, Assets.xcassets (icons)
└── composeApp
    ├── build.gradle.kts                 # targets, dependencies, Room KSP, desktop distributions
    ├── icons                            # icon.icns / icon.ico / icon.png for the desktop installers
    ├── schemas                          # Room schema exports
    └── src
        ├── commonMain
        │   ├── composeResources         # drawable (vector icons, illustrations), values (EN), values-es (ES)
        │   └── kotlin/com/jrb/divishare
        │       ├── App.kt               # theme + navigation host
        │       ├── di                   # Koin module (appModule)
        │       ├── domain               # model, repo (interfaces), usecase
        │       ├── data
        │       │   ├── datasource/local # Room (db, dao, entity) and DataStore (preferences)
        │       │   ├── remote           # Ktor client, routes, safeApiCall, datasources, dto
        │       │   ├── mapper           # DTO / entity <-> domain
        │       │   ├── sync             # outbox, SyncEngine, CacheRefresher, LiveUpdateClient
        │       │   └── repo             # repository implementations and the local-account machinery
        │       ├── platform             # expect declarations (images, device info)
        │       ├── presentation
        │       │   ├── common           # BaseViewModel, BaseContract, UiText, error messages, contacts lookup
        │       │   ├── component        # reusable composables (fields, buttons, sheets, dialogs, avatars...)
        │       │   ├── model            # GroupIcon
        │       │   ├── navigation       # Route, AppNavigation, SessionViewModel, bottom navigation items
        │       │   ├── screens          # one package per screen
        │       │   └── theme            # colors, dimensions, DiviShareTheme
        │       └── utils                # money, dates, validations, policies, contact keys, ids
        ├── androidMain                  # Room builder, DataStore path, contacts reader, camera / gallery, device info
        ├── iosMain                      # same pieces on iOS (NSLocale, Contacts framework, UIKit pickers)
        ├── desktopMain                  # main.kt, Room builder, webcam dialog, device info, per-user data folder
        ├── commonTest                   # shared tests (see Testing)
```

Screens live in `presentation/screens/<name>` with up to three files each: `<Name>Contract.kt`, `<Name>ViewModel.kt` and
`<Name>Screen.kt`. The screens are: `splash`, `onboarding`, `auth/login`, `auth/registration`, `auth/forgotpassword`,
`home` (and `home/tabs`), `newproject`, `joingroup`, `project`, `expense`, `activity`, `profile`, `calculator` and `settings`.

## 7. Architecture

Clean Architecture in three layers inside `commonMain`, with the dependency pointing inwards:

```
presentation  ->  domain  <-  data
(Compose, VM)    (models,    (Room, DataStore,
                  interfaces, Ktor, mappers,
                  use cases)  repository impls)
```

| Layer          | Responsibility                                                                                         |
|:---------------|:-------------------------------------------------------------------------------------------------------|
| `domain`       | Plain Kotlin: models, business rules that do not depend on a framework (balances, suggested transfers, profile statistics, currency conversion), repository **interfaces** and use cases. |
| `data`         | Repository implementations, the Room database, DataStore, the Ktor client, DTOs and mappers. Decides when to use the cache and when to call the server. |
| `presentation` | Compose screens and `ViewModel`s following MVI. Reaches the data only through repository interfaces and use cases. |
| `platform`     | `expect` declarations for what differs per platform. |
| `di`           | The single Koin module that wires everything. |

### Startup sequence

1. **Android:** `MyApp.onCreate` starts Koin with `dbModuleAndroid` (platform bindings) and `appModule`. `MainActivity`
   installs the system splash screen, enables edge-to-edge and sets `App()` as content.
2. **iOS:** `MainViewController()` starts Koin with `dbModuleiOS` and `appModule` the first time it composes, then shows `App()`.
3. **Desktop:** `main()` opens the window (with the app icon), starts Koin with `dbModuleJvm` and `appModule`, optionally clears the
   preferences (`CLEAN_START=true`) and shows `App()`.
4. `App()` reads the appearance setting, wraps `AppNavigation()` in `DiviShareTheme` and keeps the `/live` connection running while the app is in
   front (`LiveUpdateClient`). The navigation starts on the splash screen, which waits 1.5 s and
   goes to Home when there is a stored session or to the login otherwise.

### MVI

`BaseViewModel<UiState, UiIntent, UiEffect>` gives every screen the same machinery:

- `stateStateFlow` is a `StateFlow` that the screen collects with `collectAsStateWithLifecycle()`.
- `sendIntent(intent)` puts the intent in an unlimited `Channel`, consumed **one at a time** by `reduce(intent)`, so intents never race.
- `updateState { copy(...) }` changes the state atomically.
- `sendEffect(effect)` emits a one-shot event (navigation, snackbar) through a buffered `Channel` exposed as `effectFlow`.

```kotlin
class LoginViewModel(...) : BaseViewModel<LoginUiState, LoginUiIntent, LoginUiEffect>() {
    override val initialState = LoginUiState()
    override fun reduce(intent: LoginUiIntent) { when (intent) { /* ... */ } }
}
```

Screens receive state and a `onIntent` lambda; they contain no logic. Contracts are kept free of framework code and
the user-visible texts are never built in the ViewModel as plain strings but as `UiText` (below).

### Result and error model

Repositories never throw to the presentation layer:

- `DiviResult<T>` is `Success(data)` or `Error(DiviError)`. `map` transforms a success.
- `DiviError`: `NetworkError`, `Unauthorized`, `NotSupported`, `AccountNotActivated`, `Conflict(message)`, `Custom(message)` (a
  message the server wrote, already localized by it) and `Unknown`.
- `safeApiCall { ... }` wraps a network block and maps exceptions: cancellation is rethrown, `ApiException` with `401`
  becomes `Unauthorized`, `409` becomes `Conflict`, any other `4xx` with a body becomes `Custom`, serialization problems
  become `Unknown` and everything else (no connection, timeouts) becomes `NetworkError`. The server message is read from
  the JSON `message` field or from plain text.
- `UiText` is either `Resource(StringResource)` or `Dynamic(String)`, so a ViewModel can say "this message" without
  touching Compose; the screen resolves it with `asString()`. `DiviError.toUiText()` converts errors into messages.
- Feedback is shown with `showFeedback(message, SUCCESS | ERROR)` on a `SnackbarHostState`, drawn by `FeedbackSnackbarHost`.

### Dependency injection

All bindings are in `di/KoinModule.kt` (`appModule`), in four blocks:

1. **Data sources, clients and database:** `ApiConfig`, `PreferencesLocalDataSource`, `SessionLocalDataSource`, the
   `HttpClient`, `BearerTokenCache`, the remote data sources, `AppDatabase` and its four DAOs (`GroupDao`, `ExpenseDao`,
   `SettlementDao` and `PendingOperationDao`, the outbox).
2. **Repositories and sync:** `Outbox`, `CacheRefresher`, `SyncEngine` (also bound as `SyncTrigger`), `LiveUpdateClient`,
   `LocalLedger`, `LocalDataUploader` and the nine repositories bound to their interfaces.
3. **Use cases:** `factory` definitions.
4. **ViewModels:** `viewModel { ... }`, injected into screens with `koinViewModel()`.

Platform modules (`dbModuleAndroid`, `dbModuleiOS`, `dbModuleJvm`) provide the `DataStore<Preferences>` (with its file
path), the `ContactsReader` and the `BackgroundSync` of each platform (WorkManager on Android, `BGTaskScheduler` on iOS,
nothing on Desktop). The Room builder is resolved by `getDatabaseBuilder()` (`expect`/`actual`).

### Session and token handling

- `SessionLocalDataSource` stores the user id, email, access token, refresh token, device id, last profile and some flags in DataStore.
- The Ktor `Auth` plugin sends the bearer token on every request except the public routes (`ApiRoutes.isPublic`).
- On a `401`, `requestTokenRefresh` calls `users/refresh` with the refresh token and the device id and stores the new pair.
  Refresh tokens are single-use. If the server answers `401` to the refresh, the session is **cleared**.
- `SessionViewModel` (created by `AppNavigation`) observes whether a session exists. When it disappears while the user is on
  a screen that needs it (Home, Profile, New project; joining a group is a sheet inside New project), the navigation goes back to the login. Splash,
  onboarding and the sign-in screens are left alone.
- `BearerTokenCache.clear()` is called whenever the session changes, because Ktor caches the tokens it loaded.
- An account that only exists on the device has no tokens: it never refreshes and never loses its data because of it.
- Logging out is best effort: the local session is cleared even if the server cannot be reached, and the Room cache is wiped
  (it belongs to the account).

## 8. Offline-first and Local Accounts

### What works without a connection

Everything the app shows comes from Room (groups, members, expenses, splits, settlements) and DataStore (profile,
own picture, settings, exchange rates). Screens first show the cache and then refresh it:

- `refreshGroups()` downloads the groups with their members and **replaces** the cache in one transaction.
- `refreshExpenses(groupId)` and `refreshSettlements(groupId)` download every page (50 items each) and replace the cache of that group.
- Writes of groups, members, expenses and settlements (create, edit, delete) go to Room first and are queued to be sent
  to the server (see [Offline writes and sync](#offline-writes-and-sync)); they work without a connection.
- The database also holds queued changes, so it is migrated (`AutoMigration` 5 → 6). Only a database older than version 5, which
  was a pure cache, falls back to being dropped.

### Offline writes and sync

For an activated account every write goes through `LocalLedger`, which does three things in this order: queue the change in the
`pending_operation_table` (an outbox, with the request body as JSON), write the rows to Room with `syncState = PENDING`, and ask
the `SyncEngine` to sync. The ids of the group, members, expense, splits and settlement are generated once, when the change is
made, so a retry never duplicates anything and the rows the person sees already carry the ids the server will keep (the backend
accepts a client-chosen member `id` for that reason).

- **`SyncEngine`** sends the queue oldest first and stops at the first change that failed for lack of connection
  (network error, 401, 408, 429, 5xx), retrying with growing pauses (15 s up to 5 min) and whenever it is asked again: on start,
  when the app returns to the front and on every refresh. A repeated create answered with `409` and a delete answered with `404`
  count as done. Any other `4xx` marks the change `FAILED` and the later changes of the same group with it.
- **Refreshes never overwrite** a row that has a change in the queue (`protectedIds`), and never bring back a row whose delete is queued.
- **Flag per row:** `syncState` (`SYNCED`, `PENDING`, `FAILED`) on groups, expenses and settlements. Expenses show it in place of the arrow.
- **Banner on Home:** shows how many changes wait for a connection; when some were refused it offers *Retry* and *Discard* (discard
  goes back to what the server has).
- **Background sync:** Android uses WorkManager (unique job, network required, exponential backoff); iOS uses `BGTaskScheduler`
  (registered in `iOSApp.swift`, identifier `com.jrb.divishare.sync`, the system decides when it runs); Desktop has no equivalent, so
  it syncs while the app is open and on its next start.
- **Who owns the queue:** each change stores the user that made it. Signing out keeps it, and signing in as someone else deletes it.
- **Conflicts:** last write wins (an offline edit sent later replaces an edit another person made in between).
- **Live updates (`LiveUpdateClient`):** with an activated account, the app opens a WebSocket to `/live` while it is in front (the lifecycle must be at least
  `STARTED`) and closes it in the background. The server only sends the id of the group that changed; the app then refreshes that group through the usual
  calls. When the connection drops it retries with pauses from 2 s up to 30 s, and after every reconnection it refreshes everything once, because notices sent
  while it was away are not stored. Local accounts have nobody to listen to, so they do not connect.
- **Expense deletion and the server's `409`.** Before queuing a delete, the app works out whether the expense is unpaid, fully paid or partly paid with the same
  allocation as the server (`ExpenseSettlement.kt`; payments cover the oldest expenses between two people first). A partly paid one is not queued: the app shows
  `error_expense_partly_settled`. A fully paid one is marked archived (`archivedAt`) in Room. If the app's view was out of date and the server still answers
  `409 expense_partly_settled`, that is a `4xx`, so the change is marked `FAILED` and the person can retry or discard it from the banner.
- **Still needs a connection:** registration, login, password recovery, searching users and contacts, uploading photos, invitations,
  joining or leaving a group, removing members and deleting the account.

### Balance verification

`ObserveGroupDetailUseCase` combines group, expenses and settlements from the cache and `computeBalances` gives the balance
of every member (what they paid minus their shares, plus the payments between members). `suggestTransfers` pairs creditors and
debtors with the same algorithm as the server (sorted by amount, then id). When the project screen opens, the app asks the
server for its balance (`GET /groups/{id}/balance`) and shows a status:

| Status      | Meaning                                                              |
|:------------|:---------------------------------------------------------------------|
| `CHECKING`  | Asking the server                                                    |
| `VERIFIED`  | Server and device agree                                              |
| `CORRECTED` | They differ: the server's balances and transfers are shown           |
| `OFFLINE`   | The server could not be reached: the device's calculation is shown   |

### Local accounts (sign-up without a connection)

When the sign-up cannot reach the server, the user is offered to continue on the device. The result is an account that
**only exists locally** (flag `LOCAL_ACCOUNT`, a random user id, no tokens):

- `LocalLedger` writes groups, members, expenses, splits and settlements straight into Room with client-generated UUIDs, so
  the app behaves normally. The creator is represented as a member with the local user id.
- Features that need the server (invitations, joining a group, leaving, removing members, activity log, searching contacts
  and accounts, deleting the account, uploading the avatar, changing password) answer `DiviError.AccountNotActivated`
  ("This feature is only available for verified accounts. Verify yours from your profile to use it."). The helper
  `activatedOnly { }` implements it; `unlessLocal(uploader) { }` makes refreshes skip the network for local accounts.
- The profile shows a card "Account not verified". Logging out of a local account warns that the data will be lost.

**Activation.** From the profile the user chooses a password (the email is the one given at sign-up), receives the code and
confirms it. Then the account exists on the server and `LocalDataUploader` uploads everything created locally:

1. The data to upload is captured as a JSON snapshot (`keepForUpload()`) before the session changes and kept in DataStore.
2. `uploadPending()` (guarded by a `Mutex`, and **idempotent**: items the server already has are skipped) creates the groups, maps the local
   creator member to the real account and the ghost members by name and order, and then expenses and settlements.
3. When the server has everything, the pending snapshot is deleted and the cache is replaced by the server's data.
   Every refresh calls `uploadPending()` first, so an interrupted upload resumes on its own.

**The email already has an account.** If the server says the email is registered, the user chooses: *add the local data to that
account* (asks its password, logs in and uploads), *recover the password* (opens the recovery flow), or *discard the local data*.

### Profile picture offline

Choosing a picture always saves a small local copy (256 px, JPEG quality 80) used for display, plus a large one (1024 px,
quality 70) kept as pending when it cannot be uploaded. The profile shows an upload icon at the corner of the avatar while a
picture is pending; tapping it retries (`uploadPendingAvatar`). The upload also runs when the profile screen opens and after activation.

## 9. Data Layer

### Local database (Room)

`AppDatabase` (`divishare.db`, version `7`; migrations 5 to 6 and 6 to 7 are automatic and their schemas are exported in `composeApp/schemas`) has six tables. Deleting a group cascades to its members, expenses, splits and settlements.

| Entity (table)                     | Columns                                                                                              |
|:-----------------------------------|:-----------------------------------------------------------------------------------------------------|
| `GroupEntity` (`group_table`)      | `id` (PK), `name`, `currency`, `icon`, `createdById`, `createdAt`, `updatedAt`                        |
| `GroupMemberEntity` (`group_member_table`) | `id` (PK), `groupId` (FK), `userId?`, `name`, `accountDeleted`, `leftAt?`, `avatarUrl?`, `updatedAt` |
| `ExpenseEntity` (`expense_table`)  | `id` (PK), `groupId` (FK), `paidById`, `description`, `amountCents`, `category`, `receiptUrl?`, `createdAt`, `updatedAt`, `archivedAt?` |
| `ExpenseSplitEntity` (`expense_split_table`) | `id` (PK), `expenseId` (FK), `owedById`, `amountCents`, `percentage`, `updatedAt`         |
| `SettlementEntity` (`settlement_table`) | `id` (PK), `groupId` (FK), `payerId`, `receiverId`, `amountCents`, `method`, `createdAt`, `updatedAt`, `syncState` |
| `PendingOperationEntity` (`pending_operation_table`) | `id` (PK, auto), `userId`, `type`, `entityId`, `groupId`, `payload`, `createdAt`, `attempts`, `state`, `lastError?` |

Groups, expenses and settlements also have a `syncState` column (`0` synced, `1` pending, `2` failed).

Relations (`GroupWithMembers`, `ExpenseWithSplits`) are `@Relation` classes read in one `@Transaction`. DAOs expose
`Flow`s (`observeGroups`, `observeGroup`, `observeExpenses`, `observeAll`, `observeSettlements`) and `replaceAll` /
`replaceForGroup` transactions used by the refreshes. Each platform builds the database differently:

| Platform | Location of `divishare.db`                                   |
|:---------|:-------------------------------------------------------------|
| Android  | `Context.getDatabasePath("divishare.db")`                    |
| iOS      | App documents directory                                      |
| Desktop  | The per-user data folder (`%APPDATA%\DiviShare`, `~/Library/Application Support/DiviShare` or `~/.local/share/divishare`); a file left by an older version in `java.io.tmpdir` is copied there the first time |

### Preferences (DataStore)

Two wrappers share one `DataStore<Preferences>` file (`divishare_prefs.preferences_pb`):

| Class                        | Keys                                                                                                    |
|:-----------------------------|:--------------------------------------------------------------------------------------------------------|
| `SessionLocalDataSource`     | `USER_ID`, `USER_EMAIL`, `ACCESS_TOKEN`, `REFRESH_TOKEN`, `DEVICE_ID`, `PROFILE` (JSON), `OWN_AVATAR` (base64), `LOCAL_ACCOUNT`, `PENDING_LOCAL_SYNC` (JSON), `PENDING_AVATAR` (base64) |
| `PreferencesLocalDataSource` | `HAS_SEEN_ONBOARDING`, `DEFAULT_CURRENCY`, `SHOW_PREVIOUS_NAMES`, `SHOW_SYNC_INDICATOR`, `THEME_MODE`, `EXCHANGE_RATES` (JSON) |

Location: Android `filesDir`, iOS documents directory, Desktop the same per-user data folder as the database.

### Remote API

`createApiClient(config, session)` builds the single `HttpClient`:

- `ContentNegotiation` with `kotlinx.serialization` (`ignoreUnknownKeys`, `isLenient`, `encodeDefaults`).
- `HttpTimeout` (10 s connect, 30 s request).
- `Auth` bearer with `loadTokens`, `refreshTokens` and `sendWithoutRequest` for protected routes.
- `defaultRequest`: base URL, `Content-Type: application/json` and `Accept-Language` with the device language.

Remote data sources (one per area, thin wrappers over Ktor that call `ensureSuccess()`):

| Data source                 | Endpoints used                                                                                          |
|:----------------------------|:--------------------------------------------------------------------------------------------------------|
| `AuthRemoteDataSource`      | `POST users/register-code`, `users/register`, `users/login`, `users/refresh` (inside the Auth plugin), `users/recover-password`, `users/verify-pin`, `users/reset-password`, `users/logout`, `users/match-contacts`; `GET/PUT users/me`; `DELETE users`; `POST media/avatar/upload` |
| `GroupRemoteDataSource`     | `GET/POST groups`, `PUT groups/{id}`, `POST/DELETE groups/{id}/members[/{memberId}]`, `POST groups/{id}/leave`, `GET/POST groups/{id}/invitation`, `GET groups/join/{code}`, `POST groups/join`, `GET groups/{id}/balance` |
| `ExpenseRemoteDataSource`   | `GET expenses/{groupId}` (paged), `POST expenses`, `PUT/DELETE expenses/{id}`                            |
| `SettlementRemoteDataSource`| `GET settlements/{groupId}` (paged), `POST settlements`, `DELETE settlements/{id}`                       |
| `ActivityRemoteDataSource`  | `GET activity-logs/{groupId}` (paged)                                                                   |
| `CurrencyRemoteDataSource`  | `GET currencies/sync` (public)                                                                          |
| `LiveUpdateClient`          | WebSocket `/live` (see [Offline writes and sync](#offline-writes-and-sync))                             |

Paged endpoints use `fetchAllPages` (page size 50, follows `hasMore`) except the activity log, which the screen pages itself.
DTOs are in `data/remote/dto` (`UserDtos`, `GroupDtos`, `ExpenseDtos`, `SettlementDtos`, `BalanceDtos`, `CurrencyDtos`,
`PaginatedResponseDto`); `data/mapper/Mappers.kt` converts them to entities and domain models. Dates travel as epoch
milliseconds; amounts as decimal numbers (converted from/to cents with `toAmount()` / `toCents()`).

Sign-up (two steps) sends `RegisterRequestDto(email, name, password, phone?, birthDate?)` to `users/register-code`; the user
then enters the emailed code and `ConfirmRegistrationUseCase` calls `users/register` with `email` and `pin` and, on success, logs in.

### Repositories

| Interface (`domain/repo`) | Implementation (`data/repo`) | Notes                                                                                     |
|:--------------------------|:-----------------------------|:------------------------------------------------------------------------------------------|
| `UserRepository`          | `UserRepositoryImpl`         | Auth, session, profile cache, avatar (local copy + pending upload), account deletion        |
| `GroupRepository`         | `GroupRepositoryImpl`        | Groups, members, invitations, balance, joining; local mode through `LocalLedger`             |
| `ExpenseRepository`       | `ExpenseRepositoryImpl`      | CRUD with cache refresh; the payer cannot change after creation                              |
| `SettlementRepository`    | `SettlementRepositoryImpl`   | Create and delete payments                                                                   |
| `ActivityRepository`      | `ActivityRepositoryImpl`     | Paged audit log (an empty page for local accounts)                                           |
| `ContactsRepository`      | `ContactsRepositoryImpl`     | Contacts that use the app and account search by email                                        |
| `CurrencyRepository`      | `CurrencyRepositoryImpl`     | Exchange rates cached as JSON; a failed refresh keeps the last rates                         |
| `SettingsRepository`      | `SettingsRepositoryImpl`     | Default currency, "show previous names", the pending-sync mark and the appearance            |
| `SyncRepository`          | `SyncRepositoryImpl`         | Pending and refused changes of the outbox for the Home banner; retry and discard             |
| `ContactsReader`          | one per platform (Koin)      | Reads the device address book                                                                |

### Finding friends in the contacts

The platform `ContactsReader` returns names with raw phones and emails. `ContactsRepositoryImpl` turns them into keys
(`phoneKeyOf` makes an international `+...` number, using the dial code of the user's own phone when a contact has none;
`emailKeyOf` lowercases emails), sends them to `users/match-contacts` in chunks of 500 and returns the accounts found, each
with the name it has in the address book. Phones and emails are used only for the search, and the server does not store them.
When some numbers had no country code and the user's own country is unknown, the screen suggests adding a phone to the profile.
Adding a person by **email** works the same way with a single key (`findAccountByEmail`).

## 10. Domain Layer

### Models (`domain/model`)

| Model                                   | Description                                                                                          |
|:----------------------------------------|:-----------------------------------------------------------------------------------------------------|
| `Group`, `GroupMember`, `NewMember`     | A group and its members. A member with `userId == null` is a ghost; `leftAt` marks a former member; `accountDeleted` marks an anonymized account. `displayName` / `previousName` split `"Account (Previous)"`. `avatarKey` (user id or member id) gives a member a stable color. |
| `Expense`, `ExpenseSplit`, `NewExpense`, `NewSplit`, `ExpenseChanges` | An expense with its splits (`owedById`, `amountCents`, `percentage`) and the inputs to create or edit it |
| `Settlement`, `NewSettlement`, `SettlementMethod` | A payment between two members; `PAID`, or `WAIVED` when the receiver forgave the debt     |
| `GroupDetail`, `GroupBalance`, `Transfer`, `MemberBalanceDetail` | Group view with expenses, settlements and balances; the server's balance; a suggested payment; where a balance comes from |
| `Invitation`, `InvitationPreview`, `ClaimableMember` | Invitation code (8 characters, up to 12 uses) and what it opens before joining |
| `Profile`, `ProfileChanges`, `Gender`   | The signed-in user (`MALE`, `FEMALE`, `OTHER`, `PREFER_NOT_TO_SAY`); the email is not editable      |
| `ProfileStats`, `CurrencyAmount`        | Groups, expenses paid, people and the total paid per currency                                        |
| `ActivityEntry`, `ActivityPage`, `ActivityEntity`, `ActivityAction` | The group audit trail (`GROUP`, `MEMBER`, `EXPENSE`, `SETTLEMENT` x `CREATE`, `UPDATE`, `DELETE`, `JOIN`, `LEAVE`) |
| `DeviceContact`, `ContactMatch`, `ContactSearch` | Address-book entries and the accounts found among them                                      |
| `ExchangeRates`, `AppSettings`, `Country` | Rates per US dollar with conversion; settings; countries with dial code and flag                  |
| `DiviResult`, `DiviError`               | Result and error types                                                                               |

### Business rules in the domain

- `computeBalances(members, expenses, settlements)`: balance in cents per member (positive: is owed money).
- `suggestTransfers(balances)`: creditors and debtors sorted by amount (largest first, then by id), paired in order, each transfer
  moving the smaller of the two remaining amounts. It matches the server (`BalanceCalculator`), which is what makes the verification possible.
- `memberBalanceDetail`: paid, share and settled amounts behind a balance.
- `Group.canMarkPaid / canWaive`: the payer or the receiver registers a payment; only the receiver waives it; whoever created the group acts for ghost members.
- `Group.isLastRegisteredMember`: when the last registered person leaves, the group is deleted.
- `computeProfileStats`, `approximateTotalCents` (returns `null` if any currency lacks a rate: a partial total would mislead).
- `ExchangeRates.convert / convertCents`: through the US dollar.
- `splitCentsEqually` (utils): the cents that do not divide go one by one to the first parts, so every device computes the same shares.

### Use cases

Use cases are small classes in `domain/usecase`, mainly for flows that combine several repositories. Simple screens call a repository directly.

| Use case                                | Does                                                                                       |
|:----------------------------------------|:-------------------------------------------------------------------------------------------|
| `GetInitialDestinationUseCase`          | Splash: `HOME` when a session exists, `LOGIN` otherwise                                    |
| `CheckOnboardingStatusUseCase`, `CompleteOnboardingUseCase` | Whether the intro was seen; marks it as seen                           |
| `SignUpUseCase`                         | Step 1 of the sign-up: sends the email, name, password, phone and birth date; the server mails the code |
| `ConfirmRegistrationUseCase`            | Step 2: creates the account with the code and logs in with the chosen credentials          |
| `CreateLocalAccountUseCase`             | Creates the offline account                                                                |
| `LoginUseCase`                          | Logs in and marks the onboarding as seen                                                   |
| `LogoutUseCase`                         | Ends the session and clears the cache                                                      |
| `SendRecoveryEmailUseCase`, `VerifyRecoveryPinUseCase`, `ResetPasswordUseCase` | The password recovery: send the PIN, check it as soon as it is typed, set the new password |
| `GetUserIdUseCase`                      | Current user id                                                                            |
| `CreateGroupUseCase`                    | Creates a group with its first members                                                     |
| `ObserveGroupDetailUseCase`             | Combines group, expenses and settlements into a `GroupDetail` with the computed balances    |

## 11. Presentation Layer

### Reusable components (`presentation/component`)

| File                                   | Content                                                                                      |
|:---------------------------------------|:---------------------------------------------------------------------------------------------|
| `AdaptiveLayout.kt`                    | `WindowWidthClass` (Compact < 600 dp, Medium, Expanded >= 840 dp), `AdaptiveLayout`, `AdaptiveScreen` (hero + form side by side on wide windows) |
| `TextFields.kt`, `PasswordRequirements.kt` | Text, password and phone fields; live checklist of the password rules                    |
| `Buttons.kt`, `DestructiveButton.kt`   | Primary and secondary buttons, destructive actions                                           |
| `Dialogs.kt`, `CustomAlertDialog.kt`   | `DialogCard`, date picker (no future dates), OTP dialog, alerts                              |
| `BottomSheets.kt`                      | Add-participant options, manual add with email search, contacts, icon picker, photo options  |
| `Feedback.kt`                          | Success / error snackbars                                                                    |
| `Avatar.kt`                            | Initial avatars with a stable color per id (`avatarColorFor`), picture avatars (Coil)        |
| `CountryPicker.kt`, `CurrencyPicker.kt`| Searchable pickers with flags                                                                |
| `Items.kt`, `InfoRow.kt`, `NumberStepper.kt`, `ApproximateAmount.kt`, `Skeletons.kt` | List items, rows, stepper, approximate amounts, loading skeletons |
| `NavigationComponents.kt`, `Toolbars.kt`, `BottomBarInset.kt` | Bottom/side navigation, top bars and insets                           |
| `ContactsPermission.kt`                | `expect` for the contacts permission request                                                 |
| `PreviewSupport.kt`                    | Helpers for Android Studio previews                                                          |

All screens are drawn edge to edge and respect the system insets (`safeDrawingPadding`). A tap outside a field clears the focus.

### Validation and policies (`utils`)

| Rule                      | Implementation                                                                                          |
|:--------------------------|:--------------------------------------------------------------------------------------------------------|
| Password                  | `PasswordPolicy`: 8 to 72 bytes, upper case, lower case, digit and special character (same as the server) |
| Person and group names    | `PersonNamePolicy`: not blank, at most 128 characters, **no parentheses** (the server uses them for `Name (Previous)`) |
| Email                     | `isValidEmail`                                                                                          |
| Phone                     | `phoneKeyOf` builds an international number (`+34...`) from the typed digits and the country prefix     |
| Money                     | `toCentsOrNull` accepts `12.5` and `12,5`; `formatCents`, `formatDecimal`, `formatPercentage`            |
| Dates                     | `displayDateToIso`, `isoDateToDisplay` between the `dd/MM/yyyy` dialog and the server's `yyyy-MM-dd`     |
| Pictures                  | `thumbnailUrl` asks Cloudinary for a small square version of an image                                    |

## 12. Screens and Navigation

### Routes (`Route.kt`)

`Splash`, `Onboarding`, `Login`, `Register`, `ForgotPassword(email)`, `Home`, `NewProject`, `Profile`
(top level, in `AppNavigation`) and `Home`, `ProjectView(groupId)`, `ActivityView(groupId)`, `ExpenseView(groupId, expenseId?)` and
`Profile` (inside the navigation host of the Groups tab, in `HomeScreen`). `Calculator` and `Settings` are only the keys of the
bottom navigation: `HomeScreen` swaps the tab content, they are not destinations of a navigation host. Routes are `@Serializable` and type-safe.

```
Splash -> Login <-> Register
            |  \-> ForgotPassword
            |  \-> Onboarding (first launch)
            v
          Home (Groups | Calculator | Settings)
            |--> Project --> Expense (create / edit)
            |           \--> Activity
            |--> NewProject --> JoinGroupSheet (bottom sheet, not a route)
            \--> Profile
```

`AppNavigation` also hosts `SessionViewModel`: if the session ends while the user is inside the app, the navigation clears the
back stack and shows the login.

### Screens

| Screen         | What it does                                                                                                                         |
|:---------------|:-------------------------------------------------------------------------------------------------------------------------------------|
| Splash         | Logo fading in (light and dark versions), 1.5 s, then decides Login or Home                                                           |
| Onboarding     | Three intro pages (split expenses, manage groups, settle up); shown once, before the first login                                     |
| Login          | Email and password; links to sign-up and password recovery (the typed email travels along); checks whether to show the onboarding     |
| Registration   | Name, email, phone with country prefix, birth date, password with live requirements. Sends the code, opens the code dialog (with resend); if there is no connection, offers the local account |
| ForgotPassword | Step 1 email, step 2 PIN + new password; also used by "Change password" in Settings                                                   |
| Home           | Hosts the tabs. Phones: bottom navigation. Wide windows (>= 600 dp): navigation rail, group list (380 dp) and detail side by side     |
| Groups tab     | Adaptive grid of groups (icon and name); skeleton while loading; empty state with explanation; add button in the top bar              |
| NewProject     | Title, icon, participants (contacts, email search or name); can jump to "I have an invitation code"                                   |
| JoinGroup (sheet) | Opened from NewProject ("I have an invitation code"). Enter the 8-character code, see the group, choose "I am one of these people" or "I am new", join                                      |
| Project        | Total spent, balance with status, suggested transfers with detail and payment registration, expenses, members (add), invite, activity, leave |
| Expense        | Create or edit: name, amount, payer, split (equal / percentage / amount per person); delete with confirmation                          |
| Activity       | Paged log with action icons, a crown for the creator and a color per person                                                           |
| Profile        | Picture, editable data, statistics (groups, expenses paid, people, total paid per currency), activation card for local accounts, logout |
| Calculator     | Currency converter with swap, rates from the server cached for offline use, rate timestamp                                           |
| Settings       | Default currency, appearance, show previous names, pending-sync mark, change password, delete account, app version                   |

Notes on behavior:

- **Expense splits:** *equal* recomputes every share when the amount or participants change; *by percentage* and *by amount* keep
  both fields in sync. Saving requires that shares add up to the total exactly.
- **Members who left** stay visible in the history; claiming one renames it to `Account (Previous)` and the setting decides if the previous name shows.
- **Invitations:** a new code replaces the previous one; the screen asks how many people may join (1 to 12) before generating it.
- **Settlements:** the confirmation dialog states who pays whom; waiving is only offered to the receiver (or the creator for ghosts).

## 13. Platform-specific Code

| Concern                     | Common declaration                                    | Android                                  | iOS                                         | Desktop                                      |
|:----------------------------|:------------------------------------------------------|:-----------------------------------------|:--------------------------------------------|:---------------------------------------------|
| Room database builder       | `getDatabaseBuilder()`                                | `getDatabasePath`                        | documents directory                         | file in the per-user data folder             |
| DataStore file              | `createDataStore(producePath)`                        | `filesDir`                               | documents directory                         | the same per-user data folder                |
| Flags                       | `supportsFlagEmoji()`                                 | emoji                                    | emoji                                       | emoji, except on Windows, which has none: the flag is a picture (`flagcdn.com`) with the ISO code as fallback |
| Clipboard                   | `Clipboard.copyPlainText(text)`                       | `ClipData`                               | `UIPasteboard`                              | `StringSelection`                            |
| Device country / language   | `deviceCountryIso()`, `deviceLanguageTag()`, `countryDisplayName()` | `java.util.Locale`         | `NSLocale`                                  | `java.util.Locale`                           |
| Image compression           | `compressImage(bytes, maxSide, quality)`              | `BitmapFactory` / `Bitmap`               | `UIImage` redraw to JPEG                    | Java ImageIO                                 |
| Gallery and camera          | `rememberImagePicker { bytes }` (`ImagePicker`)       | `PickVisualMedia` and `TakePicture` through `FileProvider` | UIKit pickers                | AWT `FileDialog` and a webcam dialog (`webcam-capture`) |
| Contacts reader             | `ContactsReader` (Koin)                               | `ContactsContract`                       | `Contacts` framework                        | not supported (`NotSupported`)               |
| Contacts permission         | `rememberContactsPermissionRequester`                 | runtime permission                       | system prompt                               | answers granted; the reader reports it is not supported |
| Ktor engine                 | -                                                     | `ktor-client-okhttp`                     | `ktor-client-darwin`                        | `ktor-client-java`                           |

`ImagePicker.canTakePhoto` is `false` on computers without a camera, and the photo options then hide the camera entry. Pictures are
re-encoded as JPEG with the orientation applied before they are stored or uploaded.

## 14. Localization, Theming and Resources

### Strings

All visible text lives in Compose resources: `composeResources/values/strings.xml` (English, default) and
`composeResources/values-es/strings.xml` (Spanish). The two files have exactly the same keys. The language is chosen by the system.
Strings are used as `stringResource(Res.string.key)` in composables and as `UiText.Resource(Res.string.key)` in ViewModels. The same
device language is sent to the server in `Accept-Language`, so server messages match.

To add a language, create `composeResources/values-<code>/strings.xml` with the same keys (keep the `%1$s` / `%1$d` placeholders and `\n`).

### Theme

`DiviShareTheme(variant)` provides one of four palettes (`ThemeVariant`: light, dark, Dracula, Paper), chosen by the *Appearance* setting (`ThemeMode`: follow the system, light,
dark, Dracula, Paper; Settings offers the system, its opposite, Dracula and Paper), as a Material 3 color scheme plus `DiviShareExtendedColors` (warning, info, success, positive and
negative balance, divider), read with `DiviShareTheme.colors`; `DiviShareTheme.isDark` tells the current mode. The brand color is a
mint green (`MintPrimary`). Spacing and sizes are constants in `DiviShareDimens`. Member and user avatars take a color from `avatarColorFor(id)`,
which is deterministic (`String.hashCode`), so a person has the same color on every device and in every group.

### Drawables and icons

Vector drawables in `composeResources/drawable` (UI icons, the 24 group icons `ic_project_*`, illustrations for login and onboarding,
`logo` and `logo_dark`, the crown used in the activity log). The app icon exists as:

- Android: adaptive icon (background, foreground, monochrome for themed icons) in `androidApp/src/main/res`.
- iOS: `AppIcon.appiconset` with light, dark and tinted appearances.
- Desktop: `composeApp/icons/icon.icns`, `icon.ico`, `icon.png`, and `app_icon` for the window.

## 15. Building and Releasing

The detailed guide is in [`BUILDING.md`](BUILDING.md). Summary:

| Goal                         | Command                                                                | Output                                                                  |
|:-----------------------------|:-----------------------------------------------------------------------|:------------------------------------------------------------------------|
| Debug APK                    | `./gradlew :androidApp:assembleDebug`                                  | `androidApp/build/outputs/apk/debug/androidApp-debug.apk`               |
| Release APK                  | `./gradlew :androidApp:assembleRelease`                                | `androidApp/build/outputs/apk/release/androidApp-release.apk`           |
| Google Play bundle           | `./gradlew :androidApp:bundleRelease`                                  | `androidApp/build/outputs/bundle/release/androidApp-release.aab`        |
| iOS on a device              | Xcode: open `iosApp/iosApp.xcodeproj`, choose the device, Run          | -                                                                       |
| TestFlight / ad hoc          | Xcode: Product > Archive > Distribute App                               | -                                                                       |
| Desktop installer (this OS)  | `./gradlew :composeApp:packageDistributionForCurrentOS`                | `composeApp/build/compose/binaries/main/dmg`, `msi` or `deb`            |

- **Android signing:** copy `keystore.properties.example` to `keystore.properties` and fill it in (`storeFile`, `storePassword`,
  `keyAlias`, `keyPassword`). The file and the keystore are ignored by Git. Without it, the release build is signed with the debug key (fine to test, not for Google Play).
  Keep a backup of the keystore: without it, updates of the same app cannot be published. The release build has code shrinking disabled (`isMinifyEnabled = false`).
- **Version:** `-PappVersionCode=2 -PappVersionName=1.1` for Android, `packageVersion` for the desktop installers.
- **Desktop installers** (`Dmg`, `Msi`, `Deb`) need a JDK with `jpackage` (17+); the Windows installer also needs WiX Toolset 3. The packaged runtime
  includes `java.sql`, `java.net.http` and `jdk.unsupported` (HTTP client, database, camera). The Windows `upgradeUuid` must never change.
  On macOS an app that is not notarized is blocked the first time: open it with right click > Open.
- **iOS:** the Gradle framework (`ComposeApp`, static) is built by an Xcode build phase. Set `TEAM_ID` first.

## 16. Testing

```bash
./gradlew :composeApp:desktopTest
```

The shared test dependencies are `kotlin-test` and `kotlinx-coroutines-test`.

The shared tests in `composeApp/src/commonTest` cover the pure Kotlin rules that both the app and the server must agree on:

| Test class                | What it checks                                                                                              |
|:--------------------------|:------------------------------------------------------------------------------------------------------------|
| `BalanceTest`             | `computeBalances` (payer credited, shares debited, always adds up to zero, payments move the balance) and `memberBalanceDetail` |
| `ExpenseSettlementTest`   | Unpaid, partly paid and fully paid expenses, the oldest-first allocation of payments, expenses with only the payer's own share |
| `GroupMemberTest`         | Display name and previous name (`"Ana (Previous)"`), ghost members and avatar keys                           |
| `MoneyTest`               | Equal split without losing cents, cents formatting, typed amounts with comma or point, decimals              |
| `ValidationTest`          | Password rules (including the 72-byte limit), person names and emails                                        |

The server side has a complete integration test suite (see the backend repository). Not covered yet, and good next candidates: ViewModels (feed intents,
collect `stateStateFlow` and `effectFlow`, with fake repositories), `suggestTransfers`, `ExchangeRates.convert`, `computeProfileStats` and the mappers.

## 17. Backend and Related Projects

The app talks to the **DiviShare backend** (Kotlin, Ktor, PostgreSQL), a separate repository with its own README that documents the full API, the
database, the workers and the tests. The contract that matters to the app:

- Authentication with 15-minute JWT access tokens and single-use refresh tokens (per device).
- Sign-up in two steps with an emailed 6-digit code; recovery with an emailed PIN; the code and PIN expire and have limited attempts.
- Offline-first design: ids are generated by the client and deletions are soft. Only the expense list accepts incremental sync
  (`since`, `includeDeleted`); `GET /groups`, settlements and the activity log always return the full list.
- Activity log, invitation codes, contact matching (`users/match-contacts`, at most 500 keys per request) and exchange rates (`currencies/sync`).
- Messages are localized with the `Accept-Language` header (English and Spanish).

## 18. Known Limitations and Roadmap
- **Contacts on Desktop.** There is no address book integration: the contacts option reports it is not available.
- **Release shrinking.** `isMinifyEnabled` is `false`; enabling R8 needs keep rules for serialization and Room.
- **Tests.** The shared tests cover the domain rules, not the ViewModels or the repositories (see [Testing](#16-testing)).
- **Flags on Windows** come from a public image service (`flagcdn.com`), so they need a connection the first time; until they load, the country code is shown.
- **Gradle.** A deprecation in `composeApp/build.gradle.kts` will need attention for Gradle 10.
- **Expense categories.** They exist in the API and in the models but are not exposed in the UI (the category is kept as `general`).
- **Amounts on the wire.** Amounts travel as decimal numbers (`Double`) and the server stores them as `double precision`; both sides always compute with whole cents, so balances do not drift. See the backend README.
- **Sync model.** The cache is replaced on every refresh (no incremental `since` use yet). Conflicts are last-write-wins, there is no version check on the server, and the desktop app only syncs while it is open.

## 19. Code Conventions

- All user-visible text in `strings.xml` (English default, Spanish in `values-es`); never literals in composables or ViewModels.
- One MVI trio per screen (`Contract`, `ViewModel`, `Screen`); state is immutable, effects are one-shot.
- Do not repeat code: shared UI goes to `presentation/component`, shared rules to `domain` or `utils`.
- Comments in English and about *why*, not a history of changes; no commented-out code.
- No new libraries or deprecated APIs without need; no complex animations.
- Dependencies are declared in `gradle/libs.versions.toml`; the deprecated `compose.*` Gradle aliases are avoided (direct coordinates), except `compose.desktop.currentOs` and the `compose.resources` / `compose.desktop` blocks.
- Amounts are always `Long` cents inside the app.

## 20. License

Released under the [Apache License 2.0](LICENSE).

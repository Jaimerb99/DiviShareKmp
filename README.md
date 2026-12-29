# DiviShare

Split expenses with friends, family or flatmates and settle up without arguments, in the spirit of Tricount or Splitwise.
One app for **Android, iOS, Desktop** (Windows, macOS and Linux) and the **browser**, written 100% in Kotlin.

<p align="center">
  <img src="docs/screenshots/home.png" width="19%" alt="Groups">
  <img src="docs/screenshots/expense.png" width="19%" alt="Adding an expense">
  <img src="docs/screenshots/settlements.png" width="19%" alt="Who pays whom">
  <img src="docs/screenshots/new-group-currency.png" width="19%" alt="Choosing the currency of a group">
  <img src="docs/screenshots/calculator.png" width="19%" alt="Currency calculator">
</p>

## Download

Installers for every release are in the [**Releases**](../../releases) section of this repository:

| System  | File                         |
|:--------|:-----------------------------|
| Android | `DiviShare-v<version>.apk`   |
| Windows | `DiviShare-v<version>.msi`   |
| macOS   | `DiviShare-v<version>.dmg`   |
| Linux   | `DiviShare-v<version>.deb`   |

- **Android:** open the APK on the phone and allow installing from that source.
- **macOS:** the app is not notarized, so the first time open it with right click > Open.
- **iOS:** there is no download yet. You can build it with Xcode (see [Run it from the source code](#run-it-from-the-source-code)).

## What you can do

**Groups**
- Create a group with a name, an icon and a **currency**. Add the people from your contacts (if they already use DiviShare),
  by searching their email, or just by typing a name. The currency cannot be changed afterwards, because every amount of the group is kept in it.
- Invite others with a link, a QR code or a code that works for 12 hours. Whoever joins can say "I am this person" to take over a name you had already added.
- Add people later, rename the group, leave it or remove a member.
- Follow everything that happens in the group in its activity log, with who paid whom and how much, and see changes made by others as they happen.

**Expenses and balances**
- Register who paid, one person or several, and split the amount equally, by percentage, by exact amounts, by the products of the ticket
  or with the usual split of the group. The parts always add up to the total.
- Attach a photo of the receipt, and turn it when it comes out on its side.
- Expenses that repeat every week, month or year, and deleted ones that can be brought back.
- See at any moment who owes what, get the suggested transfers ("who pays whom") and register payments, whole or in part, or forgive a debt.
- What is paid in full moves to **settled accounts** with the day it was finished: it can be looked at, but not changed.
- Choose whether the payments others say they made to you count at once or only when you confirm them.
- Reminders of a debt, in the app or with a message.
- Charts of who pays and who spends, for the whole group or for one person, by month and by category. Search, and export to a spreadsheet.
- Deleting an expense that was already paid back archives it instead, so the balances stay right.
- See the total spent per group, with an approximate value in your preferred currency.

**Works without a connection**
- Open the app and see your groups, expenses and balances with no internet.
- Create an account on the device when the server cannot be reached and activate it later.
- Whatever you change offline is uploaded when the connection returns.

**Everything else**
- Currency calculator with the exchange rates of the server, also available offline.
- Notices of new expenses, payments and reminders: at once in the browser and on Android (with Firebase, that is not told what they say; without it, Android asks every 15 minutes or more).
- Lock with the fingerprint, the face or the code of the phone.
- Four themes (follow the system, the opposite of the system, Dracula and Paper), English and Spanish.
- A layout that adapts: bottom navigation on the phone, list and detail side by side on tablets and desktop.
- Account with email verification or with Google (when the server has it on), password recovery, profile picture and account deletion.

<p align="center">
  <img src="docs/screenshots/theme-dark.png" width="19%" alt="Dark theme">
  <img src="docs/screenshots/theme-dracula.png" width="19%" alt="Dracula theme">
  <img src="docs/screenshots/theme-paper.png" width="19%" alt="Paper theme">
  <img src="docs/screenshots/onboarding.png" width="19%" alt="Welcome screens">
  <img src="docs/screenshots/profile.png" width="19%" alt="Profile">
</p>

<p align="center">
  <img src="docs/screenshots/desktop-wide.png" width="90%" alt="Desktop layout with the list and the group side by side">
</p>

## Run it from the source code

You need JDK 17 or newer and Android Studio. There is nothing to configure: the app uses the public DiviShare server.

```bash
git clone https://github.com/<your-user>/DiviShareKmp.git
cd DiviShareKmp
./gradlew :composeApp:desktopRun        # desktop
./gradlew :androidApp:installDebug      # Android, with a device or emulator connected
./gradlew :composeApp:wasmJsBrowserDevelopmentRun   # browser, then open http://localhost:8081
```

For iOS, open `iosApp/iosApp.xcodeproj` in Xcode. The full guide (signing, installers, versions and how a release is published)
is in [`BUILDING.md`](BUILDING.md).

## Documentation

- [`BUILDING.md`](BUILDING.md): build the app, produce installers, versions and releases.
- [`docs/WEB.md`](docs/WEB.md): the web version, how to try it and how to publish it.
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md): how the app is built (technologies, layers, offline sync, screens, tests, conventions, known limitations).

## Backend

DiviShare talks to its own server, written in Kotlin with Ktor and PostgreSQL, in a separate repository with its own README.

## License

Released under the [Apache License 2.0](LICENSE).

The illustrations (`composeApp/src/commonMain/composeResources/drawable/illustration_*.xml`) are taken from the Figma Community pack
[Free 75+ illustrations - Surface Pack (Community)](https://www.figma.com/design/d6BEx8I9CPZG3WiydDXtD4/Free-75--illustrations---Surface-Pack--Community-).
They are not covered by the Apache 2.0 license: they keep the terms of the original pack. They were converted to Android vector
drawables and adapted for the app.

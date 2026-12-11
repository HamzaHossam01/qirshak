# Qirshak (قرشك)

Qirshak is an offline-first personal finance app for the Egyptian market. It records spending from bank and wallet messages and notifications, keeps monthly budgets and a daily allowance, tracks installments, subscriptions, debts and gold savings, and reports on all of it. Everything runs on the device: no server, no account, no paid API, no analytics.

The interface is Arabic by default with full RTL layout, Western digits for amounts, and Egyptian pound (EGP) as the base currency. An English interface ships as a secondary locale.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/01-home.png" width="240" alt="Home"><br><sub>Home: today's spend, daily allowance, month totals, recent transactions</sub></td>
    <td align="center"><img src="docs/screenshots/02-add-expense.png" width="240" alt="Add expense"><br><sub>Recording a transaction</sub></td>
    <td align="center"><img src="docs/screenshots/03-statistics.png" width="240" alt="Statistics"><br><sub>Statistics: burn rate, category shares, daily chart, top merchants</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/04-subscriptions.png" width="240" alt="Subscriptions"><br><sub>Recurring subscriptions with a warning before the next charge</sub></td>
    <td align="center"><img src="docs/screenshots/05-settings.png" width="240" alt="Settings"><br><sub>Settings: language, theme, digits, fiscal month, icon, accounts</sub></td>
    <td></td>
  </tr>
</table>

Every screenshot above is a render of the real screens from this codebase, captured at 390 dp width, not a mockup.

## Contents

- [What it does](#what-it-does)
- [Screenshots](#screenshots)
- [Technology stack](#technology-stack)
- [Architecture](#architecture)
- [Building and testing](#building-and-testing)
- [Data and privacy](#data-and-privacy)
- [License](#license)

## What it does

### Recording transactions

- Manual entry with amount, type, category, account, date and note.
- Automatic capture from bank and wallet SMS, parsed locally.
- Automatic capture from notifications of whitelisted bank and wallet apps (InstaPay, Vodafone Cash, CIB, NBE, Banque Misr, QNB and others the user enables).
- Voice entry in Egyptian Arabic using the on-device speech recognizer.
- Receipt capture with on-device OCR that extracts the total.
- Statement import from PDF or CSV.
- A review inbox for anything the parser is not confident about, so nothing is posted silently.
- Automatic categorisation from the merchant name, refined by user-defined rules.

### Budgeting

- Monthly limit per category with rollover of the remaining balance.
- A daily allowance ("daily rule") with a plain-language verdict for the day.
- Envelope budgeting for splitting income across purposes.
- End-of-month forecast based on the current burn rate.

### Reporting

- Statistics with a daily spending chart, category shares and top merchants.
- Weekly summary with an Arabic narrative.
- Monthly report exported as a shareable image.
- CSV export of all transactions, or of a chosen date range, encoded for Excel.

### Commitments

- Recurring subscription detection with a warning before the next charge.
- Installments with a per-month view and paid/unpaid tracking.
- Credit-card bills and their due dates.

### People and accounts

- Multiple accounts (cash, bank, wallet) and cards.
- Money lent and borrowed with settlement tracking.
- Money circles (جمعية) with turn order and due dates.
- Bill splitting for a group.

### Tools

- Price watch for a tracked item.
- Unit price comparison across products.
- Small-change leak detection for recurring small purchases.
- A no-spend challenge with streaks and badges.
- A "before you buy" verdict based on the current budget.
- Gold prices with a personal holdings tracker.
- Exchange rates with a secondary-currency view.

### Customisation and safety

- Arabic or English interface, chosen by the user.
- Four themes: system, light, dark, pure white.
- Arabic-Indic or Western digits.
- Configurable fiscal month start.
- Two launcher icon styles.
- Home-screen widgets (spending, daily allowance, recent transactions, gold, next installment).
- Fingerprint lock, screenshot protection, and an encrypted single-file backup.
- Optional automatic backup to a folder in the user's own Google Drive.

## Technology stack

**Languages**

- Kotlin 2.4 — all application code, including the domain layer, parsers and UI.
- XML for Android resources and vector drawables.
- Gradle Kotlin DSL for the build.

**Android platform**

- Minimum SDK 26 (Android 8.0), compiled and targeted against SDK 36.
- Jetpack Compose with Material 3 for the entire interface, Navigation Compose for routing.
- Jetpack Glance for home-screen widgets.
- Room 2.7 with KSP for the local database, including hand-written migrations.
- DataStore Preferences for settings.
- WorkManager for periodic jobs: reminders, backups, daily and weekly summaries.
- NotificationListenerService for bank notification capture.
- CameraX 1.5 for receipt capture.
- BiometricPrompt for the app lock.
- AppCompat per-app locales for the Arabic/English switch.

**Native and parsing**

- Tesseract and Leptonica compiled for arm64-v8a, armeabi-v7a and x86_64, driving the offline Arabic OCR.
- Hand-written parsers for Egyptian bank SMS, notifications, receipts, PDF statements and CSV statements.
- A rule engine for merchant categorisation.

**Networking and data formats**

- OkHttp 4 with Moshi for the two read-only public data sources (gold prices and exchange rates).
- kotlinx.coroutines and Flow throughout the data layer.
- Google Sign-In (play-services-auth) with the Drive REST API for the optional backup.
- Coil for image loading.

**Dependency injection and testing**

- Koin for dependency injection.
- JUnit 4 with Robolectric 4.16 for unit tests and for rendering real screens to PNG without a device.
- Gradle 9 with the Android Gradle Plugin 9.1.

## Architecture

The codebase is a single-module Android app with a layered structure:

```
app/src/main/java/com/qirshak/app/
├── data/          Room entities, DAOs, repositories, preferences, backup, OCR
├── domain/        Parsers, calculators, detectors, locale and formatting rules
├── ui/            Compose screens, components, theme, view models
├── worker/        WorkManager jobs
├── receiver/      Broadcast receivers
├── service/       Notification listener service
├── widget/        Glance widgets
└── di/            Koin modules
```

Screens are stateless composables that receive data and callbacks from a view model; the view models read from repositories, and repositories own the Room and DataStore access. Parsers and calculators are pure Kotlin so they can be tested without Android.

## Building and testing

Requirements: JDK 21, Android SDK with build-tools 36, and a keystore for a signed release build.

```bash
# debug build
./gradlew :app:assembleDebug

# unit tests (JUnit + Robolectric)
./gradlew :app:testDebugUnitTest

# signed release build
./gradlew :app:assembleRelease
```

Release signing reads the keystore path, alias and passwords from the `QIRSHAK_STORE_FILE`, `QIRSHAK_KEY_ALIAS`, `QIRSHAK_STORE_PASSWORD` and `QIRSHAK_KEY_PASSWORD` environment variables, so no secret lives in the repository.

The release APK is a single universal artifact containing arm64-v8a, armeabi-v7a and x86_64, with native libraries stored compressed to keep the download small.

## Data and privacy

- All financial data stays in the app's private storage on the device.
- Parsing, categorisation, OCR and speech recognition run locally.
- Notification access is limited to the apps the user whitelists, and one-time passwords are never stored.
- The only network calls are the public gold-price and exchange-rate sources, and the user's own Google Drive when they enable the optional backup.
- The encrypted backup file is protected with AES-GCM and a key derived from the user's passphrase.

## License

Released under the MIT License. The Arabic typeface (Noto Kufi Arabic) is distributed under the SIL Open Font License 1.1; see `OFL.txt`.

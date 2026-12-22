# TopTapShop

**TopTapShop** is a child-friendly, classic supermarket self-checkout Android app that teaches children how to scan items, understand prices, stay on a budget, and pay with a contactless debit card using **real physical NFC tags**.

A hidden, PIN-protected **Parent Admin Studio** lets grown-ups program product tags, top up the child's debit card tag, inspect any NFC tag, review past practice shops, and customize the entire checkout experience.

---

## Features

### Child Self-Checkout Experience
- **Real NFC Hardware Scanning**: Uses Android foreground `NfcAdapter.enableReaderMode` so tapping product tags rings them up directly with no distracting system popups.
- **Classic Supermarket Layout**: Crisp receipt-paper basket list, high-contrast LCD total display, pulsing contactless scan badges, and an oversized **Pay Now** button. Adaptive layout switches seamlessly between a stacked phone register and a two-pane tablet self-checkout kiosk.
- **Locale-Aware Currency**: Automatically formats all prices, totals, shortfalls, and debit card balances using your device locale's currency symbol and minor-unit precision (no floating-point rounding bugs).
- **Scan-to-Confirm Item Removal**: Every basket row includes a **Remove** button. Tapping it prompts the child to scan that exact product's NFC tag to confirm removing one unit—scanning the wrong tag or card gives a friendly nudge instead.
- **Real Debit Card Deduction & Rewrite**: Pressing **Pay Now** prompts the child to tap their debit card NFC tag:
  - **Insufficient funds**: Leaves the card untouched, plays a gentle decline tone, clearly displays card balance vs. basket total vs. shortfall, and returns to the basket so items can be removed.
  - **Sufficient funds**: Atomically deducts the basket total and **rewrites the new balance back onto the same physical NFC card tag**. If the card is pulled away mid-write, a steady-hold recovery prompt saves the transaction on the next tap.
  - **Receipt Celebration**: Displays a printable-style summary showing every item purchased, total paid, **before → after** card balance, and your custom thank-you message.
- **Offline Audio, Haptics & Speech**: Built-in synthesized checkout beeps (`ToneGenerator`), haptic vibration, and on-device `TextToSpeech` voice readouts (e.g., item name, price, payment prompts).

### Hidden Parent Admin Studio
- **How to Unlock**: **Long-press the store logo** in the top-left corner of the checkout screen and enter the parent PIN.
  - Default PIN: **`1234`** (a subtle reminder appears on the keypad until you change it).
  - Stored securely as a salted SHA-256 hash inside Jetpack DataStore Preferences.
- **Four Admin Sections**:
  - **Products**: Create, edit, save, and write reusable product NFC tags (title, locale price, category icon). Saved templates are stored locally in Room so replacement tags can be rewritten anytime.
  - **Debit Card**: Optionally assign a child's name, set a balance with quick-add chips (`+1`, `+5`, `+10`, `+20`), write/top up the debit card NFC tag, and use **Inspect Any NFC Tag** to read tag type, capacity, and contents.
  - **Customize**: Store name, welcome & receipt thank-you messages, 4 supermarket color themes (*Classic Emerald*, *Berry Market*, *Sunny Citrus*, *Ocean Grocer*), beep/haptic/voice toggles, duplicate item grouping, and individual visibility switches for prices, LCD total, icons, and basket count.
  - **History**: Device-local log of completed practice shops showing timestamps, item counts, totals paid, and before/after card balances.

---

## NFC Hardware & Tag Format

- **Hardware Required**: An Android device with NFC enabled (`minSdk 24` / Android 7.0+). Devices without NFC or with NFC disabled show clear status guidance with a shortcut to Android NFC Settings.
- **Recommended Tags**: Any standard writable NDEF NFC tag or sticker (e.g., **NTAG213**, **NTAG215**, or **NTAG216**).
- **Compact NDEF Payloads** (stored directly on the physical tags so they work completely offline and across devices):
  - **Product Tag** (`application/vnd.toptapshop.product`):
    ```json
    {"v":1,"id":"abc123","t":"Fresh Apples","p":150,"c":"produce"}
    ```
  - **Debit Card Tag** (`application/vnd.toptapshop.card`):
    ```json
    {"v":1,"id":"card01","b":1000,"n":"Sam"}
    ```
  - Monetary values (`p`, `b`) are stored as integer minor units (e.g., `150` = `£1.50` / `$1.50` / `€1.50`).

---

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material Design 3
- **Typography**: Locally bundled *Plus Jakarta Sans*, *Nunito*, and *JetBrains Mono*
- **Architecture**: MVVM (`ViewModel` + `StateFlow`) with Repository pattern
- **Local Storage**: Room (product tag templates & receipt history) + Preferences DataStore (store customization & salted PIN hash)
- **NFC & Audio**: `NfcAdapter` ReaderMode, `Ndef`/`NdefFormatable`, `ToneGenerator`, `TextToSpeech`
- **Gradle**: Gradle Wrapper `9.3.1`, AGP `9.1.1`, `compileSdk` / `targetSdk 37` (`android-37.0`), JDK 21

---

## Building Locally

A compiled debug APK is included in the root project folder as **`TopTapShop-debug.apk`**.

### Prerequisites
- JDK 21
- Android SDK with `platforms;android-37.0` and `build-tools;37.0.0`

### Compile Debug APK
```bash
chmod +x gradlew
./gradlew :app:assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

### Compile Signed Release APK (with a temporary keystore)
```bash
keytool -genkeypair \
  -keystore /tmp/toptapshop-release.jks \
  -storetype PKCS12 \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 365 \
  -storepass "YourPassword" \
  -keypass "YourPassword" \
  -dname "CN=TopTapShop, O=TopTapShop, C=US"

KEYSTORE_PATH="/tmp/toptapshop-release.jks" \
STORE_PASSWORD="YourPassword" \
KEY_PASSWORD="YourPassword" \
./gradlew :app:assembleRelease
```
Output: `app/build/outputs/apk/release/app-release.apk`

> **Note:** Never commit real production keystores or passwords to source control.

---

## GitHub Actions CI/CD

The workflow at [`.github/workflows/android-build.yml`](.github/workflows/android-build.yml) runs automatically on pushes/pull requests to `main`/`master` and can also be triggered manually (`workflow_dispatch`).

It performs the following steps:
1. Installs JDK 21 and Android SDK `platforms;android-37.0` + `build-tools;37.0.0`.
2. Restores `debug.keystore` from `debug.keystore.base64` (or creates a temporary debug keystore if absent).
3. Generates an **ephemeral temporary release keystore** (alias `upload`, randomized masked password via `openssl`) to sign the release APK—and deletes it automatically when the job finishes.
4. Builds both **`TopTapShop-debug.apk`** and **`TopTapShop-release.apk`**.
5. Verifies both APK signatures using `apksigner verify --print-certs`.
6. Uploads both APKs as downloadable workflow artifacts.

### Optional: Signing with Your Own Release Key
If you later want GitHub Actions to sign releases with your persistent upload key, add these repository secrets in **Settings → Secrets and variables → Actions**:
- `RELEASE_KEYSTORE_BASE64` — Base64-encoded `.jks`/`.keystore` file (with alias `upload`)
- `RELEASE_STORE_PASSWORD` — Keystore password
- `RELEASE_KEY_PASSWORD` — Key password

When present, the workflow automatically uses them instead of generating a temporary keystore.

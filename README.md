# Floating Bubble AI Assistant Ultimate

Native Android productivity & AI assistant built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM + Clean Architecture**, **Room**, **DataStore**, **Hilt**, and a **Dark Liquid Glass** overlay system.

Developed by **Yansz** (Instagram: `@ysz_the_worker_dev` · TikTok: `@newdevnlb`).

---

## Tech Stack & Stable Library Versions

- **Language & Build**: Kotlin `2.4.21`, AGP `9.1.1`, KSP `2.3.5`, `compileSdk 36`, `targetSdk 36`, `minSdk 24`
- **UI**: Jetpack Compose BOM `2024.09.00`, Material 3, Navigation Compose `2.8.9`, Coil `2.7.0`
- **Architecture & DI**: Hilt `2.59.2` (with `kotlin-metadata-jvm:2.4.21` alignment for Kotlin 2.4 metadata compatibility), Hilt Navigation Compose `1.2.0`, ViewModel & `collectAsStateWithLifecycle` (`2.8.7`)
- **Persistence & Security**:
  - Room `2.7.0` (database schema v3 with local entities & DAOs)
  - Preferences DataStore `1.1.7`
  - AndroidX Biometric `1.1.0` (`BiometricPrompt` + `BiometricManager`)
  - AndroidX Security Crypto `1.1.0-alpha06` (Android Keystore `MasterKey` + `EncryptedSharedPreferences`)
- **AI, OCR & Networking**:
  - Free Internet AI (`Pollinations` HTTP API via OkHttp `4.10.0` / Retrofit `2.12.0` / Moshi `1.15.2`)
  - Firebase AI Logic (`firebase-bom 35.1.0` + App Check)
  - ML Kit Text Recognition `16.0.1` (for Accessibility screen scan, Crop Area Scan, and local PDF page OCR)

---

## Integrated Features

### Core Assistant & Bubble System
- **Floating Bubble & Resizable Overlay Panel**: Interactive bubble over other apps with 12 bubble styles (`UFO`, `Robot`, `Alien`, `Cat`, `Planet`, `Neon Orb`, `Crystal`, `Energy Ball`, `Ghost`, `Hologram`, `Cyber Core`, `Minimal Circle`), Incognito visual privacy mode, and instant Emergency Stop.
- **Accessibility Screen Scan & Crop Area Scan**: Reads on-screen text/questions via `AccessibilityService` (`takeScreenshot` on Android 11+ or accessibility node traversal on older versions) without MediaProjection screen recording prompts.
- **AI Chat, Translator, Gallery, Buka AI & Browser**: Synchronized chat conversations, multi-language translator, zero-permission Android Photo Picker gallery + AI vision, external AI WebViews, and built-in WebView browser.
- **Username & Password Auth**: Local salted PBKDF2-HMAC-SHA256 authentication with registration, security-question password reset, and per-user isolated Room history.

### 9 Integrated Productivity & Security Modules
1. **Smart Clipboard**: Explicit user-triggered clipboard read with consent dialog, floating glass cards, pin/search/category filter (`Semua`, `Umum`, `Tautan`, `Kode`, `Belajar`), copy/edit/delete, privacy clear controls, and AI actions (`Tanya AI`, `Jelaskan`, `Ringkas`, `Terjemahkan`, `Tulis Ulang`). Never silently monitors the background clipboard.
2. **Fingerprint / Biometric Login**: Replaces all voice assistant functionality. Opt-in from **Settings -> Keamanan Sidik Jari** requiring one-time password confirmation + official Android `BiometricPrompt`. Uses Android Keystore `MasterKey` + `EncryptedSharedPreferences` for an unlock token paired with `passwordChangedAtMillis` (never stores raw passwords or biometric data). Enforces 3-attempt lockout, auto-disables if rooted or lockscreen removed, invalidates on password change/reset, and offers *"Tetap Aktifkan Sidik Jari"* vs *"Hapus Semua Data Login & Keluar"* on logout.
3. **Quick Notes**: Room-backed notes and interactive checklists (`[ ]` / `[x]`) with 450 ms debounced autosave, category tags, pinning, search, timestamps, delete confirmation, and AI actions.
4. **Floating Calculator**: Safe recursive-descent `MathExpressionParser` supporting arithmetic, operator precedence, parentheses, `^`, `%`, `.`/`,` decimals, and scientific functions (`sqrt`, `sin`, `cos`, `tan`, `log`, `ln`, `abs`, `pi`, `e`), plus compact/scientific toggle, undo stack, copy result, Room calculation history, and state persistence when minimized.
5. **AI Document Reader**: Storage Access Framework (`OpenDocument` + overlay `DocumentPickerBridgeActivity`) supporting local PDF (`PdfRenderer` + ML Kit OCR), DOCX (`ZipInputStream` + `XmlPullParser` on `word/document.xml`), and text files (`.txt`, `.md`, `.csv`, `.json`, `.xml`). Displays title, format, page count, progress, page selector, Room cache, and an explicit AI consent preview showing exact text sent before running AI actions.
6. **Gesture Control**: Customizable `Single Tap`, `Double Tap`, `Long Press`, and directional `Swipe Up/Down/Left/Right` plus sensitivity/timing sliders and an interactive live preview pad. Differentiates gentle position drag from quick flick swipes without intercepting touches outside the bubble bounds.
7. **Quick App Launcher**: Uses Play-compliant `<queries>` (`ACTION_MAIN` + `CATEGORY_LAUNCHER`, never `QUERY_ALL_PACKAGES`) to list launchable apps with genuine app icons and labels, search, pin favorites, reorder, remove shortcuts, and launch via standard Android launch intents.
8. **Theme Studio**: Global Dark Liquid Glass customization for primary glow, accent, secondary glow, glass opacity, blur intensity (with pre-Android 12 gradient translucency fallback), reflection intensity, border brightness, shadow strength, high-contrast accessibility text, and 6 curated presets applied live across both `MainActivity` and `FloatingBubbleService`.
9. **Custom Quick Tools**: Unified 17-tool registry supporting pin/unpin, reorder, hide/show (enforcing at least 1 visible tool), favorites & recent tool tracking, compact vs expanded panel grid toggle, and restore defaults.

---

## Privacy & Google Play Policy Compliance

- **No `QUERY_ALL_PACKAGES`**: App Launcher discovers only launchable apps via `<intent>` filter queries (`ACTION_MAIN` + `CATEGORY_LAUNCHER`).
- **No Broad Media Storage Permissions**: Uses `ActivityResultContracts.PickVisualMedia` (Photo Picker) for images and Storage Access Framework (`OpenDocument`) for documents.
- **User-Initiated Clipboard**: Reads clipboard strictly on explicit user button press after consent.
- **Local Keystore Biometrics**: Official `BiometricPrompt` unlocks only an opaque token bound to password version; passwords are never stored in plaintext.

---

## AI Configuration

- **Default**: **AI Gratis (Internet Langsung)** works immediately with an internet connection and no server or API key setup.
- **Optional Providers**: Gemini (via Firebase AI Logic & App Check), or custom OpenAI / Anthropic / DeepSeek / Proxy keys configured directly in **Pengaturan**.

---

## Troubleshooting

- **Overlay Bubble Not Showing**: Grant *"Display over other apps"* permission (`ACTION_MANAGE_OVERLAY_PERMISSION`) from Dashboard or Settings.
- **Auto Kerjakan / Crop Scan Reports Empty Text**: Enable the app's Accessibility Service (`FloatingBubbleAccessibilityService`) in Android Accessibility Settings.
- **Fingerprint Toggle Disabled**: Verify screen lock (PIN/Pattern/Password) and at least one enrolled fingerprint exist in Android System Settings.

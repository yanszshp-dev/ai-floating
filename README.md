# Floating Bubble AI Assistant

Aplikasi produktivitas dan asisten belajar native Android berbasis **Kotlin**, **Jetpack Compose**, **Material 3**, **Dark Liquid Glass UI**, **WindowManager Overlay**, **AccessibilityService Screen Scanner**, **ML Kit OCR**, **Room Database**, dan **DataStore**.

- **Developer:** Yansz
- **Instagram:** [@ysz_the_worker_dev](https://www.instagram.com/ysz_the_worker_dev/)
- **TikTok:** [@newdevnlb](https://www.tiktok.com/@newdevnlb)

## Pembaruan Utama

1. **Login Username & Password + Daftar + Lupa Password**
   - Halaman autentikasi lengkap dengan tab **Masuk (Login)**, **Daftar Akun Baru**, toggle tampilkan/sembunyikan password, opsi *Ingat Sesi Login*, **Lupa Password** melalui pertanyaan pemulihan, dan edit **Profil Pengguna**.
   - Password dan jawaban pemulihan di-hash menggunakan **PBKDF2** dengan salt acak unik per akun dan disimpan di Room Database.

2. **Scan Layar via Layanan Aksesibilitas (Tanpa Transmisi Layar)**
   - **Auto Kerjakan** dan **Crop Area Scan** tidak lagi menggunakan dialog *screen casting / MediaProjection*.
   - Pembacaan teks layar berjalan melalui `BubbleAccessibilityService` (`AccessibilityNodeInfo` pada seluruh versi Android API 24+, ditambah `AccessibilityService.takeScreenshot` + ML Kit OCR pada Android 11+/API 30+ untuk konten gambar/kanvas).

3. **AI Gratis Langsung via Internet (Tanpa Server Pribadi & Tanpa API Key)**
   - Provider default menggunakan **AI Gratis (Internet Langsung)** (`FREE_INTERNET` — endpoint publik kompatibel OpenAI Pollinations AI `https://text.pollinations.ai/openai` + fallback GET) yang langsung aktif hanya dengan koneksi internet tanpa server backend maupun API key.
   - Tetap mendukung pilihan **Gemini (Firebase AI Logic)** serta konfigurasi API key kustom (OpenAI, Anthropic, DeepSeek, Custom Proxy) di Pengaturan.

## Fitur Utama Lainnya

- **Floating Bubble Interaktif & 12 Tema Liquid Glass** (`UFO`, `Robot`, `Alien`, `Cat`, `Planet`, `Neon Orb`, `Crystal`, `Energy Ball`, `Ghost`, `Hologram`, `Cyber Core`, `Minimal Circle`), ukuran `48–88dp`, transparansi `10%–100%`, Mode Incognito, dan Emergency Stop.
- **AI Chat Tersinkronisasi Real-Time** antara Floating Panel dan aplikasi utama via `ChatRepository` & Room.
- **Alat Produktivitas Terpadu**: Buka AI Eksternal, Translator, Galeri Photo Picker (`PickMultipleVisualMedia`), dan Browser WebView internal.

## Cara Build APK

```bash
gradle :app:assembleDebug
```

Output debug APK: `app/build/outputs/apk/debug/app-debug.apk`

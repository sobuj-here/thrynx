# 🚀 THRYNX v1.2.2 — Video Player Upgrades, Bluetooth Controls & Android TV Local Media

Welcome to **THRYNX v1.2.2**! This update brings major improvements to the Local Video Player, Bluetooth media playback control, Android TV Local Music & Local Video Player support, and core playback/security enhancements from BitChord v1.10.

---

### ✨ What's New in v1.2.2

#### 🎬 Local Video Player Upgrades & Fixes
- **Enhanced Lock Screen Overlay:** Touching the screen while locked now displays the **current time & battery percentage** at the top, the **unlock button**, and **played time / duration** at the bottom — all automatically hiding **5 seconds** after touch.
- **Pinch-to-Zoom Out Below 100%:** Pinch zoom range expanded to **50% – 500%** (`0.5×` to `5.0×`), allowing smooth zoom-out below 100%.
- **Screen Fit & Scaling Fix:** Fixed aspect ratio distortion, clipping, and overflow bugs across **Fit to screen**, **Fill screen**, and **Zoom/Crop** modes using container-bounded scaling.
- **Bluetooth Media Control Support:** Added Media3 `MediaSession` & `ForwardingPlayer` integration for the video player so Bluetooth headphones and speakers can control Play/Pause and Next/Previous video seamlessly.

#### 📺 Android TV Local Music & Video Player
- **Local Music on TV:** Added a dedicated **Local Music** section directly in the Android TV Library, scanning both internal TV storage and connected USB drives.
- **Local Video Player on TV:** Added a new **Videos** tab in the Android TV top bar and **Local Videos** in Library, complete with USB drive scanning, thumbnails, folder browsing, and full D-pad remote control (`Center`: Play/Pause, `Left/Right`: Seek -10s/+10s, `Up/Down`: Controls).

#### 🎧 BitChord v1.10 Core & Listen Together Fixes
- **Listen Together Party Fix:** Fixed an issue where **Create a party** and **Join existing** buttons stayed disabled due to empty CI server fallback config or signed-out state; parties now work out of the box with the default server and guest support.
- **Sleep Timer 30s Fade-Out:** Audio gently fades out over the final 30 seconds before pausing when the sleep timer expires.
- **Update Verification (SHA-256 & Size):** In-app APK updates verify GitHub asset size and SHA-256 digest before installation.
- **Sensitive Log Redaction:** Exported diagnostic logs automatically redact signed URL tokens, API keys, and auth headers.

---

### 📦 Which APK Should You Download?

| APK File | Best For | Description |
|---|---|---|
| **`tv-prod-universal-release.apk`** | 📺 **Android TV / Google TV (Recommended)** | For all Android TVs, Google TV streaming sticks (Chromecast, Mi Box, Fire TV, Nvidia Shield). |
| **`app-prod-arm64-v8a-release.apk`** | 📱 **Modern Android Phones (Recommended)** | For 99% of Android smartphones (Samsung, Xiaomi, OnePlus, Vivo, Oppo, Realme, Pixel, etc.). Fast & optimized. |
| **`app-prod-x86_64-release.apk`** | 💻 **PC Emulators & ChromeOS** | For BlueStacks, LDPlayer, NoxPlayer, Windows Subsystem for Android (WSA), and x86_64 PCs. |
| **`app-prod-armeabi-v7a-release.apk`** | 📱 **Older 32-bit Android Devices** | For older budget or legacy smartphones. |
| **`app-prod-universal-release.apk`** | 🌐 **Universal (All Devices)** | Contains all CPU architectures. Guaranteed to install on any Android device, but has a larger file size. |

---

**Full Changelog**: https://github.com/sobuj-here/thrynx/compare/v1.2.1...v1.2.2

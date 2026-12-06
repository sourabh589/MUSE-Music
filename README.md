# MUSE
**Music, Made Yours.**

An offline-first Android music player designed with a full-app **Liquid Glass UI** (Dark & Light modes) and an extra **Wi-Fi Music Room** feature that lets up to **6 devices** listen to the same song in sync over local Wi-Fi, hotspot, or Wi-Fi Direct.

---

## Features

### 1. Offline Music Player (Main Priority)
- **Local Library**: Automatically scans device audio files (`MP3`, `FLAC`, `M4A`, `WAV`, `OGG`, `AAC`) into **Songs**, **Albums**, **Artists**, and **Favorites**, with instant search and sorting.
- **Playlists**: Create custom playlists and manage tracks offline (stored locally with Room).
- **Background Playback**: Powered by AndroidX Media3 (`ExoPlayer` + `MediaSessionService`) with lock-screen controls, media notifications, audio focus handling, and auto-pause on headphone disconnect.
- **Equalizer & Bass Boost**: 5-band EQ, built-in presets, and Bass Boost slider.
- **Sleep Timer & Speed**: Countdown timer (10m–60m or End of Track) with smooth fade-out, plus playback speed from `0.5x` to `2.0x`.

### 2. Liquid Glass UI
- Dark & Light frosted glass theme toggle across every screen and bottom sheet.
- Translucent glass cards with specular hairline borders and subtle dynamic album-art ambient tinting.
- Uses hardware `RenderEffect` blur on Android 12+ and smooth multi-layer frosted surfaces on Android 8–11.

### 3. Wi-Fi Music Room (Up to 6 Devices)
- **Same Wi-Fi / Hotspot**: Auto-discovers nearby rooms via Android NSD (`_syvraroom._tcp.`) or connects via Host IP + 4-digit Room Code.
- **Wi-Fi Direct**: Create or join a direct phone-to-phone room with no router or hotspot required.
- **Zero-Copy Guest Listening**: Host streams the active local song over an embedded HTTP Range server (`206 Partial Content`), so guests don't need the song file on their phone.
- **Tight Sync**: NTP-style UDP clock sync + periodic drift correction keeps all 6 devices aligned.

---

## Requirements
- **Android Studio**: Ladybug (2024.2.1) or newer
- **JDK**: Java 17 (bundled with Android Studio)
- **Android SDK**: Compile SDK 35, Min SDK 26 (Android 8.0+)
- **Physical Android Devices** recommended for testing Equalizer hardware effects and multi-device Wi-Fi / Wi-Fi Direct Music Rooms.

---

## How to Open, Build & Run
1. **Unzip** `SyvraMusic-v1.0.0.zip` to a folder on your computer.
2. Open **Android Studio** -> **File** -> **Open** -> select the `SyvraMusic` folder.
3. Wait for **Gradle Sync** to download dependencies (requires internet on first sync).
4. Connect an Android phone (USB Debugging enabled) or start an Android Emulator.
5. Click **Run** (`Shift + F10`) to install and launch **MUSE**.
6. Grant audio library permission when prompted to scan your offline music.

---

## Known Limitations (v1.0.0)
- **Wi-Fi Direct on Emulators**: Android Emulators do not simulate Wi-Fi Direct hardware; test Wi-Fi Music Room on 2–6 physical Android phones.
- **Equalizer Support**: Some emulators or low-level OEM audio stacks disable `android.media.audiofx.Equalizer`; the app detects this gracefully and displays a clear message without crashing.
- **Sync Tolerance**: Typical LAN/Wi-Fi Direct sync stays within ~30–60 ms; Bluetooth headphones add device-specific latency (100–250 ms), so wired headphones or phone speakers give the tightest multi-device sync.
- **Offline Lyrics & Home-Screen Widget**: Planned for `v1.1.0`.

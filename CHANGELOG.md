## [1.3.2] - 2026-12-06
### Changed & Added
- **Normal Song Timeline:** Replaced the animated waveform timeline with a clean, standard Material 3 progress slider for distraction-free, zero-overhead seeking.
- **More Indian Hindi Radio Channels:** Added curated Indian Hindi, Bollywood, AIR FM, Romantic, Bhakti, and Indian Lo-Fi channels plus `countrycode=IN` Radio Browser filtering.
- **GitHub Update Check Connected:** Connected Settings -> App Updates to `sourabh589/MUSE-Music` releases.

## [1.3.1] - 2026-12-05
### Changed
- **Rebranded App to MUSE (*Music, Made Yours.*):**
  - Replaced app name, UI headers, strings, and docs with **MUSE**.
  - Generated and integrated a new high-resolution **MUSE** dark-glass app icon across all Android launcher densities (`mdpi`–`xxxhdpi` + 512×512 Play Store icon).

## [1.3.0] - 2026-12-05
### Added (Optional Online Features)
- **Auto Synced Lyrics Fetcher (`OnlineLyricsFetcher`)**: Fetches synced `.lrc` lyrics via LRCLIB when offline lyrics are missing and caches them locally for permanent offline playback.
- **Missing Album Art & Tag Fixer (`OnlineMetadataFixer`)**: Fetches high-res cover art, artist, album, and genre metadata for tracks with missing tags and stores them locally in Room + `filesDir/art_cache`.
- **Live Internet Radio (`OnlineRadioRepository`)**: Stream live Hindi, Bollywood, Lo-Fi, Chill, Devotional, and Pop stations directly via ExoPlayer.
- **Google Drive Cloud Audio Streaming (`GoogleDriveAudioStreamer`)**: List and stream your personal audio files from Google Drive.
- **In-App Update Checker (`UpdateChecker`)**: Check for new releases from Settings -> About.
- **UI Finish & Performance**: Added Liquid Glass vs. Matte Glass switcher, minimal collapsible Settings toggle, and zero-jitter 60/120fps scroll optimizations.

## [1.2.1] - 2026-12-04
### Changed & Added
- **Player Appearance Transformation (3 Distinct Layouts)**
  - *Aurora Glass*, *Frosted Silver*, and *Midnight Glow* now transform artwork shape, card structure, control styling, and typography hierarchy.
- **Lightweight Waveform Timeline**
  - Clean 36-bar waveform progress bar with cyan indicator dot that pauses animation when playback is paused.
- **Smart Recommendations & Mood Playlists**
  - On-device `SmartRecommendationEngine` (6 categories on Home) and `MoodPlaylistGenerator` (10 automatic offline mood playlists).
- **12-Section Settings & Google Drive AppData Backup**
  - Added Playtime stats, Google Drive backup/restore (`drive.appdata`), Custom Sleep Timer, Hidden Files, Recently Deleted restore/erase, Playback & Notification toggles, English/Hindi localization, Feedback, and About.
- Replaced default adaptive vector launcher icons with the high-resolution SYVRA Liquid Glass app icon (`ic_launcher.png` & `ic_launcher_round.png`) across all Android densities (`mdpi` through `xxxhdpi`) plus a 512×512 Play Store icon.

## [1.2.0] - 2026-12-03
### Added & Redesigned
- **Premium Brand Redesign (Default: Midnight Violet)**
  - Near-black & dark charcoal palette with lavender/electric purple accents, clean typography, and restrained glassmorphism on floating navigation and mini-player.
- **New Home / Discover Screen**
  - Header with SYVRA mark, time-aware greeting, Wi-Fi Music Room shortcut, Favorites shortcut, and profile avatar.
  - *"Your Music, Your Universe"* headline, offline category chips, and horizontal Featured Collections (*Recently Played*, *Your Mix*, *Most Played*, *Recently Added*, *Favorite Tracks*) generated from real local data.
- **My Music Screen**
  - Browse by All Songs, Albums, Artists, Genres, Folders, Favorites, Recently Played, Recently Added, and Most Played; search across all metadata.
  - Full 9-action Song Menu (Play Now, Play Next, Add to Queue, Add to Playlist, Favorite, View Info, Share, Set as Ringtone, Delete Song) + multi-select batch deletion.
- **Theme Studio (6 App-Wide Themes + Custom Accent)**
  - *Midnight Violet*, *Aurora Cyan*, *Rose Quartz*, *Emerald Pulse*, *Frosted Silver*, and *Sunset Ember*, plus custom accent swatches and Light/Dark mode.
- **Ringtone Creator**
  - Waveform trimmer with Start/End handles, clip-only preview, and offline export (Ringtone, Alarm, Notification, Audio File) via `MediaExtractor` + `MediaCodec` + `MediaMuxer`, plus default ringtone assignment.
- **Delete Song System**
  - Explicit choice between *Remove from Library* (non-destructive) and *Delete from Device* (with `MediaStore.createDeleteRequest` user consent on Android 11+).
- **Offline Lyrics, Queue, Virtualizer & Playlist Management**
  - Companion/manual `.lrc` synced lyrics with auto-scroll, Queue reordering/clearing, Playlist rename & track reordering, 3D Virtualizer, and Excluded Folders manager.

# Changelog

All notable changes to **SYVRA Music** (*Music, Made Yours.*) are documented in this file.

## [1.1.0] - 2026-12-03
### Changed & Added
- **Layout & Liquid Glass Polish**
  - Eliminated Mini Player / Bottom Navigation overlap using a dedicated flex-column layout so scrollable lists never hide behind fixed controls.
  - Replaced bounded blur with `BlurredEdgeTreatment.Unbounded` to remove the top-left rectangular glow seam.
  - Increased frosted contrast on fixed bars (`MiniPlayerBar`, `GlassNavBar`) and simplified the bottom navigation so only the active tab carries a glowing pill.
- **Offline Scanner Reliability**
  - Updated `LocalAudioScanner` so downloaded MP3/M4A/FLAC files in `Downloads` or `Music` are discovered even when OEM `MediaStore` marks `IS_MUSIC = 0`.
- **Full Player Redesign**
  - Added interactive **Waveform Timeline** (`WaveformSeekBar`) supporting tap and drag seeking.
  - Moved Equalizer, Playback Speed, Sleep Timer, and Player Appearance into a clean **three-dot menu**.
  - Added **3 selectable Player Appearance Themes** with live visual previews: *Aurora Glass*, *Frosted Silver*, and *Midnight Glow*.
- **Organized Settings**
  - Grouped Settings into **Display**, **Notifications**, **Privacy** (Room-backed Listening History viewer & clear, Personalized Recommendations toggle), and **About**.

## [1.0.1] - 2026-12-03
### Fixed
- Fixed unescaped `\r\n` line breaks inside HTTP header string literals in `LocalAudioHttpServer.kt` that caused Kotlin compilation errors.

## [1.0.0] - 2026-12-03
### Added
- **Offline Music Player (Primary Experience)**
  - Fast local audio library scanning via Android `MediaStore` (Songs, Albums, Artists, Favorites, Search, and Sort).
  - Custom playlists backed by Room database (create, rename/delete, add/remove tracks).
  - Background playback via AndroidX Media3 (`ExoPlayer` + `MediaSessionService`) with lock-screen & notification controls and automatic headphone-disconnect pause.
  - Mini Player and expandable Full-Screen Now Playing sheet with queue viewer, shuffle, and repeat modes (Off / All / One).
  - 5-band Equalizer with presets and Bass Boost (`AudioEffect` bound to ExoPlayer session).
  - Sleep Timer (10m–60m + End of Track with smooth 5-second fade-out) and Playback Speed control (0.5x–2.0x).
- **Liquid Glass UI**
  - Full-app Liquid Glass surface system with translucent layers, specular light-catching borders, and dynamic album-art ambient backdrop.
  - Persistent Dark Glass & Light Glass theme toggle.
  - Hardware blur support on Android 12+ (API 31+) with graceful frosted-glass fallback on Android 8–11.
- **Wi-Fi Music Room (Secondary Extra Feature)**
  - Synchronized multi-device playback for up to **6 devices** (1 Host + 5 Guests).
  - Dual discovery & connection modes: Same Wi-Fi / Phone Hotspot (NSD auto-discovery + manual IP/code) and Wi-Fi Direct (`WifiP2pManager`).
  - Embedded local HTTP Range audio server so the Host streams the active offline track to Guests automatically.
  - NTP-style UDP clock-offset calculation and periodic drift correction.

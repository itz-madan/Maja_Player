<div align="center">

# MAJA Player

**Ad-Free YouTube Client, Music & Local Media Player for Android — crafted with a Liquid Glass UI**

[![Release](https://img.shields.io/github/v/release/itz-madan/Maja_Player?style=for-the-badge&color=A78BFA&label=Latest%20Release)](https://github.com/itz-madan/Maja_Player/releases)
[![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-2DD4BF?style=for-the-badge&logo=android&logoColor=white)](https://github.com/itz-madan/Maja_Player/releases)
[![License](https://img.shields.io/github/license/itz-madan/Maja_Player?style=for-the-badge&color=60A5FA)](LICENSE)

[Download APK](https://github.com/itz-madan/Maja_Player/releases/latest) · [Report a Bug](https://github.com/itz-madan/Maja_Player/issues/new) · [Features](#features) · [Screenshots](#screenshots) · [Build from Source](#build-from-source)

</div>

---

**MAJA Player** (`com.khepilabs.maja`) is a lightweight, open-source Android video, music, and local media player. It combines ad-free YouTube streaming, background audio mode, Shorts, offline downloads, and a full-featured local video/music player into one cohesive **Liquid Glass** interface.

## Features

- **Ad-Free YouTube & Shorts:** Clean playback powered by Media3 (ExoPlayer) with SponsorBlock & DeArrow support.
- **Audio Mode & Mini Music Bar:** Switch any online video or local video to background audio mode and control playback from the unified bottom mini music bar (while Shorts always stay in video mode).
- **Local Media Player:** Built-in local video & music browser with folder view, rename/delete + 30-day Trash Bin, gesture controls, sleep timer, and AutoEq headphone equalizer profiles.
- **Liquid Glass UI:** Translucent frosted surfaces, glowing purple & teal hero cards across Library, Settings, Downloads, General, and About MAJA, plus customizable accent themes.
- **Offline Downloads:** Download videos or audio to `Movies/maja` and `Music/maja` with quality selection and Wi-Fi controls.
- **In-App Updater:** Built-in GitHub release update checker (`maja.json`) with release notes and background update notifications.

---

## Screenshots

| Library | Settings | About MAJA |
| :---: | :---: | :---: |
| <img src="screenshots/library.jpg" width="230" alt="MAJA Library Screen" /> | <img src="screenshots/settings.jpg" width="230" alt="MAJA Settings Screen" /> | <img src="screenshots/about.jpg" width="230" alt="About MAJA Screen" /> |

| General Settings | Downloads Settings | Audio Mode |
| :---: | :---: | :---: |
| <img src="screenshots/general.jpg" width="230" alt="MAJA General Settings" /> | <img src="screenshots/downloads.jpg" width="230" alt="MAJA Downloads Settings" /> | <img src="screenshots/audio-player.jpg" width="230" alt="MAJA Audio Player" /> |

---

## Download & Installation

Download the APK for your device architecture from the [Releases page](https://github.com/itz-madan/Maja_Player/releases):

- `MAJA_1.0.0_arm64-v8a.apk` — Recommended for most modern Android phones (64-bit ARM, smallest size).
- `MAJA_1.0.0_armeabi-v7a.apk` — For older 32-bit ARM devices.
- `MAJA_1.0.0_universal.apk` — Works on all supported ARM devices.

---

## Build from Source

### Requirements
- JDK 17
- Android SDK (API 37)

### Build Release APK
1. Create `keystore.properties` in the project root (git-ignored):
   ```properties
   storeFile=path/to/your-release.jks
   storePassword=your-store-password
   keyAlias=your-key-alias
   keyPassword=your-key-password
   ```
2. Run Gradle:
   ```bash
   ./gradlew :mobile:assembleStmobileRelease
   ```
   Output APKs are generated under `mobile/build/outputs/renamed_apks/stmobileRelease/`.

---

## Credits

- **MAJA Player:** [itz-madan](https://github.com/itz-madan/Maja_Player)
- **MeeTube:** [yashoncode/meetube](https://github.com/yashoncode/meetube)
- **SmartTube:** [yuliskov/SmartTube](https://github.com/yuliskov/SmartTube)
- **NextPlayer:** [anilbeesetti/nextplayer](https://github.com/anilbeesetti/nextplayer)
- **Backdrop:** [Kyant0/Backdrop](https://github.com/Kyant0/Backdrop)
- **AutoEq:** [jaakkopasanen/AutoEq](https://github.com/jaakkopasanen/AutoEq)

---

## GitHub Search / Discoverability Tips

After pushing, add these **Topics** in your GitHub repository settings (gear icon on the right side of the repo page -> **Topics**) so MAJA Player shows up in GitHub & Google searches:

`android` `youtube-client` `media-player` `music-player` `video-player` `liquid-glass` `exoplayer` `media3` `sponsorblock` `open-source`

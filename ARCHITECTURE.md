# Nagham Music (نغم ميوزك) — Architecture Overview

Standalone Android music client (**`com.nagham.music`**) built with Kotlin 2.4.10, Jetpack Compose (Material 3 Expressive), Hilt, Room, Media3, Ktor, and OkHttp.

It preserves **100% of the real streaming engine, libraries, and features** from `music-lite` (`9nndr/flow-music-lite`), rebranded with a new **Obsidian Studio & Sonic Emerald** design system (`NaghamDesignTokens.kt`, `.interface-design/system.md`) and a standalone GitHub Actions CI build pipeline.

## Important Source Clarification
Music discovery, artists, playlists, radio, and audio playback come from **YouTube Music / InnerTube** (`data/music/YouTubeMusicService.kt` + `innertube/InnerTube.kt`), **not** Spotify.

## Logical Layers (Inside `:app`)
| Layer | Key Packages | Responsibility |
| --- | --- | --- |
| **Design System** | `ui/theme/` (`NaghamDesignTokens`, `FlowPalettes`, `Dimensions`, `NavigationMotion`, `Theme`) | Obsidian Studio palette, 4dp spacing grid, RTL tokens, spring motion |
| **Presentation (UI)** | `ui/screens/`, `ui/components/` | Home, Search, Music Player, Queue, Radio, Library, Playlists, Equalizer, Lyrics, Recognition, Settings |
| **Playback Engine** | `player/`, `player/sabr/`, `service/` | Media3 playback, SABR streaming, SponsorBlock, Android Auto, background service |
| **Data & Catalog** | `data/music/`, `data/newmusic/`, `innertube/`, `data/repository/` | YouTube Music catalog, InnerTube client, PoToken/Cipher, recommendations, playlists |
| **Audio & EQ** | `data/audio/eq/` | Parametric equalizer, AutoEq import, built-in presets, filter math |
| **Offline & Storage** | `data/download/`, `data/local/` | Room database (`AppDatabase`), chunk stitching downloads, DataStore preferences, backups |
| **Lyrics & Recognition** | `data/lyrics/`, `data/recognition/` | KuGou/Paxsenix synced lyrics, audio fingerprinting & song recognition |
| **DI & App Startup** | `di/`, `FlowApplication.kt`, `MainActivity.kt` | Hilt modules, startup warmups, memory trim handling |

## Building a Real APK
Because this project uses `compileSdk 37.1`, `build-tools 37.0.0`, AGP `9.5.1`, and Kotlin `2.4.10`, builds run automatically on **GitHub Actions** (`.github/workflows/build.yml`). Push this folder to a GitHub repository and download the built **`arm64-v8a`** APK from the **Actions** tab (works with or without a private release keystore).

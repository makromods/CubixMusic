# CUBIX MUSIC

**Your Music. Your Minecraft. Your Cubix.**

A complete multi-platform music player mod for Minecraft Java Edition 1.21.11 (Fabric)

Developed by **MakronDX**

---

## Features

- **Local Music**: MP3, OGG, WAV support + library scanner
- **Online Providers**:
  - Jamendo (Client ID integrated)
  - Audius (public access)
  - Internet Archive (public domain / CC audio)
- **Multi-provider search** with result merging
- **Playlists** (create, favorites, JSON storage)
- **Music Player** with queue, shuffle, repeat, volume
- **Spotify-inspired GUI** (dark + neon violet theme)
- **Config system** (`config/cubixmusic.json`)
- **Keybind**: Press **M** to open the player

---

## Requirements

- Minecraft **1.21.11**
- Fabric Loader **≥ 0.16.0**
- Fabric API
- Java **21**

---

## Building

```bash
git clone <this-repo>
cd cubixmusic
./gradlew build
```

The JAR will be in `build/libs/cubixmusic-1.0.0.jar`

> Note: First build downloads Minecraft + mappings. Needs decent RAM (4GB+ recommended).

---

## Installation

1. Install Fabric for 1.21.11
2. Put `cubixmusic-1.0.0.jar` + Fabric API into `mods/`
3. Launch Minecraft
4. Press **M** in-game to open Cubix Music

---

## Configuration

File: `.minecraft/config/cubixmusic.json`

Important fields:
- `jamendoClientId` → already set to your ID
- `volume`, `shuffle`, `repeatMode`
- `autoStart`, `startupPlaylistId`
- Provider enable/disable flags

---

## Project Structure

```
com.makrondx.cubixmusic
├── CubixMusic.java              # Common entry
├── CubixMusicClient.java        # Client entry + keybind
├── config/CubixConfig.java
├── library/Track.java, MusicLibrary.java
├── playlist/Playlist.java, PlaylistManager.java
├── player/MusicPlayer.java
├── online/
│   ├── MusicProvider.java
│   ├── MusicApiManager.java
│   └── providers/
│       ├── JamendoProvider.java
│       ├── AudiusProvider.java
│       └── ArchiveProvider.java
├── network/HttpClient.java
└── gui/screens/CubixHomeScreen.java
```

---

## Notes

- **Client Secret is never stored** in the mod.
- Downloads only when the provider allows it.
- Audio engine is currently state-based (actual OpenAL / JavaSound playback layer can be expanded).
- Icon: place `icon.png` in `src/main/resources/assets/cubixmusic/`

---

## License

MIT License – MakronDX

**Cubix Music** – Developed by MakronDX

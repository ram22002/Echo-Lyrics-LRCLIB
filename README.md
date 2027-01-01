# LRCLIB Lyrics Extension for Echo Compose

<p align="center">
  <img src="assets/icon.png" width="96" height="96" alt="LRCLIB Logo" />
</p>

<p align="center">
  A LRCLIB lyrics extension for <b>Echo Compose</b> (multiplatform Wasm/WASI <code>.ewasm</code>), powered by <a href="https://github.com/brahmkshatriya/echo"><b>Echo</b></a>.
</p>

<p align="center">
  <a href="https://github.com/ram22002/Echo-Lyrics-LRCLIB/releases/latest"><img src="https://img.shields.io/github/v/release/ram22002/Echo-Lyrics-LRCLIB?color=red&label=Release" alt="Latest Release"></a>
  <a href="https://github.com/ram22002/Echo-Lyrics-LRCLIB/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/ram22002/Echo-Lyrics-LRCLIB/build.yml?branch=main&label=Build" alt="Build Status"></a>
  <a href="https://github.com/brahmkshatriya/echo"><img src="https://img.shields.io/badge/Echo-Compose%20Wasm-blue" alt="Echo Compose Extension"></a>
</p>

---

## ✨ Features

- **🎤 LRCLIB Lyrics**: Synced and plain lyrics from LRCLIB, the open lyrics database.
- **⏱️ Lyrics Format**: Synced LRC (with word-timing support) and plain lyrics, with lyric type shown directly in the candidate subtitle.
- **🔒 Sandboxed Wasm/WASI**: Runs across Android, Desktop, iOS, and Web with allowlisted HTTP hosts (`lrclib.net`).

---

## 📥 Installation

### Option 1: Install from Release

1. Install **Echo Compose** (minimum extension version `0.1.0`).
2. Go to the **[Latest Release](https://github.com/ram22002/Echo-Lyrics-LRCLIB/releases/latest)** page.
3. Download the `.ewasm` package (`echo_lyrics_lrclib-<version>.ewasm`).
4. Open or import the downloaded `.ewasm` file in **Echo Compose**.

### Option 2: Auto-Update Store URL

Add the lyrics extension store in **Echo Compose → Settings → Extensions → Add extension**:

```text
https://raw.githubusercontent.com/ram22002/echo-extensions/main/echo_extensions.json
```

---

## ⚙️ Settings

Inside Echo Compose's extension settings for **LRCLIB**:

| Setting | Description | Default |
|---|---|---|
| **API endpoint** | Leave blank for https://lrclib.net/api/ | `Empty` |

---

## 🙏 Credits & Acknowledgments

- **[Echo](https://github.com/brahmkshatriya/echo)** by [Brahmkshatriya](https://github.com/brahmkshatriya)
- **LRCLIB** upstream lyrics service (not affiliated).
- Licensed under **GPL-3.0** (see `LICENSE` and `NOTICE`).

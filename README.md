<div align="center">

# Keep Sheets

**A typewriter for your notes.** One sheet of paper, a carriage that follows your caret, and first-class Persian (RTL) support.

[![Build](https://github.com/KhodeMeity/KeepSheets/actions/workflows/build.yml/badge.svg)](https://github.com/KhodeMeity/KeepSheets/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/KhodeMeity/KeepSheets)](https://github.com/KhodeMeity/KeepSheets/releases/latest)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?logo=jetpackcompose&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

English | [فارسی](README.fa.md)

</div>

---

## Why Keep Sheets?

Most note apps feel like forms. Keep Sheets feels like sitting at a typewriter: the typing line stays where you
are, the paper rolls up under it, and a little carriage with a typebar slides along a rail as you write.
It is built for people who write in **Persian and English** and want the letters to join and flow correctly.

## Features

**Writing**
- Typewriter editor: fixed typing line, platen scroll, carriage + typebar that strike on every key, optional sounds and haptics
- Tap to place the caret anywhere, long-press to select, copy / cut / paste, undo / redo, free scrolling
- Hard wrap that keeps the caret on the same character, even when you edit in the middle of a page
- Page limit of 3,000 characters, with a gentle "out of paper" notice

**Persian first**
- Direction is detected per line (RTL / LTR), Arabic-script letters keep their joins
- The first-line hint and the carriage side follow the active keyboard (Persian or English)
- Six bundled Persian typefaces plus an optional Latin set

**Organise like Google Keep (all offline)**
- Card grid or list, instant search, pinned notes, colours, labels and filters
- Checklists with a "Completed" section, indent and reordering; convert between checklist and page
- Archive, trash (7-day restore), multi-select, duplicate
- Export as text, picture, PDF or Markdown; local backup and restore as one `.zip`
- App lock with a 4-digit PIN

**Pages and photos**
- Attach a photo from the gallery or camera; it is taped to the sheet, can be dragged anywhere and resized
- Topics (`#`) to group notes, with filtering on the home screen
- Reading mode: the page as one smooth scrolling sheet, with word selection and copy

**Look and share**
- Day / night themes, paper styles and grain, live preview in **Studio**
- Share as plain text or as a styled PNG card that is an exact copy of what you see in the editor

**Private by design**
- Everything stays on your device. The app asks for no internet permission.

## Download

Get the latest APK from the **[Releases](https://github.com/KhodeMeity/KeepSheets/releases)** page:

| Build | What it is |
|---|---|
| `vX.Y.Z` | A tagged, versioned release |
| `Latest build` (pre-release) | Rebuilt automatically from the newest commit on the default branch |

1. Download `KeepSheets-<version>.apk` on your phone.
2. Open it and allow *install from this source* when Android asks.
3. Optional: compare the file with the `.sha256` shipped next to it.

> Builds are signed with the public debug key so they update over one another. They are not Play Store builds.

## Build from source

Requirements: JDK 17 and Android SDK 35 (or just Android Studio Ladybug+).

```bash
git clone https://github.com/KhodeMeity/KeepSheets.git
cd KeepSheets
./gradlew assembleDebug
# -> app/build/outputs/apk/debug/app-debug.apk
```

No local toolchain? Fork the repo: **GitHub Actions** builds an APK on every push (see the *Actions* tab).

## Project layout

```
app/src/main/java/app/box/typewriter
├── data/        Room (notes) and DataStore (settings)
├── ui/
│   ├── editor/      the typewriter, reading mode, editor screen, text layout helpers
│   ├── components/  rail + carriage drawing, icons, paper-style dialogs / sheets / sliders
│   ├── home/        note list and topic filter
│   ├── studio/      appearance settings with live preview
│   └── theme/       colors, fonts
└── util/        export, photo geometry, keyboard language, undo history, sounds, haptics
```

More detail in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md). Release steps are in [docs/RELEASING.md](docs/RELEASING.md).

## Tech stack

Kotlin 2.0 · Jetpack Compose (custom-drawn UI, no stock Material widgets) · Room · DataStore · Coroutines ·
Gradle (Kotlin DSL) · GitHub Actions.

## Roadmap

- [x] Search across notes
- [ ] Freehand drawing notes (pen, marker, highlighter, eraser)
- [ ] Voice notes
- [ ] Home-screen widgets
- [ ] Fingerprint / biometric unlock and per-note lock
- [ ] Drag-and-drop reordering in checklists
- [ ] Persian translation of the app's own labels
- [ ] Unit tests for text wrapping and caret mapping
- [ ] Optional release signing for store distribution
- [ ] Tablet / landscape layout

Ideas and bug reports are welcome: see [CONTRIBUTING.md](CONTRIBUTING.md).

## License

Source code: [MIT](LICENSE). Bundled typefaces and sounds keep their own terms, listed in
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

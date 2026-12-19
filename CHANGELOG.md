# Changelog

All notable changes to this project are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and versions follow
[Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added
- 5,000 characters per sheet (was 3,000); undo history is now stored as small deltas.
- Large / Small headers (H1 / H2, nestable), with collapse / expand and a header jump bar in reading mode.
- Colour, size and font for any selected text, from one floating selection toolbar.
- Auto-list on Enter (dot, square, numbered, arrow) with a toolbar tray and a Settings toggle.
- Selection handles with word-snapping drag, plus expand-to-sentence / paragraph / next-block buttons.
- 21 new Persian typefaces (IRANYekan X, Kalameh, Tajrid, Meem, Pofak, Bavan, Hamrah, Nimkat, Onvan, Pesteh,
  Gofteh, Shiveh x3, Dabir x3, MyBaby x3, Toodeh); new minimalist launcher icon.
- Database version 5 (`spans`, `headers` columns); backups gain optional `spans` / `headers` keys.
- Professional repository setup: README (English / Persian), license, contributing guide, issue and PR
  templates, security policy, Dependabot, automatic build and release workflow.

## [1.6.2] - 2026-12

### Fixed
- Build error in the checklist view model: functions named like the setters of `title`, `topic` and `color`
  clashed on the JVM; they are now `updateTitle`, `changeTopic` and `changeColor`.

## [1.6.1] - 2026-12

### Fixed
- Build error: `android.net.Uri` was imported twice in the editor screen.

## [1.6] - 2026-12

### Added (inspired by Google Keep, all offline)
- **Home redesign**: card grid or list (toggle), instant search, pinned notes on top, note colours, labels, and
  filters (label, colour, lists, photos).
- **Archive and Trash**: archive old notes; deleted notes stay in the trash for 7 days and can be restored.
- **Multi-select**: long-press a card, then pin, colour, label, archive, copy or delete several notes at once.
- **Checklists**: new note type with check boxes, a "Completed" section, uncheck all / delete completed, indent,
  move up / down, and conversion to and from a text page.
- **Note colours** tint the card and the editor page.
- **Duplicate** a note (with its photo).
- **Export** as PDF and Markdown in addition to text and picture.
- **Local backup and restore** (.zip with notes and photos) from Studio.
- **App lock** with a 4-digit PIN (Studio); locks again after 30 seconds in the background.
- Word counter next to the character counter; links and phone numbers in reading mode are underlined and tappable.
- A page that arrives with long lines (converted from a checklist) is wrapped once on opening.

### Changed
- The cursor is the classic blinking block again (the "=" cursor is gone).
- The share button became a "more" menu with all note actions.

## [1.5] - 2026-12

### Changed
- The machine is now minimal and quieter: one slim rod that fades out at both edges (no end caps or markers),
  a small pill carriage with a single status dot, and a hairline typebar.
- The icon set was redrawn in a softer, modern style: rounder corners, slightly bolder strokes, fewer details.
- Scrolling the page no longer drags the machine along. It stays at its resting line, and only comes to the
  caret's line when you tap there; scrolling sends it back. While it is elsewhere, a thin caret marks your place.

### Removed
- The sound on a new line (the bell sample is gone; a new line now makes the same click as any other key).
- The bell-like vibration pattern on a new line (now one short tick).

## [1.4] - 2026-12

### Added
- Undo / Redo (top bar); quick typing bursts are merged into one step.
- Reading mode: long-press a word to select, drag to stretch, Copy / Select all.
- "Out of paper" notice when text is cut at 3,000 characters.

### Changed
- The machine (rail + carriage) now stands on the caret's own line: tap anywhere and it glides there.
- Cheaper redraws: the cursor blinks twice a second instead of animating every frame; measured lines are cached.
- Accessibility: switches and sliders expose role and value; toolbar buttons are 48dp.

### Removed
- Reading lamp (button, Studio setting and drawing).

### Fixed
- The slider kept using its first callback; it now always uses the latest one.

## [1.3] - 2026-12

### Changed
- Typing section redesigned: round rail with end caps, pill carriage with three dots, T-bar typebar, "=" cursor, arched sheet top.
- Minimal line-icon set drawn from path data; the Material icons library was removed.
- Dialogs, share sheet, toasts, text field, slider and switches are drawn in the app's own paper style.

### Removed
- The red margin triangles on the rail.

## [1.2] - 2026-12

### Added
- Reading mode, scrolling the page, tap-to-place caret, long-press selection, copy / cut / paste.
- Photo size slider.
- Night mode lamp (removed again in 1.4).

### Changed
- The bell sound on a new line was replaced by a soft thunk.

## [1.1] - 2026-12

### Added
- Topics with filtering, keyboard-language-aware first-line hint, draggable photo, PNG export identical to the editor.
- Fixed debug signing key so new builds update over old ones.

### Changed
- App renamed to **Keep Sheets**.

## [1.0] - 2026-12

### Added
- First version: typewriter editor with carriage and typebar, Persian and English text, notes list, Studio settings, text and PNG export.

[Unreleased]: https://github.com/KhodeMeity/KeepSheets/compare/v1.4...HEAD
[1.4]: https://github.com/KhodeMeity/KeepSheets/releases/tag/v1.4.0

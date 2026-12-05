# Changelog

All notable changes to this project are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and versions follow
[Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added
- Professional repository setup: README (English / Persian), license, contributing guide, issue and PR
  templates, security policy, Dependabot, automatic build and release workflow.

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

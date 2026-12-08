# Architecture

Keep Sheets is a single-module Android app (`:app`) written in Kotlin with Jetpack Compose.
There is no dependency injection framework; `BoxApp` (the `Application`) owns the database, the settings store
and the sound / haptic helpers.

## Layers

| Package | Responsibility |
|---|---|
| `data` | `NoteOps` (pin / colour / label / archive / trash / duplicate), `Note` entity, DAO and Room database (migrations are explicit, never destructive); `Settings` in DataStore |
| `ui.editor` | `EditorScreen` (state, IME, gestures wiring), `TypewriterPaper` (edit mode canvas), `ReadingPaper` (read mode), `TypewriterText` (direction + wrapping), `EditorViewModel` (debounced saving) |
| `ui.components` | Drawing of the rail and carriage, the line-icon set, paper-style dialog / sheet / slider / switch / toast |
| `ui.home`, `ui.studio` | Note list with topic filter; appearance settings with live preview |
| `ui.theme` | Colors, fonts, theme provider |
| `util` | Export (text / PNG), `PhotoFrame`, `KeyboardLang`, `EditHistory`, sounds and haptics, paper grain |

## How the editor works

* **Hidden input.** A 1dp transparent `BasicTextField` receives the keyboard (so IME composition, Persian input
  and selection keep working). The paper is a `Canvas` that draws what the text field holds.
* **Hard wrap with caret mapping.** Lines are wrapped with real `\n` characters when they exceed the paper width.
  `wrapAroundEdit` only re-wraps lines touched by the edit and returns where the caret ends up, so editing in the
  middle of a page keeps the caret on the same character.
* **Platen and machine.** While typing, the typing line is fixed and the page rolls under it. After a tap or
  manual scroll, the page is held still (`manual` scroll) and the machine stands on the caret's own line; a
  `follow` animation blends between the two.
* **Gestures.** Three stacked pointer handlers: tap (place caret), drag (move photo or scroll page), and
  long-press-drag (select). The long-press handler is innermost so it wins once triggered.
* **Photo.** Position is stored as a fraction of the text width and a number of text lines, and size as a
  fraction of the text width. `PhotoFrame` is used by the editor, reading mode and PNG export, so all three match.
* **Direction.** Each line gets its own direction from its first strong character; neutral lines follow the
  keyboard language (`KeyboardLang`).

## Data

* `notes` table: text, image path, timestamps, topic, photo x / y / scale. Schema version is in `data/Note.kt`
  with `MIGRATION_*` objects; add a migration whenever a column is added.
* Settings (theme, paper, grain, fonts, sounds, haptics) live in DataStore preferences.

## Build and CI

* Debug builds are signed with `app/debug.keystore` (public key) so they update over each other.
* `.github/workflows/build.yml` builds on every push / PR, uploads the APK as an artifact, refreshes the rolling
  `latest` pre-release on the default branch and attaches the APK to tagged releases.
* `-PappVersionName` / `-PappVersionCode` override the version (CI passes them).

## Notes of different kinds

* `Note.kind` is `"text"` (typewriter page) or `"list"` (checklist). A checklist is stored in the same `text` column
  (`ChecklistFormat`): first line is the title, then `[ ] item` / `[x] item`, two leading spaces = indented.
  This way backup, export, duplicate and search work for both kinds without extra tables.
* Trash is soft: `trashedAt` is set, and `NoteOps.purgeOldTrash()` removes notes older than 7 days when Home opens.
* The PIN lock keeps only a salted SHA-256 hash in DataStore (`AppLock`); it is a convenience lock, not encryption.

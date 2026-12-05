# Contributing to Keep Sheets

Thanks for helping! Small, focused pull requests are easiest to review.

## Getting set up

1. JDK 17 and Android Studio (Ladybug or newer), or just the command line.
2. `./gradlew assembleDebug` builds `app/build/outputs/apk/debug/app-debug.apk`.
3. No Android Studio? Fork the repo and let **GitHub Actions** build it: every push produces an APK artifact.

## Workflow

* Branch from `main`: `feature/short-name` or `fix/short-name`.
* Commit messages: short imperative summary ("Fix caret jump after paste"); a body if the *why* is not obvious.
* Keep user-visible changes in [`CHANGELOG.md`](CHANGELOG.md) under **Unreleased**.
* Open the PR against `main` and fill in the template.

## Code style

* Kotlin official style (`kotlin.code.style=official`), 4 spaces, see `.editorconfig`.
* Compose: small composables, state hoisted to the caller, no business logic in drawing code.
* Persian / RTL is a first-class case. Test any text change with a Persian line, an English line and a mixed line.
* Do not add heavy dependencies (the app deliberately avoids Material icons and stock Material widgets).

## Testing checklist

- Type, paste and undo across a wrapped line (LTR and RTL).
- Tap and long-press to move the caret / select; the machine must land on the tapped line.
- Photo: attach, drag, resize, then export as PNG and compare with the editor.
- Day and night themes, reading mode, rotation.

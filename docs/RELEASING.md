# Releasing

Releases are created from GitHub itself, so this works from a phone.

1. Update `CHANGELOG.md`: move the *Unreleased* entries under a new version heading.
2. On GitHub open **Releases > Draft a new release**.
3. **Choose a tag**: type `v1.5.0` (a new tag, created on publish) and select the default branch as the target.
4. Title it `Keep Sheets 1.5.0`, press **Generate release notes** if you like, then **Publish release**.
5. The *Build & Release* workflow starts by itself, builds the APK with that version and attaches
   `KeepSheets-1.5.0.apk` and its `.sha256` to the release (a few minutes).

Notes

* `versionName` comes from the tag (`v1.5.0` -> `1.5.0`). `versionCode` is `100 + workflow run number`, so it always
  goes up.
* The rolling **Latest build** pre-release is replaced automatically on every push to the default branch.
* Release APKs are signed with the public debug key. For a store release, add your own signing config and keep the
  key out of git.

# Security policy

## Reporting a vulnerability

Please **do not** open a public issue for security problems.
Use GitHub's private reporting: **Security > Report a vulnerability** on this repository.
Describe what you found and how to reproduce it; you will get a reply as soon as possible.

## Data handling

* Notes, photos and settings stay on the device. The app declares no `INTERNET` permission.
* Android Auto Backup may copy app data to the user's own Google account if the user has backup enabled.
* Exported text / PNG files are shared only through the system share sheet, with a temporary read grant.

## Signing keys

`app/debug.keystore` is the standard public Android debug key (password `android`). It exists so debug builds
update over each other. **Never use it to publish to a store** - create your own release key and keep it out of
git (`*.jks` and `keystore.properties` are already ignored).

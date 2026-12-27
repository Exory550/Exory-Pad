# ExoryPad

A private, offline note-taking app for Android.

[![Android CI](https://github.com/Exory550/Exory-Pad/actions/workflows/build.yml/badge.svg)](https://github.com/Exory550/Exory-Pad/actions)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

## Screenshots

<table>
<tr><td align="center"><img src="docs/screenshots/home.png" width="240" alt="Home"><br>Home</td><td align="center"><img src="docs/screenshots/menu.png" width="240" alt="Folders and labels"><br>Folders and labels</td><td align="center"><img src="docs/screenshots/editor.png" width="240" alt="Note actions"><br>Note actions</td></tr>
<tr><td align="center"><img src="docs/screenshots/checklist.png" width="240" alt="Checklist"><br>Checklist</td><td align="center"><img src="docs/screenshots/settings.png" width="240" alt="Settings"><br>Settings</td><td align="center"><img src="docs/screenshots/app-lock.png" width="240" alt="App lock"><br>App lock</td></tr>
</table>

## Features

**Notes**
- Text notes with optional Markdown/HTML rendering
- Checklists, note colors, labels and pinned notes
- Image attachments and audio recordings
- List or grid view, search and sorting

**Organization**
- Archive and Trash
- Reminders that survive a restart

**Privacy**
- No internet permission
- App lock with its own password and optional biometrics
- Optional blocking of screenshots and screen recording
- Location and other metadata removed from attached images

**Your data**
- Export single notes as text files
- Full backup and restore (JSON, including attachments)

**Interface**
- Light and dark themes, font options and right-to-left layout
- English and Indonesian (other languages are partially translated)

Requires Android 5.0 or newer.

> The app lock hides your notes but does not encrypt them, and backup files are not encrypted. A forgotten lock password cannot be recovered.

## Build

```
./gradlew assembleDebug
```

## Privacy

See the [privacy policy](PRIVACY.md).

## Support

If ExoryPad is useful to you, you can support development through [Saweria](https://saweria.co/exory).

## Credits

ExoryPad is a fork of [Notepad](https://github.com/farmerbb/Notepad) by Braden Farmer. Original app logo by Tobaloidee. It is not affiliated with or endorsed by the original author.

## License

Apache License 2.0, see [LICENSE](LICENSE).

# ExoryPad

A private, offline note-taking app for Android.

[![Android CI](https://github.com/Exory550/Exory-Pad/actions/workflows/build.yml/badge.svg)](https://github.com/Exory550/Exory-Pad/actions)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

## Screenshots

<p align="center"><img src="docs/screenshots/overview.png" width="100%" alt="ExoryPad: home, checklist, folders and labels, backup and restore, settings and app lock"></p>

## Download

Get the APK from the [releases page](https://github.com/Exory550/Exory-Pad/releases/latest).

To receive updates with [Obtainium](https://github.com/ImranR98/Obtainium):

1. Open Obtainium and tap **Add App**.
2. Paste `https://github.com/Exory550/Exory-Pad` as the app source URL.
3. Tap **Add**, then **Install**.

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

## Development

Parts of this app were developed with the help of Claude, an AI assistant by Anthropic. Changes are tested by the maintainer on a real device.

## Credits

ExoryPad is a fork of [Notepad](https://github.com/farmerbb/Notepad) by Braden Farmer. Original app logo by Tobaloidee. It is not affiliated with or endorsed by the original author.

## License

Apache License 2.0, see [LICENSE](LICENSE).

## Support the project

If you find this project useful, you can support its development. Thank you!

- [SociaBuzz](https://sociabuzz.com/exory/tribe)
- [Saweria](https://saweria.co/exory)

Donations are voluntary and unlock no extra features.

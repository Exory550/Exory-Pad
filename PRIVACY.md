## ExoryPad Privacy Policy

This is an open source Android app and its entire [source code](https://github.com/Exory550/exory-pad) is available on GitHub under the [Apache 2.0](https://github.com/Exory550/exory-pad/blob/main/LICENSE) license.

**This app does not connect to the internet in any way** - it does not request the internet permission.

Permissions used:
* Microphone - only while you record an audio note.
* Biometrics - optional unlock for the app lock. Only a salted hash of the lock password is stored. The lock hides notes but does not encrypt them.
* Notifications, exact alarms and start on boot - for reminders.

Images and recordings you attach are stored in the app's private storage. Images are re-encoded when added, which removes metadata such as the location of a photo. JSON backups include your attachments and are not encrypted.

This app does allow the Android operating system to backup and restore its data automatically via the Auto Backup service, which involves app data being periodically backed up to your personal Google Drive account.
* For more information, see the [Auto Backup service documentation](https://developer.android.com/guide/topics/data/autobackup) and the [Google Drive Terms of Service](https://www.google.com/drive/terms-of-service/).

In addition, the app allows you to back up your notes onto your device's external storage, which could be accessible by other apps that hold the required permissions for accessing files from external storage.

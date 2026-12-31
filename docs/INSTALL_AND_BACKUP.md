# Installing FarmLedger & Backup/Restore

## Install the Android APK (`dist/FarmLedger.apk`)

1. Copy `FarmLedger.apk` to your phone (USB cable, WhatsApp/Telegram to
   yourself, Bluetooth, or download it from the GitHub release/artifact).
2. Tap the file. Android will ask to allow installation — choose
   **Install anyway / Allow from this source** (this is normal for apps
   outside Google Play; FarmLedger requests **no internet permission** and
   works fully offline).
3. Tap **Install**, then **Open**.
4. Do the 2-minute first setup in **Settings** (farm name, currency,
   opening cash, language EN/SO, optional PIN).

Requirements: Android 8.0 or newer. The APK is a *debug-signed* build
produced by GitHub Actions — perfect for personal use on your own phone.
For a store/release build, sign with your own keystore (see README).

### Also: install the web version on Android

Open the web version (`webapp/`) in Chrome, then **⋮ → Install app /
Add to Home screen**. It works offline afterwards. Note: the **Android APK
is the primary version** (SQLite database, receipt photos, PDF export);
the web version is a companion with identical calculations.

## Backup (Android app)

Your records live in the app's private SQLite database on the phone.
Protect them:

1. **Settings → Export backup file.** The system file picker (My Files)
   opens: choose the folder (e.g. Download or Documents) and tap Save.
   The file is named `FarmLedger_Backup_YYYYMMDD_HHMMSS.farmledger-backup.json`
   and contains your complete database.
2. Keep it somewhere safe: a folder on the phone, Google Drive, email to
   yourself, WhatsApp
   to yourself, USB stick, SD card. **Keep at least one copy off the phone.**

Do this regularly (e.g. monthly) and before changing phones.

## Restore (Android app)

1. Get the backup file onto the phone.
2. **Settings → Restore from backup**: the file picker (My Files) opens —
   browse to the backup file and tap it.
3. FarmLedger validates the file, replaces the database and restarts.
   All records, categories, PIN-independent data (re-set your PIN if the
   backup came from another phone) are restored exactly as exported.

Restoring **replaces** current data with the backup — export a fresh backup
first if you also need today's records.

## Backup (web version)

**Settings → Export backup file** downloads a JSON file with all records
(localStorage on that browser). **Restore from backup** picks that file and
loads it. Browser data can be cleared by the browser, so keep exported
backup files off-device too.

## Updating the app

Install a newer APK over the old one — your database is preserved
(FarmLedger never wipes data on upgrade; schema changes ship with explicit
migrations). No reinstall/uninstall needed.

## PIN lock

Settings → PIN lock. The PIN is stored only as a salted hash on the device
(not in backups). If you forget it on the Android app, reinstalling the app
clears it — but that also removes local data, which is why backups matter.

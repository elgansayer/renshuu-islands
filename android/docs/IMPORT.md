# Moving your progress from the website to the Android app

Your progress on the website stays in that browser. To bring it to the phone, export a backup
file from the website and import it in the app. Importing reads the file only. It never
changes the file or the website.

## 1. Export from the website

1. Open Renshuu Islands in the browser you study in.
2. Open **Settings** and, under **Your data**, tap **Export backup**. The **Download backup**
   button on the progress page does the same thing.
3. The browser saves `Renshuu-Islands-backup.json`. Move it to the phone by any route you
   like, for example a USB cable, a cloud drive or email to yourself. The app reads the file
   through Android's file picker, so it can live in Downloads, Drive or any other storage
   provider.

## 2. Import on the phone

1. In the app, open **More**, then **Backup & restore**.
2. Under **Import a backup**, tap **Choose a file** and pick the `.json` file. The system picker
   gives the app read access to that one file only. No storage permission is requested.
3. The app checks the file before changing anything. It reads at most 24 MiB, rejects anything
   that is not a Renshuu Islands backup, and normalises the content the same way the website
   does. It then shows a preview headed **Check before importing**, with counts of personal
   islands, personal sentences, progress records, known lines, favourites, days of activity,
   finished mock exams, kanji records and vocabulary entries, plus the bookmark it will resume
   from and any warnings.
4. Tap **Import** to commit, or go back to cancel. Cancelling changes nothing.

## What happens on Import

- **Safety backup.** The app first saves a full backup of the current data on the phone, under
  **Safety backups on this phone**. It keeps the latest 10.
- **One atomic write.** All learner data is replaced in one database transaction. If anything
  fails, the transaction rolls back and the previous data stays as it was.
- **Kept from the file:** personal islands and sentences, results and progress, favourites,
  skipped islands, activity, exams, kanji and vocabulary records, and the course bookmark.
  Player choices from the website are kept as they are. A new install defaults to Guided
  bilingual, but an import never overrides the imported choice.
- **Kept on the phone:** the device voice choices for this phone.
- **Unknown fields** that a newer website version may add are kept and written back out when
  you export a website backup again.
- **Repeat imports** of the same file give the same result. Nothing is duplicated.
- **Resume point.** Playback reloads from the imported bookmark. The player opens on the same
  island and sentence the website was on.

## Restoring and exporting

- **Restore** next to a safety backup opens that file in the same **Check before importing**
  preview. Tapping **Import** then puts that state back, after first making a new safety
  backup of the current data.
- **Website backup** writes a website-format file (`Renshuu-Islands-backup.json`) that the
  website's own import accepts.
- **Android backup** writes `Renshuu-Islands-android-backup.json`. It holds the same learner
  data plus the Android-only settings (player and cache choices). API keys for optional online
  voices are never included in any export and never written to logs.

## Reset

**Start again**, then **Reset this app…**, asks you to type RESET. A safety backup is made
first, so a reset can be undone with **Restore**. Reset also removes the saved keys and consent
for optional online voices and AI, and any cached voice recordings. Keys are never in a backup,
so a Restore brings back the learner data and settings but not the keys.

## If the saved data is damaged

If the app cannot read its own saved data, it opens in recovery mode. Editing is blocked, and
**Export the saved data** writes the raw stored data to `Renshuu-Islands-recovery.json` so
nothing is lost. You can then import a backup or restore a safety backup.

## Testing

The import, rollback and idempotency checks use synthetic fixtures built inside the tests. No
real personal backup is needed or used. See `BackupTest` (core unit tests), and `BackupImportTest` (import, idempotency, damaged file,
reset) and `MigrationTest` (instrumented). Results are in `TEST-RESULTS.md`.

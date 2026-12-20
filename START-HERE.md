# Renshuu Islands Android handoff

Extract the ZIP and open this folder in a coding agent with Android SDK access. Paste the following instruction.

> Read Renshuu-Islands-Android-Prompt.md and execute it end to end. Use web/ as the version 8 reference and data/ as the import source. Build in android/. Prioritise reliable screen-off Japanese and English playback. Keep working through the APK build and tests.

This is source and a build specification. There is no APK yet. Open web/dist/index.html for the standalone reference. It uses separate browser storage from the live site.

Before switching devices, open https://renshuu-islands-elgan.elgan-sayer.chatgpt.site in the browser and profile where you study. Use Settings → Export backup or Progress → Download backup. Keep Renshuu-Islands-backup.json private and separate from this bundle. Repeat for other browser profiles if needed. The new app must implement import before you switch. Keep the originals until you check restored progress.

The web/ folder is the tracked source export of version 8, commit fae298609381868676aed0bc3a00c3d05c0952f2. It includes the static Sites project manifest for reference. No deployment is needed. The export excludes Git history, user storage, recordings and personal credentials.

With Node 24, run node extract.mjs here to regenerate the Android-ready JSON. In web/ run node build.mjs and node --test tests/*.mjs. The exported reference rebuilt identically and passed 113 web tests. Native Android testing remains to be done. Run sha256sum -c SHA256SUMS from this folder to verify the original files before making changes.

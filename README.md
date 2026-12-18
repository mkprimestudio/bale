# Bale

**Zip files on your phone, or unpack one — without handing them to a website.**

![Bale](screenshot.png)

Bale bundles files you pick into a `.zip`, and unpacks an existing `.zip` into a folder you pick. Everything happens on the device: no upload, no account, no `INTERNET` permission.

## Who it is for

- You need to send a folder of photos or documents as one file, from the phone.
- Someone sent you a `.zip` and the phone's file manager cannot open it.
- You do not want client files, invoices or family photos passing through a "free online zip tool".

## Install

1. Download `bale-1.0.0.apk` from the [Releases page](../../releases).
2. Open it on the phone and allow installing from that source when Android asks.
3. Install and open.

Requires Android 7.0 (API 24) or newer. Signed APK, so later versions install over this one.

## What it does

**Create a ZIP**
- Pick one or many files with the system picker (multi-select supported).
- Bale deflates them into one archive and asks where to save it (`archive.zip` by default).
- Names inside the archive are sanitised: absolute paths, drive letters and `..` are stripped, and duplicate names get `-2`, `-3` suffixes instead of overwriting.

**Extract a ZIP**
- Pick a `.zip`, and Bale lists every entry with its real uncompressed size (read from the central directory, not guessed).
- Pick a destination folder and Bale writes the files there, recreating the folder structure inside the archive.
- The same zip-slip guard applies: an entry named `../../etc/passwd` is written as `etc/passwd` inside the folder you chose, never outside it.

**Limits, on purpose:** input up to 80 MB (files are held in memory), extraction stops at 200 MB so a zip bomb cannot fill the phone. ZIP64 archives (over 4 GB) are not supported.

## Privacy

- No `INTERNET` permission in the manifest.
- No analytics, no crash reporting, no third-party libraries.
- `android:allowBackup="false"`.
- Files are read through the system picker and written only where you point.

## Not in 1.0.0 (honestly)

- No password/encryption: archives are plain ZIP.
- No ZIP64 (4 GB+) and no split archives.
- No preview of images inside the archive, no selective extraction (it extracts everything).
- No progress bar for very large archives — the screen shows the result when it is done.

## Build it yourself

Requirements: JDK 17, Android SDK with `build-tools;34.0.0` and `platforms;android-34`.

```bash
./build.sh                                                                 # unsigned
KS=/path/to/key.jks ALIAS=alias KS_PASS_FILE=/path/to/password ./build.sh  # signed
```

No Gradle, no AndroidX, no dependency downloads: `aapt2` → `javac` → `d8` → `zipalign` → `apksigner`.

### Tests

The archive logic is plain Java (`src/app/bale/ZipKit.java`), tested on a desktop JVM — 20 checks covering round trips, stored vs deflated, nested folders, empty files, duplicate names, unicode names, zip-slip and path normalisation, mismatched inputs, garbage input and size formatting:

```bash
javac -d out src/app/bale/ZipKit.java tests/ZipKitTest.java
java -cp out ZipKitTest
```

The screen is tested with Robolectric, which starts the real activity and renders it with Android's graphics stack:

```bash
cd uitest && gradle test
```

## What was and was not tested

- **Tested:** 20 JVM checks on archive creation, listing and extraction; Robolectric starts the activity and renders the screen (the screenshot above is that render).
- **Checked statically:** manifest (`app.bale`, versionCode 1, minSdk 24, targetSdk 34, no permissions), launcher activity, signature (v2 + v3 via `apksigner verify`).
- **Not tested:** picking real files and writing into a real folder on a physical device — the build machine has no emulator. Storage-access-framework behaviour varies by file provider, so this is the first thing to try on a phone.

## License

MIT — see [LICENSE](LICENSE).

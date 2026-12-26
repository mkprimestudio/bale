# Bale

Zip files together, or open an archive and see what is inside before you extract it. Everything happens on the phone: the app has no `INTERNET` permission and nothing is uploaded.

**[العربية ↓](#العربية)**

![Bale unzip screen](docs/screenshot-1.png)

## What it does

- **Zip:** pick any number of files, name the archive, and write a deflated ZIP.
- **Unzip:** pick a `.zip`, see every entry with its real size (read from the central directory, not from the stream headers), then extract into a folder you choose.
- Keeps the zip-slip guard: absolute paths, drive letters and `..` are stripped before anything is written, so an archive can never write outside the folder you picked.
- Duplicate names inside an archive get `-2`, `-3` suffixes instead of overwriting each other.
- No `INTERNET` permission, no account, no analytics.

## Install

1. Download `bale-1.1.0.apk` from the [latest release](https://github.com/mkprimestudio/bale/releases/latest).
2. Open it on the phone (Android 7.0 / API 24 or newer) and allow installing from this source when Android asks.
3. Pick files to zip, or a ZIP to open.

The APK is signed with the MK Prime Studio release key, so it installs over the previous version.

## Build from source

```bash
git clone https://github.com/mkprimestudio/bale.git
cd bale
gradle assembleDebug   # Gradle 8.7 + JDK 17
```

Kotlin + Jetpack Compose (Material 3). The ZIP work is plain Java in `app/src/main/java/app/bale/ZipKit.java`, covered by JVM tests (`gradle test`).

## Changelog

See [CHANGELOG.md](CHANGELOG.md).

## License

MIT © Mohamed Kamal

---

## العربية

# Bale — ضغط وفك ملفات ZIP

اضغط ملفات في أرشيف، أو افتح أرشيف وشوف اللي جواه قبل ما تفكّه. كل حاجة بتحصل على الموبايل: التطبيق مالوش صلاحية `INTERNET` ومفيش أي رفع.

**المميزات**

- **ضغط:** اختار أي عدد من الملفات، سمّي الأرشيف، وBale يكتب ZIP مضغوط.
- **فك:** اختار ملف `.zip`، شوف كل عنصر بحجمه الحقيقي (من الـcentral directory مش من الهيدر)، وبعدين فكّه في فولدر تختاره.
- حماية من zip-slip: المسارات المطلقة وحروف الدريڤ و`..` بتتشال قبل أي كتابة، فالأرشيف مستحيل يكتب بره الفولدر اللي اخترته.
- الأسماء المكررة جوه الأرشيف بتاخد لاحقة `-2` و`-3` بدل ما تدوس على بعض.
- مفيش صلاحية إنترنت، ولا حساب، ولا تحليلات.

**التثبيت**

1. نزّل `bale-1.1.0.apk` من [آخر إصدار](https://github.com/mkprimestudio/bale/releases/latest).
2. افتحه على أندرويد 7.0 (API 24) أو أحدث، واسمح بالتثبيت من المصدر.
3. اختار ملفات تضغطها، أو ZIP تفتحه.

**البناء من المصدر:** `gradle assembleDebug` (Gradle 8.7 + JDK 17). شغل الـZIP في `ZipKit.java` ومغطى باختبارات.

**الترخيص:** MIT © محمد كمال

# Changelog

## v1.1.0 — 2026-12-26

- Rebuilt the UI in Jetpack Compose, in the MK Prime Studio family look (paper background, moss green accent).
- Two modes on one screen: zip files together, or open an archive and see what is inside before writing anything.
- The unzip view lists the entries with real sizes from the central directory, then extracts into a folder you pick.
- Extraction keeps the zip-slip guard: absolute paths, drive letters and `..` are stripped before anything is written.
- 6 JVM tests on the ZIP kit; Robolectric renders both modes for the screenshots below.

## v1.0.0 — 2026-12-18

- First release: create a ZIP from files you pick, or extract an archive to a folder. No internet permission.

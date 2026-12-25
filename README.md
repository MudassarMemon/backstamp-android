# Retroactive Photo Timestamper

Standalone, 100% offline Android app for batch-stamping capture date/time, GPS coordinates, and compass heading onto copies of photos. Original gallery files are never modified, overwritten, or deleted.

Target devices: modern flagship phones such as the Samsung Galaxy S26 Ultra.  
`minSdk 26` · `targetSdk 35` · Jetpack Compose · Material 3

## What it does

1. **Photos** — Select one or many gallery photos, or take a new photo in-app. Camera capture records live GPS (`LocationManager`) and compass azimuth (`SensorManager` rotation vector, with accelerometer + magnetometer fallback) at shutter time.
2. **Review & Stamp** — Per-photo live preview with a filmstrip, a missing-EXIF review queue, inline metadata overrides, and the same stamp settings used on Tab 2.
3. **Stamp Settings** — Live sample preview, date/GPS/compass formats, optional timezone, missing-metadata policy, text size, 3×3 placement, and stamp style. Persisted with DataStore Preferences.
4. **Exports** — Completed batches stored locally. Primary actions save stamped copies (same format as the source: JPEG, PNG, or WebP) into `Pictures/Retroactive Photo Timestamper` and share them. **Export PDF** is a secondary photo-sheet option written to `Documents/Retroactive Photo Timestamper`.

## Privacy and storage

- No `INTERNET` or `ACCESS_NETWORK_STATE` permission.
- No ads, accounts, trackers, watermarks, or cloud backends.
- Stamped images are **new copies**. Source photos stay byte-for-byte unchanged.
- Gallery selection uses an in-app MediaStore picker (`READ_MEDIA_IMAGES`, plus `READ_MEDIA_VISUAL_USER_SELECTED` on Android 14+) so photos keep real `content://media/external/images/media/...` URIs. On Android 10+, the app requests `ACCESS_MEDIA_LOCATION` and opens those URIs with `MediaStore.setRequireOriginal()`. System Photo Picker URIs are avoided because they redact GPS. If media access is denied, the app falls back to `ACTION_OPEN_DOCUMENT`.

## Architecture

```
app/src/main/java/com/retroactive/timestamper/
  domain/          Pure metadata, formatting, layout, orientation, missing-field policy
  imaging/         OOM-safe decode, EXIF orientation normalize, Canvas stamp burn-in
  export/          MediaStore copies + offline PdfDocument photo sheets
  data/            DataStore settings, JSON batch index, gallery import
  capture/         Live GPS + compass telemetry and capture EXIF write
  ui/              Compose screens for the 3-tab shell and review/camera flows
```

Key domain types:

- `ExifMetadataParser` — date, offset, GPS, `GPSImgDirection`, orientation
- `GpsFormatter` / `CompassFormatter` / `TimestampFormatter`
- `StampLayoutCalculator` — text size scaled to image resolution
- `MissingMetadataPolicy` — `ASK_MANUAL`, `OMIT_MISSING`, `SKIP_PHOTO`
- `OrientationTransform` — all 8 EXIF orientations, applied **before** the stamp
- `PhotoStampingEngine` — sequential full-resolution processing with a heap-aware downsample guard only when the device would OOM

## Build

Requirements: JDK 17+ and Android SDK 35.

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Debug APK:

```
app/build/outputs/apk/debug/app-debug.apk
```

## Install on a Samsung Galaxy S26 Ultra

Enable Developer options and USB debugging, connect the phone, then:

```bash
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On first launch, grant photo/media-location access so GPS EXIF can be read from gallery files. Camera capture also needs camera and location permission.

## Tests

Unit tests cover:

- EXIF parsing for full, partial, and stripped metadata
- All 8 EXIF orientation transforms
- GPS formatting in all four hemispheres (decimal and DMS)
- Compass cardinal conversion, wraparound, and invalid guards
- Missing-metadata policy and manual overrides
- Stamping engine output, upright orientation, stamp pixels, format preservation, and untouched originals
- PDF photo-sheet generation
- Manifest offline check (no `INTERNET`)

## Caveats

- Very large 50–200 MP photos are kept at full resolution whenever heap allows. If a decode would OOM, the engine downsamples just enough to finish the stamp safely.
- PNG copies keep the visual stamp; EXIF rewrite is best-effort and most reliable on JPEG/WebP.
- PDF export is a secondary share/archive option, not the primary save path.

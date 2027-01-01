# Backstamp

Standalone, 100% offline Android app for batch-stamping capture date/time, location, and compass heading onto copies of photos. Original gallery files are never modified, overwritten, or deleted.

Target devices: modern flagship phones such as the Samsung Galaxy S26 Ultra.  
`minSdk 26` · `targetSdk 35` · Jetpack Compose · Material 3

## What it does

1. **Photos** — Select one or many gallery photos, or take a new photo in-app. Each selected photo has a checkbox so you can leave it in the list without stamping it. Long-press a thumbnail to drag and reorder the batch. Opening **Select Photos** again pre-selects photos already in the batch; unchecking removes them and new picks are appended without duplicates. Camera capture records live GPS (`LocationManager`) and compass azimuth (`SensorManager` rotation vector, with accelerometer + magnetometer fallback) at shutter time. The viewfinder HUD shows live date and time, City, State, Country, coordinates, and compass heading.
2. **Review & Stamp** — Per-photo live preview with a filmstrip. Date, location, and Photo Title edits update the stamp immediately. Photo Details shows City, State, Country above latitude and longitude. **Apply to Batch** copies the active photo's details to every photo in the batch. **Issues Found (N)** filters photos missing an enabled date or location. If every selected photo has the enabled date and location fields, **Stamp N Photos** starts immediately. If any photo is missing an enabled date or location, a **Go Back** / **Continue** popup appears; Continue stamps all selected photos and leaves missing fields off. A top-left Back arrow returns to Photos without losing the selection.
3. **Stamp Settings** — Live sample preview using New York, NY, USA, date format examples, Location Format (decimal, DMS, city, city + state, city + state + country), compass, Batch Title (applies to all images in a batch), text size, 3×3 placement, and stamp style. Persisted with DataStore Preferences.
4. **Exports** — Completed batches stored locally. **View Batch** opens an in-app viewer with every stamped photo (`1 of N`), Share All / Share Photo / Export PDF, and an option to open one photo in the system Gallery. Delete on a batch card removes the whole batch and only the app's stamped copies (and generated PDF), never the original gallery photos. In the Batch Viewer, Delete removes only the stamped photo currently being viewed. Stamped copies keep the source format (JPEG, PNG, or WebP) in `Pictures/Backstamp`. **Export PDF** writes a photo sheet to `Documents/Backstamp`. Batches saved earlier in `Pictures/Retroactive Photo Timestamper` and `Documents/Retroactive Photo Timestamper` stay recognized as app exports. If a MediaStore row still belongs to the previous app ID, delete fails closed with a message and the Exports list stays intact.

## Privacy and storage

- No `INTERNET` or `ACCESS_NETWORK_STATE` permission.
- No ads, accounts, trackers, watermarks, or cloud backends.
- Stamped images are **new copies**. Source photos stay byte-for-byte unchanged.
- Gallery selection uses an in-app MediaStore picker (`READ_MEDIA_IMAGES`, plus `READ_MEDIA_VISUAL_USER_SELECTED` on Android 14+) so photos keep real `content://media/external/images/media/...` URIs. On Android 10+, the app requests `ACCESS_MEDIA_LOCATION` and opens those URIs with `MediaStore.setRequireOriginal()`. System Photo Picker URIs are avoided because they redact GPS. If media access is denied, the app falls back to `ACTION_OPEN_DOCUMENT`.
- City / state / country stamps use a bundled GeoNames dataset and never leave the device. If a coordinate is more than 100 km from the nearest listed city, the stamp falls back to decimal coordinates.

## Offline city data

City lookup uses GeoNames `cities15000`, `admin1CodesASCII`, and `countryInfo`, licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Attribution: GeoNames (https://www.geonames.org). The compact gzipped table ships in `app/src/main/assets/world_cities.bin`.

## Architecture

```
app/src/main/java/com/backstamp/app/
  domain/          Pure metadata, formatting, layout, orientation, missing-field policy, offline city lookup
  imaging/         OOM-safe decode, EXIF orientation normalize, Canvas stamp burn-in
  export/          MediaStore copies + offline PdfDocument photo sheets
  data/            DataStore settings, JSON batch index, gallery import
  capture/         Live GPS + compass telemetry and capture EXIF write
  ui/              Compose screens for the 3-tab shell, review/camera flows, and batch viewer
```

Key domain types:

- `ExifMetadataParser` — date, offset, GPS, `GPSImgDirection`, orientation
- `GpsFormatter` / `LocationFormatter` / `OfflineCityGeocoder` / `CompassFormatter` / `TimestampFormatter`
- `StampLayoutCalculator` — text size scaled to image resolution
- `MissingMetadataPolicy` — stamping always proceeds and omits missing date/location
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

On first launch, grant photo/media-location access so location stored in gallery files can be read. Camera capture also needs camera and location permission.

## Tests

Unit tests cover:

- EXIF parsing for full, partial, and stripped metadata
- All 8 EXIF orientation transforms
- GPS formatting in all four hemispheres (decimal and DMS)
- Offline city lookup, all 5 Location Format outputs, and ocean fallback
- Compass cardinal conversion, wraparound, and invalid guards
- Checkbox selection without deletion, drag reorder, auto-omit stamping, and compass absence never counting as missing info
- Missing-info confirmation trigger and batch deletion, including already-missing exported files
- Single-photo deletion from a batch, including deleting the last photo
- `Issues Found (N)`, New York sample location examples, and City, State, Country display above latitude/longitude
- Apply to Batch copies the active photo's details to every photo
- Gallery picker merge/dedup, drag-and-drop index math, camera HUD formatting, and Batch Title clear
- Date format labels that show human examples with no pattern tokens
- Stamping engine output, upright orientation, stamp pixels, format preservation, and untouched originals
- PDF photo-sheet generation
- Manifest offline check (no `INTERNET`)

## Caveats

- Very large 50–200 MP photos are kept at full resolution whenever heap allows. If a decode would OOM, the engine downsamples just enough to finish the stamp safely.
- PNG copies keep the visual stamp; EXIF rewrite is best-effort and most reliable on JPEG/WebP.
- PDF export is a secondary share/archive option, not the primary save path.
- City names are nearest-city matches from the bundled GeoNames list, not rooftop reverse geocoding.

# Backstamp

Offline Android app that stamps capture date/time, location, and compass heading onto **copies** of photos. Original gallery files are never modified, overwritten, or deleted.

`minSdk 26` · `targetSdk 36` · Jetpack Compose · Material 3 · version 1.0.0

## Privacy

- 100% offline. No `INTERNET` or `ACCESS_NETWORK_STATE` permission.
- No ads, accounts, analytics, or trackers.
- Photos and location EXIF stay on the device.
- Stamped copies go to `Pictures/Backstamp`. PDF sheets go to `Documents/Backstamp`.
- Privacy policy source: `docs/privacy-policy.md` and `docs/privacy-policy.html`.

The system Photo Picker is not used as the primary picker because it strips GPS EXIF. The in-app gallery reader needs photo access and `ACCESS_MEDIA_LOCATION`.

## What it does

1. **Photos** — Select gallery photos or take a new photo. Checkboxes, drag reorder, and selection memory when reopening the picker.
2. **Review & Stamp** — Per-photo preview, date/location/title edits, Apply to Batch, missing-info confirmation.
3. **Stamp Settings** — Live preview, formats, placement, and an About screen with licenses and the privacy policy link.
4. **Exports** — View, share, PDF export, and delete stamped copies only.

Default theme on first launch is **Light**. The sun/moon toggle switches and persists.

## Build

Requirements: JDK 17+ and Android SDK 36.

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew bundleRelease
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`  
Release AAB: `app/build/outputs/bundle/release/app-release.aab`

Release signing reads gitignored `keystore.properties` or `BACKSTAMP_*` environment variables. See `keystore.properties.example` and `docs/play-store/signing-guide.md`. Never commit a keystore or passwords.

## Play Store pack

`docs/play-store/` contains listing copy, data safety answers, permission declaration, screenshot plan, and the first-upload checklist.

## Architecture

```
app/src/main/java/com/backstamp/app/
  domain/          Metadata, formatting, layout, offline city lookup
  imaging/         Decode, orientation, stamp burn-in
  export/          MediaStore copies and PDF sheets
  data/            Settings, batch index, gallery import
  capture/         Live GPS + compass
  ui/              Compose screens
```

City lookup uses GeoNames data licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Attribution: GeoNames (https://www.geonames.org).

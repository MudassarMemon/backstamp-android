# Backstamp

Backstamp adds the date, time, location, and compass heading to photos you've already taken. Pick a batch from your gallery (or shoot new ones), check the details, and Backstamp saves stamped **copies** to your phone. Your originals are never changed, overwritten, or deleted.

It's built for construction crews, inspectors, landlords, and anyone in the field who needs proof of when and where a photo was taken. Everything runs **100% offline**: no account, no ads, no tracking, and no internet permission.

- **Application ID:** `com.backstamp.app`
- **Version:** 1.0.0 (versionCode 1)
- **SDK:** minSdk 26, targetSdk 36

## Features

- **Batch stamping:** Select any number of gallery photos, reorder them with long-press drag, and stamp the whole batch in one go.
- **Reads what's already there:** Backstamp pulls the original capture date and time, GPS coordinates, and compass heading from each photo's metadata, and respects its rotation so stamps never come out sideways.
- **Fix missing info:** Photos missing a date or location are flagged in the filmstrip. Type the details in, pick a date and time, or copy them to every photo with **Apply to Batch**. Anything still missing is left off that photo's stamp after a quick confirmation.
- **Offline city names:** GPS coordinates become a readable place like `Denver, CO, USA` using a built-in world cities dataset. No network lookups.
- **In-app camera:** Take new photos with a live overlay showing date, city, coordinates, and heading, plus flash, front/back switch, tap to focus, and pinch to zoom.
- **Stamp settings:** Live preview, date and location formats, stamp style, text size, a batch title, and nine placement positions. Date, location, and compass can each be turned on or off.
- **Exports:** Every batch appears on the Exports tab. View photos full screen with pinch zoom, share one or all, open them in your gallery, or export the batch as a PDF that opens right away. Long-press to select and delete several batches.
- **Light and dark mode:** Starts in light mode, with a sun/moon toggle in the header.

## Privacy

- No `INTERNET` or `ACCESS_NETWORK_STATE` permission. Nothing leaves your phone.
- No ads, accounts, analytics, or trackers.
- Stamped photos save to `Pictures/Backstamp` and PDFs to `Documents/Backstamp`.
- Full policy: [docs/privacy-policy.md](docs/privacy-policy.md)

Backstamp uses its own gallery picker instead of Android's system Photo Picker, because the system picker strips GPS location from photos. That's why it asks for photo access and permission to read photo locations.

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Photos & metadata:** AndroidX ExifInterface, Bitmap/Canvas stamping with memory-safe downsampling, MediaStore export
- **Camera:** CameraX
- **Local data:** DataStore
- **Build:** Gradle (Kotlin DSL), JDK 17+

## Wireframes

### 1. Photos
The home screen empty, with a batch selected, with photos missing info flagged, and in dark mode.

<p align="center"><img src="docs/wireframes/01-photos.png" width="1000" alt="Photos tab empty state, batch selected, batch with missing info flagged, and dark mode"></p>

### 2. Add Photos
Picking photos from the gallery by album, or taking new ones with the live camera overlay.

<p align="center"><img src="docs/wireframes/02-add-photos.png" width="500" alt="In-app gallery picker and camera capture with live date, location, and compass overlay"></p>

### 3. Review & Stamp
Checking each photo's details, editing the date, time, and location, and confirming before stamping photos with missing info.

<p align="center"><img src="docs/wireframes/03-review-stamp.png" width="1000" alt="Review screen, more details, date picker, time picker, missing info badges, and missing info alert"></p>

### 4. Stamp Settings
Live preview, stamp toggles, text size, placement, and the stamp style and date format pickers, in light and dark mode.

<p align="center"><img src="docs/wireframes/04-stamp-settings-v2.png" width="1000" alt="Stamp settings top, style and placement, stamp style picker, date format picker, and dark mode"></p>

### 5. Exports
The list of stamped batches, selection mode, and delete confirmation.

<p align="center"><img src="docs/wireframes/05-exports.png" width="1000" alt="Exports empty state, batch list, selection mode, delete confirmation, and dark mode"></p>

### 6. Batch Viewer
Viewing a batch, deleting a single photo, sharing, and building a PDF.

<p align="center"><img src="docs/wireframes/06-batch-viewer.png" width="1000" alt="Batch viewer, delete photo dialog, share sheet, and PDF export in progress"></p>

### 7. Output
An original photo next to its stamped copy, and the pages of an exported PDF.

<p align="center"><img src="docs/wireframes/07-output.png" width="1000" alt="Original photo, stamped copy, and exported PDF pages"></p>

## Building

**Prerequisites:** JDK 17+ and the Android SDK (platform 36). Android Studio is optional.

```bash
git clone https://github.com/MudassarMemon/backstamp-android.git
cd backstamp-android
./gradlew testDebugUnitTest assembleDebug assembleRelease bundleRelease
```

- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/`
- Release bundle: `app/build/outputs/bundle/release/app-release.aab`

### Release signing (optional)

Without a keystore, `assembleRelease` and `bundleRelease` produce unsigned outputs. To sign, copy `keystore.properties.example` to `keystore.properties` and fill it in, or set these environment variables:

| Variable | Purpose |
|---|---|
| `BACKSTAMP_STORE_FILE` | Path to the upload keystore |
| `BACKSTAMP_STORE_PASSWORD` | Keystore password |
| `BACKSTAMP_KEY_ALIAS` | Key alias |
| `BACKSTAMP_KEY_PASSWORD` | Key password |

`keystore.properties`, `*.jks`, and `*.keystore` are gitignored. Never commit keystores or passwords. Step-by-step instructions are in [docs/play-store/signing-guide.md](docs/play-store/signing-guide.md).

## Project Structure

```
app/src/main/java/com/backstamp/app/
  domain/    Metadata parsing, formatting, stamp layout, offline city lookup
  imaging/   Decoding, orientation, stamp rendering
  export/    MediaStore copies and PDF export
  data/      Settings, batch index, gallery import
  capture/   Live GPS and compass for the camera
  ui/        Compose screens
```

## Play Store launch

Listing copy, data safety and content rating answers, the photo permission declaration, graphics, and the release checklist are in [docs/play-store/](docs/play-store/release-checklist.md).

## Credits

City names come from [GeoNames](https://www.geonames.org), licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).

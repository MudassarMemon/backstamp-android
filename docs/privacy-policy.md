# Backstamp Privacy Policy

**Effective date:** January 1, 2027  
**App:** Backstamp (Android)  
**Developer:** Mudassar Memon  
**Contact:** [https://github.com/MudassarMemon/backstamp-android/issues](https://github.com/MudassarMemon/backstamp-android/issues)

Backstamp is an offline Android app that writes date, location, and compass heading onto **copies** of photos. This policy describes what the app does with information on the device.

## Summary

- Backstamp is 100% offline.
- The app does not collect, share, sell, or transmit personal data.
- There are no accounts, ads, analytics, crash reporters, or trackers.
- Photos and location EXIF are processed only on the device.
- Original gallery photos are never modified, overwritten, or deleted.
- Stamped copies are saved locally to `Pictures/Backstamp`.
- PDF photo sheets are saved locally to `Documents/Backstamp`.

## Information the app can access

Backstamp asks for permissions only when a feature needs them:

- **Photos / media access** (`READ_MEDIA_IMAGES`, `READ_MEDIA_VISUAL_USER_SELECTED`, and on older Android versions `READ_EXTERNAL_STORAGE`) so you can pick photos to stamp. The in-app gallery reader is used because the system Photo Picker redacts GPS EXIF.
- **Media location** (`ACCESS_MEDIA_LOCATION`) so GPS coordinates stored in a photo can be read on the device.
- **Camera** so you can take a new photo inside the app.
- **Location** (`ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`) so a photo taken in the app can record the capture location on the device.
- **Storage on Android 8–9** (`WRITE_EXTERNAL_STORAGE`, max SDK 28) so stamped copies can be saved to shared Pictures/Documents folders.

The app does **not** request Internet or network-state permission. Opening the privacy policy uses a browser on the device; Backstamp itself does not download or upload data.

## How information is used

Selected photos, EXIF date/GPS, and live camera location/compass readings are used only to draw the stamp and write a new copy. Settings and the local export list stay in app storage on the device.

## Sharing

Backstamp does not share data with the developer or any third party. If you tap Share, Android’s share sheet sends the stamped copy or PDF to an app **you** choose. That transfer is controlled by you and the receiving app.

## Retention and deletion

Exports stay on the device until you delete them in Backstamp or in the system gallery/files app. Uninstalling Backstamp removes app-private settings and the in-app batch index. Files already saved in `Pictures/Backstamp` or `Documents/Backstamp` remain until you delete them.

Older exports may also exist in `Pictures/Retroactive Photo Timestamper` and `Documents/Retroactive Photo Timestamper`.

## Children

Backstamp is not directed at children under 13. It does not knowingly collect personal information from anyone.

## Changes

If this policy changes, the effective date above will be updated.

## Contact

For questions or privacy inquiries about Backstamp, open an issue on GitHub:  
[https://github.com/MudassarMemon/backstamp-android/issues](https://github.com/MudassarMemon/backstamp-android/issues)

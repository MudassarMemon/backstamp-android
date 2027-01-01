# Photo and video permissions declaration

Play requires a declaration when an app requests broad photo access (`READ_MEDIA_IMAGES`) instead of the system Photo Picker alone.

## Core purpose
Backstamp’s core purpose is **batch editing of existing photos**: the user selects gallery photos, the app reads capture date, GPS, and heading from those files, and writes **new stamped copies**. The originals are not modified.

## Why the Photo Picker alone is not enough
The Android Photo Picker returns redacted URIs. Location EXIF is stripped unless the app can open the original media with `ACCESS_MEDIA_LOCATION` and `MediaStore.setRequireOriginal()`. Stamping GPS and place names is a primary feature, so the app uses an in-app MediaStore gallery reader.

`READ_MEDIA_VISUAL_USER_SELECTED` is requested on Android 14+ so the user can grant a subset of photos.

`READ_EXTERNAL_STORAGE` (max SDK 32) and `WRITE_EXTERNAL_STORAGE` (max SDK 28) exist only for older Android versions that do not use the granular media permissions.

## Other permissions
- `ACCESS_MEDIA_LOCATION`: read GPS stored in selected photos, on device only.
- `CAMERA`: optional in-app capture.
- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`: record location for photos taken in the app.
- Camera, GPS, and compass hardware are marked `required=false`.

## Not requested
- `INTERNET`
- `ACCESS_NETWORK_STATE`
- `ACCESS_WIFI_STATE`
- Microphone, contacts, SMS, call log, all-files access (`MANAGE_EXTERNAL_STORAGE`)

## Suggested Play Console text
Backstamp is a photo utility whose main feature is batch-stamping date, location, and compass heading onto copies of the user’s photos. It needs access to photo files and the location stored in those files so the stamp can include GPS and place names. The system Photo Picker removes GPS EXIF, so it cannot support this core feature. Photos are processed on the device. The app does not upload photos or location.

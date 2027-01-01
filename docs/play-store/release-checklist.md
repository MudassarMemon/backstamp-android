# Release checklist

## Done in this repo
- [x] applicationId `com.backstamp.app`, label Backstamp, versionCode 1, versionName 1.0.0
- [x] targetSdk / compileSdk 36 (Play requirement for new apps as of 31 August 2026; API 37 is expected in August 2027)
- [x] Release minify + shrinkResources, debuggable false
- [x] Signing reads gitignored `keystore.properties` or `BACKSTAMP_*` env vars
- [x] No INTERNET / ACCESS_NETWORK_STATE
- [x] Privacy policy markdown + HTML
- [x] In-app About with GeoNames CC BY attribution
- [x] Store listing, data safety, content rating, permission declaration, screenshot plan, signing guide
- [x] 512 icon and 1024×500 feature graphic

## Owner actions
- [ ] Create Play Console account and pay the registration fee
- [x] Privacy policy contact (GitHub Issues) filled in and published at https://github.com/MudassarMemon/backstamp-android/blob/main/docs/privacy-policy.md
- [x] `AppLinks.PRIVACY_POLICY_URL` set to the published policy
- [ ] Choose a license for the repository (none is included; this is an owner decision)
- [ ] Generate the upload keystore locally and keep it offline
- [ ] Create the Play app, complete store listing, content rating, data safety, ads declaration (**No ads**), target audience, and photo permission declaration
- [ ] Upload the signed AAB
- [ ] If the Play account is a **personal account created after 13 November 2023**: run a **closed test with at least 12 testers opted in continuously for 14 days**, then apply for production access (verified against Play Console Help, January 2027)
- [ ] Capture the screenshot plan on a device
- [ ] On-device pass: first-launch light theme, Batch Viewer swipe/zoom, bottom tabs after stamp, PDF open, About privacy link

## Policy notes this pack is written to satisfy
- Play User Data policy: privacy policy URL, accurate data safety form, prominent disclosure of photo/location access
- Photo and Video Permissions policy: declaration that Photo Picker strips GPS
- Target API policy: API 36
- Families / target audience: not directed at children

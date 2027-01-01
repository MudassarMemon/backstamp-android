# First upload walkthrough

1. Host `docs/privacy-policy.html` and put the URL in Play Console and in `AppLinks.PRIVACY_POLICY_URL`.
2. Build a signed bundle: `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`.
3. In Play Console, create the app: name Backstamp, default language, App, Free, declarations.
4. Complete **Dashboard** tasks: privacy policy, ads (No), content rating, target audience, news app (No), COVID (No), data safety, government apps (No), photo/video permission declaration using `permissions-declaration.md`.
5. Store listing: title, short and full description from `listing.md`, icon, feature graphic, phone screenshots.
6. **Release → Testing → Internal testing**: create a release, upload the AAB, enroll in Play App Signing, roll out to internal testers.
7. If required for the account, start **Closed testing** with at least 12 testers and keep them opted in for 14 continuous days.
8. Apply for production access if the closed-test rule applies. Answer the testing questions honestly.
9. After approval, create a Production release with the same or a newer AAB and submit for review.

Keep the upload keystore and passwords off git and off shared chat.

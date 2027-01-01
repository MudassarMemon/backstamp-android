# Upload key signing guide

Do this on the owner’s machine. Do not commit the keystore or passwords.

## 1. Create an upload keystore

```bash
keytool -genkeypair -v \
  -keystore upload-keystore.jks \
  -alias backstamp-upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

Store `upload-keystore.jks` offline (password manager + encrypted backup). Losing the upload key is recoverable if Play App Signing is enabled; losing the app signing key is not, which is why Play should hold that key.

## 2. Local release signing

Copy `keystore.properties.example` to `keystore.properties` (gitignored), add the store and key passwords there, or export:

- `BACKSTAMP_STORE_FILE`
- `BACKSTAMP_STORE_PASSWORD`
- `BACKSTAMP_KEY_ALIAS`
- `BACKSTAMP_KEY_PASSWORD`

Then:

```bash
./gradlew bundleRelease
```

If no keystore is configured, the release AAB is produced unsigned. Play Console still needs a signed upload.

## 3. Play App Signing
On first upload, enroll in **Play App Signing**. Google holds the app signing key. You upload with the upload key from step 1.

## 4. What never goes in git
- `*.jks`, `*.keystore`, `keystore.properties`
- passwords, API keys, service-account JSON

# Publishing checklist

What was done to make PEAK ready for Google Play, in order. Tick each line as it's done.

## 1. A unique application ID
Google Play rejects IDs that start with `com.example`.

- [ ] `app/build.gradle.kts` → `defaultConfig { applicationId = "za.peakhiking.app" }`
      (`namespace` stays `com.example.peak_poe_pt2`, so no Kotlin packages change)
- [ ] Firebase console → Project settings → **Add app** → Android → package `za.peakhiking.app`
- [ ] Download the new `google-services.json` and replace `app/google-services.json`
      (it now lists both package names)
- [ ] Add the **SHA-1** fingerprints (debug *and* upload key, step 2) to the new Firebase app,
      otherwise Google sign-in fails. Get them with: `./gradlew signingReport`
- [ ] If the Maps API key is restricted to the old package, add the new package + SHA-1 in
      Google Cloud Console → APIs & Services → Credentials

## 2. Signing
- [ ] Android Studio → **Build → Generate Signed App Bundle / APK → Android App Bundle**
- [ ] **Create new** keystore, saved *outside* the repo (e.g. `Documents/keys/peak-upload.jks`)
- [ ] Record the keystore password, key alias and key password in a password manager
- [ ] Never commit the `.jks` file (it is ignored by `*.jks` in `.gitignore`)

## 3. Version
- [ ] `versionCode = 1`, `versionName = "1.0.0"` for the first release; raise `versionCode` for every upload

## 4. Release build
- [ ] Build variant **release** → `app-release.aab` (in `app/release/`)
- [ ] Install the release build on a real phone and run through every screen once

## 5. Store listing material (this folder)
- [x] App icon 512 × 512 – `app-icon-512.png`
- [x] Feature graphic 1024 × 500 – `feature-graphic-1024x500.png`
- [x] 4–8 phone screenshots – `screenshots/` (7 screenshots, 800 × 1600)
- [x] Short and full description, release notes – `store-listing.md`
- [x] Privacy policy – `privacy-policy.md`
- [x] Privacy policy published at a public URL (e.g. a public GitHub Gist) and pasted into the listing
- [x] Content rating answers, data safety answers, background location declaration – `store-listing.md`

## 6. Play Console (when a developer account is available)
- [ ] Create app → fill in the store listing from `store-listing.md`
- [ ] Upload `app-release.aab` to **Internal testing** first, then Production
- [ ] Complete App content: privacy policy, app access (test login), ads (none), content rating,
      target audience (18+ / 13+), data safety, background location declaration

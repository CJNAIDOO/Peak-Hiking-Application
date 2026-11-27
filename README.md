# Peak

An offline-friendly hiking companion for South Africa. Find trails on a map, bookmark the ones you like, and track a hike with GPS even with no signal. You get a trip summary, your own hiking stats and a recap with your route and a photo. The app is available in English, isiZulu and isiXhosa.

This repository holds both halves of the app:

- **`peak-android/`**: the Android client (Kotlin)
- **`peak-api/`**: the REST API (Node.js, Express and Firebase), hosted on Render

**Demo video:** [youtu.be/GLt1aZqTnJE](https://youtu.be/GLt1aZqTnJE) · **Live API:** [peak-api-z8rg.onrender.com](https://peak-api-z8rg.onrender.com) · **Changelog:** [RELEASE_NOTES.md](RELEASE_NOTES.md)

> **Origin:** Peak started as a team project for PROG7314 (Programming 3D) at IIE Emeris Waterfall, built by Cameron Naidoo and Saxola Nqaba (team BergBrus). This repository is my copy of the finished app. See [Who built what](#who-built-what).

| | | |
|---|---|---|
| ![Explore trails](playstore/screenshots/01-explore.jpeg) | ![Tracking a hike](playstore/screenshots/02-tracking.jpeg) | ![Trip summary](playstore/screenshots/03-trip-summary.jpeg) |
| Explore trails | Tracking a hike with GPS | Trip summary, saved offline until it syncs |
| ![Profile stats](playstore/screenshots/04-profile.jpeg) | ![Hike recap](playstore/screenshots/05-recap.jpeg) | ![Settings](playstore/screenshots/06-settings.jpeg) |
| Profile stats | Hike recap | Settings: units, theme and language |

## Features

- **Sign in** with email and password, Google, or fingerprint/face unlock. Every route issues the same JWT.
- **Explore trails**: browse, filter and sort trails on Google Maps, and bookmark favourites. Bookmarks are tied to the signed-in user on the server, never to an ID the app sends.
- **GPS tracking**: a foreground service records distance, pace and elevation gain, and keeps going with the screen off.
- **Offline first**: a hike is saved on the phone first and uploads by itself when you're back online, even if the app was closed.
- **Your stats**: total hikes, distance, average pace, elevation, moving time and longest hike.
- **Hike recaps**: your route drawn out, a photo, a rating and notes after every hike, with sharing.
- **Notifications**: push notifications (Firebase Cloud Messaging) plus milestone, recap-reminder and sync notifications, each with its own switch.
- **Three languages**: English, isiZulu and isiXhosa, switched in the app. API errors and notifications are translated too.

## How it works

**API.** The API is layered as `routes → middleware → controllers → models`, backed by Cloud Firestore through the Firebase Admin SDK. Firebase Authentication proves who the user is; after that the API issues its own signed JWT, so the API stays stateless. On every auth route, requests pass rate limiting, then input validation, then password rules, before they reach the database. Every error has the form `{ "error": "<message>", "code": "<STABLE_CODE>" }`; the app translates the code into the user's language.

**Android.** The app is organised by responsibility: `network/` for the API, `data/` for Room, `tracking/` for the GPS service, `sync/` for background uploads, `notifications/`, `recap/` and `stats/`. Screens get their state from ViewModels, which return string resources rather than finished text, so messages always appear in the chosen language.

**Offline sync.** Hikes are written to Room as `PENDING`. A WorkManager job that only runs with a network connection uploads them and marks them `SYNCED`. Each hike has an ID generated on the phone, and the API stores it per user, so a retried upload overwrites instead of creating a duplicate.

```
Track screen ──▶ TrackingService ──▶ Room (PENDING)
                                        │
                     SyncScheduler ─────┤  (when a hike stops and when the app opens)
                                        ▼
               WorkManager: HikeSyncWorker ──(when online)──▶ POST /api/hikes ──▶ Firestore
                                        │
                                        ▼
                               Room (SYNCED) ──▶ profile stats, trip summary
```

**Privacy.** Detailed GPS points and recap photos stay on the phone; only hike summaries are synced. Photos are kept in the app's private storage because Firebase Storage needs the paid Blaze plan.

## Tech stack

| Layer | Technology |
|---|---|
| Android | Kotlin, ViewModels, Room with migrations, WorkManager, foreground service, AndroidX Biometric |
| Maps and location | Google Maps SDK, Fused Location Provider |
| Notifications | Firebase Cloud Messaging, Android notification channels |
| Languages | Android string resources, AndroidX per-app language preferences |
| API | Node.js, Express, hosted on Render |
| Auth | Firebase Authentication, JSON Web Tokens |
| Database | Cloud Firestore (Firebase Admin SDK) |
| Tests and CI | JUnit, Robolectric UI tests, Node's test runner, GitHub Actions |

## Running it yourself

You need Android Studio, JDK 21, Node.js 20 or later, a Firebase project with Authentication and Firestore turned on, and a Google Maps API key.

### API (`peak-api`)

```bash
cd peak-api
npm install
```

Create `peak-api/.env`:

```
PORT=4000
JWT_SECRET=<a long random string>
JWT_EXPIRES_IN=1h
```

Download a service account key from your Firebase project and save it as `peak-api/config/serviceAccountKey.json`. It's git-ignored. Then start the API with `node index.js`.

### Android app (`peak-android/Peak_POE_Pt2`)

1. In your Firebase project, add an Android app with the package name `za.peakhiking.app`. Download `google-services.json` into `peak-android/Peak_POE_Pt2/app/`. It's git-ignored; `google-services.json.example` shows the expected shape.
2. Add your Maps key to `local.properties` in the Android project folder:
   ```
   MAPS_API_KEY=your_key_here
   ```
3. The app talks to the hosted API by default. To use your own API instead, add `API_BASE_URL=http://localhost:4000/` to `local.properties` and run `adb reverse tcp:4000 tcp:4000`.
4. Build and run on a device or emulator with Android 7.0 (API 24) or later.

Google Sign-In also needs your web client ID in `LoginFragment.kt` and your signing certificate's SHA-1 in the Firebase console.

## API reference

| Method | Endpoint | Auth | What it does |
|---|---|---|---|
| POST | `/api/auth/register` | Rate-limited | Register with email and password |
| POST | `/api/auth/login` | Rate-limited | Log in with email and password |
| POST | `/api/auth/google` | Rate-limited | Log in with Google |
| GET | `/api/auth/me` | JWT | Check a token and return the user |
| GET | `/api/trails` | JWT | List trails |
| GET | `/api/trails/bookmarks` | JWT | The user's bookmarked trails |
| POST | `/api/trails/:trailId/bookmark` | JWT | Bookmark or un-bookmark a trail |
| POST | `/api/hikes` | JWT | Save a finished hike (used by offline sync; safe to retry) |
| GET | `/api/hikes` | JWT | The user's hikes, newest first |
| GET | `/api/users/me/stats` | JWT | Stats for the signed-in user only |

Error codes include `INVALID_CREDENTIALS`, `USER_EXISTS`, `PASSWORD_WEAK`, `TOKEN_INVALID`, `RATE_LIMITED`, `INVALID_HIKE` and `SERVER_ERROR`.

## Tests and CI

| Suite | Covers | Command |
|---|---|---|
| Android unit tests | Stats maths, unit and pace formatting, API error mapping, recap and notification rules, and a check that every string is translated into isiZulu and isiXhosa | `./gradlew testDebugUnitTest` |
| Android UI tests (Robolectric) | Login and register validation, profile stats, trip summary, language picker, screens in isiZulu and isiXhosa | included above |
| API unit tests | Stats maths | `cd peak-api && npm test` |

GitHub Actions runs the Android tests, builds a debug APK and runs the API tests on every push and pull request to `main`. No secrets are needed in CI.

## Secrets

These are needed to run the app but are never committed:

- `peak-api/.env`: `PORT`, `JWT_SECRET`, `JWT_EXPIRES_IN`
- `peak-api/config/serviceAccountKey.json`: the Firebase service account (uploaded to Render as a secret file)
- `peak-android/Peak_POE_Pt2/local.properties`: `MAPS_API_KEY`
- `peak-android/Peak_POE_Pt2/app/google-services.json`: the Firebase Android config

## Play Store preparation

[`playstore/`](playstore/) has everything needed to publish: the store listing, data-safety answers, the background-location declaration, a privacy policy, the icon and feature graphic, screenshots and a release checklist. The app was prepared for release but not published.

## Who built what

| | |
|---|---|
| **Cameron Naidoo** | REST API design and build, explore and bookmark trails, Google sign-in, biometric unlock, push and local notifications, hike recaps, the UI redesign, hosting the API on Render, Play Store preparation, API tests in CI |
| **Saxola Nqaba** | Settings (theme and units), GPS route tracking, offline mode with automatic sync, profile stats, isiZulu and isiXhosa support, the hikes and stats endpoints, API error codes, UI tests, release notes |

Font: [Manrope](https://fonts.google.com/specimen/Manrope) (SIL Open Font License). Icons: [Material Symbols](https://fonts.google.com/icons) (Apache 2.0). Licences are in [`licenses/`](licenses/).

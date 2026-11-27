# PEAK — Release Notes

## Version 1.0.0 — Final POE (Part 3)

*November 2026 · Team BergBrus (Cameron J. Naidoo, Saxola Nqaba)*

This release turns the Part 2 prototype into a complete, Play Store–ready app. Everything below is
**new since the prototype** unless marked *improved* or *fixed*.

### At a glance

| Area | New in this version |
|---|---|
| Security | Biometric unlock (fingerprint / face) |
| Offline | Hikes recorded with no signal sync automatically when the phone is back online |
| Notifications | Firebase Cloud Messaging push notifications, plus local milestone, recap and sync notifications |
| Languages | isiZulu and isiXhosa, alongside English, with an in-app language picker |
| Feature 4 | Profile stats: each user's own totals and averages |
| Feature 5 | Hike recaps: route drawing, photo, rating, notes and sharing |
| Design | UI redesign: Manrope font, colour system, light/dark launch screen, new icons |
| Backend | API hosted on Render; new hikes and stats endpoints; translatable error codes |
| Release | Play Store listing, graphics, privacy policy and publishing checklist |
| DevOps | CI runs on every push: Android unit + UI tests, API tests, debug build |

---

### New features

**Biometric authentication** *(new)*
- Unlock PEAK with a fingerprint or face, using the Android Biometric library.
- Turned on in Settings and confirmed with a scan; asked for when the app opens.
- "Use password instead" falls back to the normal login.

**Offline mode with automatic synchronisation** *(new)*
- Every hike is saved on the phone first (Room), so a hike recorded with no signal is never lost.
- Hikes are linked to the logged-in user and marked *pending* until they reach the account.
- A WorkManager job uploads pending hikes as soon as the phone is online, even if the app was
  closed, with retries and backoff if the connection drops mid-upload.
- Uploads are idempotent (each hike has a unique ID), so a retried upload never creates a duplicate.
- The trip summary shows "Saved on your phone…" and switches to "Synced to your account ✓" by itself.
- Moving time now excludes paused periods, so pace is accurate.

**Real-time notifications** *(new)*
- Push notifications through **Firebase Cloud Messaging (FCM)**.
- Local notifications: a milestone at every kilometre (or mile), a "How was your hike?" recap reminder,
  and a message when hikes recorded offline have reached the account.
- Each notification type can be switched on or off in Settings.

**Multi-language support: English, isiZulu and isiXhosa** *(new)*
- Every screen is translated, including error messages, the tracking notification, permission dialogs
  and screen-reader descriptions.
- Language card in Settings: Phone default, English, isiZulu or isiXhosa. Applies immediately, is
  remembered, and works on Android 7 and up.
- Login and registration errors from the API appear in the chosen language.
- isiXhosa checked by a first-language speaker.

**Feature 4: Profile stats** *(new)*
- Hikes, total distance, average pace, average distance, elevation gain, moving time, longest hike
  and last hike date, shown on the Profile screen.
- Each user only ever sees their own stats; the API takes the user from the login token.
- Works offline (calculated from the phone's hikes) and switches to the account's stats when online,
  showing "N hikes waiting to sync" when some haven't uploaded yet.
- Pace is a weighted average (total time ÷ total distance); hikes under 10 m are ignored for pace.

**Feature 5: Hike recaps** *(new)*
- After a hike: the route drawn out, plus a photo, title, star rating and notes.
- Recaps can be shared to other apps, and every hike and recap is listed in My hikes.

**UI redesign** *(improved)*
- Manrope font, a consistent colour system for light and dark themes, a launch screen matching the
  theme, and new navigation and tracking icons.

### API changes (`peak-api/`)

| Change | Details |
|---|---|
| **Hosted on Render** *(new)* | The app talks to the hosted API over HTTPS; no laptop or `adb reverse` needed |
| `POST /api/hikes` *(new)* | Saves a finished hike for the logged-in user; validated and idempotent |
| `GET /api/hikes` *(new)* | The logged-in user's hikes, newest first |
| `GET /api/users/me/stats` *(new)* | Profile stats for the logged-in user only |
| Error codes *(improved)* | Every error now returns `{ error, code }` (e.g. `INVALID_CREDENTIALS`) so the app can translate it |
| Unit tests *(new)* | `npm test` (stats calculations), run in CI |

### Fixes

- **Sign-out sometimes did nothing.** Nested observers in the login screen crashed in the middle of a
  login update and left the login state stuck. Sign-out now always returns to the Welcome screen,
  and the misleading "Could not reach the server" after a successful Google login is gone.
- **Bottom tabs** now always open the tab's main screen (e.g. tapping Profile from Settings returns to Profile).
- A user can no longer resume another account's unfinished hike on a shared phone.

### Testing and DevOps

- GitHub Actions now runs on **every push to any branch** and on pull requests into `main`.
- **Android:** unit tests (stats, formatting, translation completeness, error mapping, recap and
  notification rules) and **Robolectric UI tests** (login and register validation, Profile stats,
  trip summary, Settings language picker, isiZulu/isiXhosa screens), then a debug APK build.
- **API:** `npm test` in a separate job.
- The test report is uploaded with every CI run.

### Play Store preparation

- Store listing, short and full descriptions, content rating and data safety answers, and the
  background-location declaration (`playstore/store-listing.md`).
- App icon (512 × 512), feature graphic (1024 × 500) and phone screenshots.
- Privacy policy (`playstore/privacy-policy.md`), published at a public URL.
- Signed release build and a publishing checklist (`playstore/publishing-checklist.md`).

### Known limitations

- **Blob storage was not used.** Firebase Storage requires the paid Blaze plan, so recap photos are
  kept in the app's private storage on the phone and are not uploaded.
- Detailed GPS route points stay on the phone; only hike summaries are synced.
- isiZulu translations are awaiting a native-speaker review.
- The app is prepared for the Play Store but not published.

---

## Version 0.2 — Prototype (Part 2)

Google Sign-In and email/password login, Explore trails, bookmarks (My Trails), GPS route tracking,
and Settings (units and theme), backed by the first version of the REST API.

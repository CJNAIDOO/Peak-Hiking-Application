# PEAK: Google Play store listing

Everything Google Play asks for when publishing PEAK, ready to paste into the Play Console.
Graphics are in this folder; screenshots are in `screenshots/`.

## App details

| Field | Value |
|---|---|
| App name (max 30) | PEAK: Hiking Tracker |
| Default language | English (United Kingdom) – en-GB |
| App or game | App |
| Free or paid | Free |
| Category | Health & Fitness |
| Tags | Hiking, Fitness tracking, Outdoors, Maps |
| Contact email | naidoocj2019@gmail.com |
| Privacy policy URL | https://gist.github.com/st10057997-Saxola-Nqaba/b0adb6d5a2dc2367b5a18d42c5858ccb |

## Short description (max 80 characters)

> Find trails, track every hike offline, and keep a recap of every summit.

(72 characters)

## Full description (max 4000 characters)

> PEAK is a hiking companion built for South African trails, and it keeps working when the signal doesn't.
>
> **Find your next trail**
> Browse trails near you, filter by difficulty, and sort by distance or popularity. Bookmark the ones you want to do and find them again in My Trails.
>
> **Track every hike, even with no signal**
> Start a hike and PEAK records your route, distance, elevation gain and moving time with GPS. Pause for a rest and the clock stops too. Everything is saved on your phone first, so a hike recorded deep in the mountains is never lost. When you're back in range, PEAK uploads it to your account automatically.
>
> **Real-time notifications**
> Get a notification at every kilometre (or mile) while you walk, a reminder to write up your hike when you finish, and a heads-up when hikes recorded offline have reached your account. Choose exactly which ones you want in Settings.
>
> **Hike recaps**
> After each hike, see the route you walked drawn out, add a photo, a title, a star rating and notes, then share it with friends. All your hikes and recaps live in My hikes.
>
> **Your stats**
> Your profile adds up total distance, elevation, moving time, average pace and your longest hike.
>
> **Made for you**
> - Use PEAK in English, isiZulu or isiXhosa
> - Light, dark or system theme, in metric or imperial units
> - Unlock with your fingerprint or face
> - Sign in with email or Google
>
> PEAK is a student project built for PROG7314 at The Independent Institute of Education (IIE).

## What's new in this version (release notes, max 500)

> First release of PEAK:
> - Trails near you, with filters and bookmarks
> - GPS hike tracking that works offline and syncs later
> - Distance milestone, recap and sync notifications
> - Hike recaps with photo, rating, notes and sharing
> - Profile stats
> - English, isiZulu and isiXhosa
> - Fingerprint and face unlock

## Graphics

| Asset | Requirement | File |
|---|---|---|
| App icon | 512 × 512 PNG | `app-icon-512.png` |
| Feature graphic | 1024 × 500 PNG/JPG | `feature-graphic-1024x500.png` |
| Phone screenshots | 2–8, 16:9 or 9:16, min 320 px | `screenshots/` |

## Content rating questionnaire (IARC)

Category: **Utility, Productivity, Communication or Other**. Answer **No** to violence, sexuality,
language, controlled substances, gambling and user-to-user communication (recaps are shared
through other apps, not inside PEAK). Expected rating: **Everyone / 3+**.

## Data safety form

| Question | Answer |
|---|---|
| Does the app collect or share user data? | Yes, collects. Does not share with third parties. |
| Is data encrypted in transit? | Yes (HTTPS to the API and Firebase) – see note below |
| Can users request deletion? | Yes, by emailing the contact address |
| **Location** – precise location | Collected. Used for app functionality: showing trails near you. Not shared. Route points recorded during a hike stay on the phone. |
| **Personal info** – name, email address | Collected. Used for account management. Not shared. |
| **Fitness info** – hikes (distance, elevation, time) | Collected. Used for app functionality (stats, sync). Not shared. |
| **Photos** | Not collected: recap photos are copied into the app's private storage and never uploaded. |
| **Device or other IDs** – Firebase Cloud Messaging token | Collected. Used only to send the user's PEAK push notifications. Not shared. |
| **App activity, financial info, messages, contacts** | Not collected |

Note: the release build calls the API hosted on Render over HTTPS, so the "encrypted in transit"
answer is true. (Only local development builds use `127.0.0.1:4000`.)

## Permissions declarations

**Background location (`ACCESS_BACKGROUND_LOCATION`)** – Play requires a declaration and a short
video. Use case: *Fitness tracking*. Declaration text:

> PEAK records the route of a hike the user has started, including while the screen is off or
> another app is open, so distance, elevation and pace are complete. Tracking only runs between
> the user tapping Start and Stop, and a persistent "Recording your hike" notification is shown
> the whole time. Location is not used in the background at any other time.

Video: record the phone tapping **Start**, the permission explanation, turning the screen off,
the ongoing notification, and **Stop**.

**Foreground service type `location`** – Declare *Location: user-initiated activity tracking*.

## App access (for Google's reviewers)

All features need an account. Provide a test login:

> Email: `reviewer@peak-demo.app` · Password: *(create a test account and put it here)*

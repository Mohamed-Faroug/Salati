# Salati · صلاتي

[صلاتي](https://mohamed-faroug.github.io/Salati/) · [English site](https://mohamed-faroug.github.io/Salati/en.html) · [Android preview and media kit](https://github.com/Mohamed-Faroug/Salati/releases/tag/v1.3-preview)


<img src="app/src/main/res/drawable-nodpi/mascot.webp" alt="Salati secretary bird" width="120" align="right">

**An offline Android prayer tracker in Arabic and English.** Track five daily prayers, check upcoming times, and review consistency through calendar heatmaps and charts. No account is required.

صلاتي تطبيق أندرويد لتسجيل الصلوات الخمس ومتابعة مواقيتها وانتظامك اليومي دون الحاجة إلى حساب أو اتصال بالإنترنت.

Built by Mohamed Faroug with Kotlin, Jetpack Compose, Material 3, Hilt, Room and DataStore.

## Build

Native Android prayer journal. Open this folder in Android Studio with JDK 17, Android SDK 37.1, build tools 37.0.0 and a configured Android SDK path. The wrapper downloads dependencies on the first build.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
.\gradlew.bat installDebug
```

The debug APK is in `app/build/outputs/apk/debug/`. Release signing keys are deliberately excluded. Minimum API 26, target API 37.

## How it works

- Choose a built-in city with its own time zone, or request a single foreground location fix through Google Play Services. GPS uses the device time zone. Refresh the fix after travelling. No account or synchronization service is used.
- PrayerTimes from Batoul Apps Adhan computes the schedule offline. Check the calculation method and Asr setting against your local mosque. The Hijri date follows the ICU Umm al-Qura calendar at civil midnight. Local moon sightings can differ.
- Room owns configuration, schedules and records. DataStore owns language and appearance. A unique day/prayer key and fixed point value keep edits score-neutral. The day is the local Gregorian epoch day. Scheduled and completion times are stored as UTC milliseconds. Edits preserve timestamps. Unrecorded historical times use the current configuration.
- Streaks count consecutive five-prayer days. An incomplete today is still open. Calendar weeks start Monday. Percentages include every day of the selected calendar period through today, including days before the first entry. Ties for most consistent prayer show every leader.
- AlarmManager schedules a rolling window. WorkManager refreshes it every 12 hours. Reboot, clock and zone changes and returning to the app trigger rescheduling. Android can defer alarms or block sound. Enable notifications and, where available, exact alarms. Reopen after a force stop or revocation of exact alarm access.
- Choose a local Adhan recording in Settings. Android notification channels control playback and can truncate long recordings. The audio file and URI grants are excluded from backups.
- Save CSV or JSON through Android's document picker. These files are plain text. Store them privately. Restore replaces local records and configuration after validation and confirmation. The database replacement is transactional. Appearance preferences are restored separately. Derived schedules and summaries are rebuilt.
- The database schema is exported in app/schemas. Migration 1 to 2 adds and backfills daily totals. No destructive migration fallback is configured.

## Source map

| Responsibility | Kotlin files |
| --- | --- |
| Models, scheduling and streak rules | Domain, PrayerTimes, ReminderPlan, Metrics |
| Database, preferences and data portability | Storage, Transfer |
| AlarmManager and WorkManager | Reminders |
| Navigation and state | MainActivity, SalatiModel |
| Typography and shared components | Theme, Components, Brand |
| Screens | Onboarding, Dashboard, PrayerEditor, History, Statistics, Preferences |

## Build variants

Run `./gradlew testDebugUnitTest lintDebug assemblePreview` on macOS or Linux. Use `.\gradlew.bat` on Windows. The preview uses R8 and resource shrinking with a local debug certificate. Its APK is in `app/build/outputs/apk/preview/`. A different machine normally has a different debug certificate. An update requires the original signing key. The release variant is unsigned and ready for private signing.

## Arabic type

Public builds use Noto Naskh Arabic and Amiri with OFL notices under `app/src/main/assets`. If you have a license from [Thmanyah](https://font.thmanyah.com/), put the unmodified Sans Regular and Serif Display Bold files in `app/private-res/font/` as `arabic_body.otf` and `arabic_title.otf`. Gradle switches to this pair when both are present. Keep these local files out of Git.


English text uses Android's system sans-serif. The app includes no recorded Adhan.

## Before distribution

Use a private release signing configuration. Verify real-device alarms across Doze, time changes and reboot, document-provider round trips, GPS denial, high latitudes, TalkBack, large text, and platform-specific sound behavior. Compare local prayer times against your preferred authority.


## Privacy

The app requests foreground location only when you choose GPS. The manifest has no Internet permission. Profile links open external apps on request. The feedback draft includes the app version. It does not include your prayer history. The developer profile and public contact links are in Brand.kt.

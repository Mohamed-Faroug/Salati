# Salati 1.3 review

## Changes

| Area | Finding and correction |
| --- | --- |
| Reminders | The 9 PM reminder depended on a Fajr row. It now runs once per scheduled day even when the Fajr time is missing. Alarm access is checked once per refresh with an inexact fallback. |
| Persistence | Unchanged prayer schedules no longer trigger a full rewrite on resume. CSV and JSON read configuration and entries from one Room transaction. Restore validates the location object, reminder offsets, record count and unique prayer keys before replacement. |
| Performance | Calendar percentages use indexed daily groups for short ranges. The clock stops while the activity is in the background. |
| App size | The preview and release builds run R8 and resource shrinking. Enum names used by Room and backup files are kept stable. WebP assets replace large PNGs. |
| Interface | Material 3 cards, accessible radio groups, larger controls, expandable settings, Arabic typography and RTL navigation. The chart opens near the selected period. |
| Maintenance | Calendar statistics, reminders, prayer calculations, onboarding, editing, and typography are separated. The public build uses open-license fonts. |

## Checks before a store release

1. Upgrade an existing installation with the matching signing key. Verify history, points, notification settings and custom audio. Test a backup and restore on a disposable profile before relying on the backup.
2. Exercise notification denial, exact alarm revocation, reboot, Doze, DST and travel. Verify times against local guidance, especially at high latitudes. Days with no available schedule cannot generate reminder events.
3. Check Arabic and English in both themes at large text sizes. Use TalkBack on a small phone, particularly on the dense year grid.
4. Test a malformed JSON file and a document provider with interrupted access. Restore changes the database and appearance in separate steps. A failure between those steps can leave the old appearance after records have changed.
5. Keep release keys outside version control. Retain the R8 mapping privately for each distributed version.

The JVM tests cover domain rules. They do not establish visual correctness, Room migration behavior on an Android device or notification delivery.

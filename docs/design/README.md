# Calendar Notifier screen gallery

Open [the gallery](index.html) and use the selector or arrow keys. The [screenshots folder](screens/) contains 33 screens at 780 × 1648 pixels. These are linked design studies using sample data. Each screen stands alone.

Create and edit events, reminders and recurrences in the regular calendar app. Calendar Notifier controls how those reminders appear and repeat.

## Walkthroughs

- **No reminder** — [Agenda](index.html#1) → [Event](index.html#7). The entry stays visible without interrupting the user.
- **Ringing alert** — [Full screen](index.html#8) → [Snooze](index.html#9) → [Custom time](index.html#31) → [Snoozed list](index.html#6).
- **Alert scope** — [Active alerts](index.html#5) → [Silence](index.html#26), [Dismiss](index.html#27) or [Complete occurrence](index.html#10).
- **Inheritance** — [Calendars](index.html#11) → [Profile](index.html#12) → [Reset](index.html#33).
- **Restore** — [Settings export](index.html#24) → [Confirmation](index.html#25). Calendar events stay unchanged.

## OpenSpec coverage

| Capability | Controls and visible outcomes | Screen numbers |
| --- | --- | --- |
| [Agenda](../../openspec/specs/event-agenda/spec.md) | Viewing windows, calendar filtering and entries without alarms | 1–3, 6, 7, 29, 30 |
| [Alert actions](../../openspec/specs/alert-actions/spec.md) | Snooze, individual actions, completion, empty state | 4–10, 21, 26, 27, 31 |
| [Calendar policies](../../openspec/specs/calendar-policies/spec.md) | Profiles, eligibility, muted calendars and all-day timing | 3, 4, 7, 11–15, 30, 33 |
| [Scheduling](../../openspec/specs/reminder-scheduling/spec.md) | Scheduling triggers, cadence, end policies, consolidation, retained alerts | 5, 14, 26, 28 |
| [Presentation](../../openspec/specs/alert-presentation/spec.md) | Outputs, speech, limits, quiet hours, grouping and full-screen eligibility | 8, 16–21, 32 |
| [Automation](../../openspec/specs/calendar-automation/spec.md) | Permissions, calendar changes, active event rules and airplane mode | 22, 23, 28 |
| [Backup](../../openspec/specs/settings-backup/spec.md) | Settings export and restore confirmation | 24, 25 |

Manrope and Lucide are embedded in the gallery with their license notices.

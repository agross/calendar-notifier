# Calendar Notifier screen gallery

Open [the offline gallery](index.html) and use the selector or arrow keys. The [screenshots folder](screens/) includes the same 36 screens at 780 × 1648 pixels.

These are linked design studies with sample data. Selected actions jump to example outcomes. Settings, permissions, notifications and file operations are illustrative. Each screen stands alone, so settings can differ between examples.

## Walkthroughs

- **No reminder** — 01 → 07. The entry stays visible without interrupting the user.
- **Ringing alert** — 08 → 09 → 34 → 06. Snooze until a specific minute.
- **Alert scope** — 05 → 28 for silence, 05 → 29 for dismissal, or 05 → 10 for occurrence completion.
- **Inheritance** — 13 → 14 → 36. Inspect a calendar override and reconnect it to defaults.
- **Restore** — 26 → 27 → 31. Compare the confirmation with and without local entries.

## OpenSpec coverage

The table maps requirements to their controls or visible outcomes. Background timing, event identity and system broadcasts remain implementation rules. Screen 30 is an optional troubleshooting view proposed to make those rules easier to understand.

| Capability | Requirement | Screens |
| --- | --- | --- |
| [Alert actions](../../openspec/specs/alert-actions/spec.md) | Snoozing | [09](index.html#9), [06](index.html#6), [34](index.html#34) |
| [Alert actions](../../openspec/specs/alert-actions/spec.md) | Individual controls | [05](index.html#5), [08](index.html#8), [23](index.html#23), [28](index.html#28) |
| [Alert actions](../../openspec/specs/alert-actions/spec.md) | Occurrence completion | [04](index.html#4), [10](index.html#10) |
| [Alert actions](../../openspec/specs/alert-actions/spec.md) | Empty alert view | [29](index.html#29) |
| [Alert presentation](../../openspec/specs/alert-presentation/spec.md) | Alert output | [18](index.html#18) |
| [Alert presentation](../../openspec/specs/alert-presentation/spec.md) | Repeat limit | [18](index.html#18), [35](index.html#35) |
| [Alert presentation](../../openspec/specs/alert-presentation/spec.md) | Spoken reminders | [19](index.html#19) |
| [Alert presentation](../../openspec/specs/alert-presentation/spec.md) | Quiet period configuration | [20](index.html#20), [21](index.html#21) |
| [Alert presentation](../../openspec/specs/alert-presentation/spec.md) | Notification grouping | [22](index.html#22), [23](index.html#23) |
| [Alert presentation](../../openspec/specs/alert-presentation/spec.md) | Full-screen eligibility | [08](index.html#8), [22](index.html#22) |
| [Calendar automation](../../openspec/specs/calendar-automation/spec.md) | Permission selection | [24](index.html#24) |
| [Calendar automation](../../openspec/specs/calendar-automation/spec.md) | Calendar changes | [30](index.html#30) |
| [Calendar automation](../../openspec/specs/calendar-automation/spec.md) | Active event rules | [25](index.html#25) |
| [Calendar automation](../../openspec/specs/calendar-automation/spec.md) | Airplane mode ownership | [25](index.html#25) |
| [Calendar policies](../../openspec/specs/calendar-policies/spec.md) | Local profiles | [13](index.html#13), [14](index.html#14), [36](index.html#36) |
| [Calendar policies](../../openspec/specs/calendar-policies/spec.md) | Calendar eligibility | [03](index.html#3), [13](index.html#13), [33](index.html#33) |
| [Calendar policies](../../openspec/specs/calendar-policies/spec.md) | Reminder eligibility | [04](index.html#4), [07](index.html#7), [17](index.html#17) |
| [Calendar policies](../../openspec/specs/calendar-policies/spec.md) | All-day handling | [17](index.html#17) |
| [Event agenda](../../openspec/specs/event-agenda/spec.md) | Viewing windows | [01](index.html#1), [02](index.html#2), [06](index.html#6), [32](index.html#32) |
| [Event agenda](../../openspec/specs/event-agenda/spec.md) | Calendar filtering | [03](index.html#3), [33](index.html#33) |
| [Event agenda](../../openspec/specs/event-agenda/spec.md) | Events without alarms | [01](index.html#1), [02](index.html#2), [07](index.html#7) |
| [Local events](../../openspec/specs/local-events/spec.md) | One-time reminders | [11](index.html#11) |
| [Local events](../../openspec/specs/local-events/spec.md) | Recurring events | [12](index.html#12) |
| [Local events](../../openspec/specs/local-events/spec.md) | Missing entry | [30](index.html#30) |
| [Reminder scheduling](../../openspec/specs/reminder-scheduling/spec.md) | Scheduling triggers | [30](index.html#30) |
| [Reminder scheduling](../../openspec/specs/reminder-scheduling/spec.md) | Repeat cadence | [16](index.html#16), [30](index.html#30) |
| [Reminder scheduling](../../openspec/specs/reminder-scheduling/spec.md) | End conditions | [16](index.html#16) |
| [Reminder scheduling](../../openspec/specs/reminder-scheduling/spec.md) | Similar alerts | [16](index.html#16) |
| [Reminder scheduling](../../openspec/specs/reminder-scheduling/spec.md) | Retained alerts | [05](index.html#5), [28](index.html#28) |
| [Settings backup](../../openspec/specs/settings-backup/spec.md) | Backup scope | [26](index.html#26) |
| [Settings backup](../../openspec/specs/settings-backup/spec.md) | Restore confirmation | [27](index.html#27), [31](index.html#31) |

Manrope and Lucide are embedded in the gallery with their license notices.

# OpenSpec and TLA+ coverage

Each row identifies one requirement in the current `openspec/specs` tree. Proposed changes enter the map when their specs become current. References name the TLC configuration and the invariant or temporal property it checks. Each reference covers only the behavior described in the last column. Exclusion means outside the formal model, even when other tests cover the feature.

Run `python3 docs/tla/coverage.py` after adding or renaming requirements or changing a model configuration. Review the scope manually when editing scenarios under an existing heading.

| Spec | Requirement | Property | Scope or reason for exclusion |
| --- | --- | --- | --- |
| app-updates | Automatic and manual checks | Excluded | Android jobs and HTTP concurrency are independent of reminder scheduling |
| app-updates | Daily update notification | Excluded | Android update notifications are independent of reminder scheduling and delivery |
| app-updates | Release comparison and download | Excluded | GitHub metadata validation and presentation outside reminder models |
| app-updates | User-controlled in-app download | Excluded | User-driven HTTP transfer and cancellation outside reminder models |
| app-updates | APK verification | Excluded | APK integrity and Android signing identity outside reminder models |
| app-updates | Android installation confirmation | Excluded | Installation settings visibility, Android permissions and user consent are outside reminder models |
| app-updates | Recovery from failed checks | Excluded | HTTP caching, timeouts and rate limits outside reminder models |
| alert-actions | Snoozing | ReminderLifecycle.RespectsDeadline | No early delivery after snooze. Picker and preset validation excluded. |
| alert-actions | Configurable alert actions | Excluded | Editor, order and availability of buttons |
| alert-actions | Alert action colors and layout | Excluded | Visual presentation |
| alert-actions | Per-action button width | Excluded | Measurement and layout |
| alert-actions | Preview alert actions | Excluded | Preview UI |
| alert-actions | Individual controls | ConcurrentActions.NoLostUpdate | Queued dismissal and snooze. Audio and navigation excluded. |
| alert-actions | Occurrence completion | Occurrences.LocalCompletion ReminderLifecycle.UndoExact | Scope and snapshot restoration for current records |
| alert-actions | Empty alert view | Excluded | Empty screen navigation |
| alert-presentation | Full-screen event title wrapping | Excluded | Text alignment and locale-specific hyphenation are Android layout behavior |
| alert-presentation | System appearance | Excluded | Android theme |
| alert-presentation | Alert output | Excluded | Delivery markers do not model physical output |
| alert-presentation | Vibration and LED preview | Excluded | Hardware preview |
| alert-presentation | Speech preview | Excluded | Speech engine |
| alert-presentation | Ringtone volume and preview | Excluded | Audio settings |
| alert-presentation | Repeat limit | Excluded | Audible repeat count is abstracted away |
| alert-presentation | Spoken reminders | Excluded | Speech content and playback |
| alert-presentation | Quiet period configuration | Excluded | Quiet hours UI and policy |
| alert-presentation | Notification grouping | Excluded | Android notification groups |
| alert-presentation | Full-screen eligibility | Excluded | Platform permissions and screen state |
| calendar-automation | Permission selection | Excluded | Permission negotiation |
| calendar-automation | Calendar changes | CalendarChanges.Reconciled CalendarChanges.NewIdentity | Reconciliation after a scan. Observer registration excluded. |
| calendar-automation | Active event rules | Wakeups.NoOversleep | Rule boundary wake times only |
| calendar-automation | Airplane mode ownership | Excluded | Device settings |
| calendar-policies | Local profiles | Excluded | Profile storage and selection |
| calendar-policies | Calendar eligibility | Excluded | Provider filtering precedes the model |
| calendar-policies | Reminder eligibility | CalendarChanges.Reconciled | Removed and changed targets after provider filtering |
| calendar-policies | All-day handling | Excluded | Local all-day target conversion |
| event-agenda | Calendar source sections | Excluded | Agenda grouping |
| event-agenda | Calendar colors | Excluded | Agenda rendering |
| event-agenda | Viewing windows | Excluded | Calendar query range |
| event-agenda | Calendar filtering | Excluded | Agenda filters |
| event-agenda | Events without alarms | Excluded | Agenda visibility |
| reminder-scheduling | Scheduling triggers | Excluded | Broadcast dispatch and Android lifecycle registration |
| reminder-scheduling | Repeat cadence | ClockChanges.NoReplay Wakeups.NoOversleep | Late and repeated samples, rollback and call deferral. Sub-minute rounding excluded. |
| reminder-scheduling | End conditions | ReminderProgress.Expires Wakeups.NoOversleep CalendarChanges.Reconciled | Expiry, wake boundaries and deletion. Explicit start exception excluded. |
| reminder-scheduling | Similar alerts | Occurrences.Combination | Same series with combination on and off. Different sources excluded. |
| reminder-scheduling | Retained alerts | ReminderLifecycle.RespectsDeadline | No early repeat. Kotlin replay also checks retained state. |
| settings-backup | Backup scope | Excluded | User exports differ from process snapshots |
| settings-backup | Restore confirmation | Excluded | Import UI |

# Reminder lifecycle

[ReminderLifecycle.tla](ReminderLifecycle.tla) models the scheduling decisions in [Model.kt](../../app/src/main/java/de/agross/calendar/Model.kt). See the [glossary](../../GLOSSARY.md) for the distinction between an occurrence and an alert.

## Run the model

Download [tla2tools.jar from TLA+ 1.7.4](https://github.com/tlaplus/tlaplus/releases/download/v1.7.4/tla2tools.jar). From this directory, run the following with Java and the path to the downloaded jar.

```sh
java --class-path /path/to/tla2tools.jar tlc2.TLC ReminderLifecycle
```

TLC reads [ReminderLifecycle.cfg](ReminderLifecycle.cfg) and explores all enabled choices. Expect 7,680 distinct states and no errors.

## Read a trace

One occurrence has reminders at minutes 2 and 3. Time advances independently of scans, so a scan can be late. The calendar can remove or restore either reminder between steps. `checked` records the last scan minute.

1. At minute 2, `Scan(FALSE)` fires the first alert. Its next repeat is due at minute 3.
2. `Complete` moves all active alerts to `saved`. A scan at minute 3 advances `checked` while the occurrence remains completed.
3. `Undo` restores the first alert with its original repeat deadline. It is already due. Undo itself fires nothing.
4. A new scan at minute 3 can deliver both alerts. If the calendar removed the first reminder, only the second fires. During a call, the scan defers due alerts by one minute.

`fired` describes the last step’s deliveries, including silent deliveries. The model checks that completion suppresses delivery, dismissal sticks, undo restores the exact snapshot, and delivery respects the calendar, end time and previous deadline. Try replacing `prior(k)` in the `ready` test with `New(k)`. TLC should find an early repeat at the same minute.

## Bounds and assumptions

The model starts after a successful scan at minute 1 and runs through minute 6. Repeats occur every minute through minute 5. Snooze can choose any future minute through minute 5. Combining is off. Each scan samples whether a call blocks delivery. User actions operate on stored alerts, independently of UI availability.

The model omits Android alarm delivery, persistence failures, legacy snapshots, repeat counts, sound limits, the start-time exception and dismissal expiry. The base model checks safety only. Time and scans may stall indefinitely. The Kotlin implementation needs separate tests.

## Liveness

[ReminderProgress.tla](ReminderProgress.tla) extends the same transitions with process stops and restarts. A stop preserves scheduler data and clears the last output. The calendar and clock can change while stopped. The run ends after the first scan past expiry.

Use [TLA+ 1.8.0](https://github.com/tlaplus/tlaplus/releases/download/v1.8.0/tla2tools.jar) with the command above. Replace `ReminderLifecycle` with `ReminderProgress` for the first run. For the second run, insert `-config TimelyDelivery.cfg` before `ReminderProgress`.

- [ReminderProgress.cfg](ReminderProgress.cfg) checks 27,005 distinct states. Weak fairness makes the clock advance and a stopped process restart. Strong fairness makes an overdue scan run if it keeps becoming possible across restarts. `Recovers` checks eventual restart, `CatchesUp` checks that the scan reaches or passes every elapsed minute, and `Expires` checks eventual removal of active alerts after expiry.
- [TimelyDelivery.cfg](TimelyDelivery.cfg) checks 14,420 distinct states. It additionally requires a first scan at minute 5 with no blocking call before time advances. Earlier scans can be late, missed or blocked. This is a sufficient environment assumption. Android may provide weaker guarantees.

`Pending` covers discoverable reminders and active alerts due by minute 5, including snoozes and repeats, before that minute’s first scan. `owed` tracks each obligation until delivery, dismissal, completion or calendar removal. Expiry itself cannot cancel an obligation. `Delivers` requires the outstanding set to eventually stay empty. `NoMiss` also checks it is already empty when the clock crosses the deadline.

To reproduce a counterexample, add `Delivers` to the properties in a copy of the first configuration. The clock can reach minute 6 before the next scan. The scan catches up and expires both reminders without delivering either. Fairness alone puts no upper bound on the delay.

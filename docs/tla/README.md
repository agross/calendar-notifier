# Reminder lifecycle

[ReminderLifecycle.tla](ReminderLifecycle.tla) models the scheduling decisions in [Model.kt](../../app/src/main/java/de/agross/calendar/Model.kt). See the [glossary](../../GLOSSARY.md) for the distinction between an occurrence and an alert.

## Run the model

Download [tla2tools.jar from TLA+ 1.7.4](https://github.com/tlaplus/tlaplus/releases/download/v1.7.4/tla2tools.jar). From this directory, run the following with Java and the path to the downloaded jar.

```sh
java --class-path /path/to/tla2tools.jar tlc2.TLC ReminderLifecycle
```

TLC reads [ReminderLifecycle.cfg](ReminderLifecycle.cfg) and explores all enabled choices. Expect 7,680 distinct states and no errors.

## Check Kotlin conformance

Run `./gradlew testDebugUnitTest --tests '*ReminderTransitionsTest'` from the repository root. The full unit suite includes this test. Gradle downloads the TLA+ 1.8.0 jar once into its user cache. [Upstream replaces the jar at the same URL](https://github.com/tlaplus/tlaplus/issues/1380#issuecomment-4320313201), so fresh downloads can differ. For an offline first run, set `TLA2TOOLS_JAR` to the absolute path of that release jar.

[The exporter](ReminderTransitions.tla) overrides `RecordStep` only during replay fixture generation. TLC prints one row per enabled `Next` action before deduplication. This includes self-loops, both call inputs and every legal snooze target. The output goes to `app/build/generated/tla/transitions.txt`. Gradle regenerates it when the model, exporter or configuration changes.

[ReminderTransitionsTest](../../app/src/test/java/de/agross/calendar/ReminderTransitionsTest.kt) checks 71,378 distinct inputs across 7,680 source states against TLC’s generated count. It rejects duplicate inputs and missing source states. When changing the bounds, review the two-key encoding and update the expected counts after inspecting the new graph.

Each row starts from a fresh logical state. The test calls Kotlin scheduling, completion, undo, dismissal and snooze code. The adapter supplies the clock and calendar. Dismiss, silence and snooze use the same command function as `Notifier`. It compares stored alerts, saved snapshots, completion, dismissal, scan time and fired keys. List order, repeat count, wake time and event metadata lie outside this abstraction. Each source state also passes through JSON serialization. This checks the data needed for restart. Android process management, UI dispatch and fairness remain outside the JVM test.

## Validation in CI

Run these checks from the repository root with the Android SDK and Java configured.

```sh
./gradlew testDebugUnitTest checkReminderModels
python3 docs/tla/check_replay.py
python3 docs/tla/proofs.py
python3 docs/tla/coverage.py
python3 docs/tla/mutations.py
```

The first command runs all replay tests and checks both progress configurations plus the original lifecycle. CI verifies the JUnit results so a skipped or removed replay cannot silently pass. The [coverage map](coverage.md) ties current OpenSpec requirements to checked properties or explicit exclusions. Its checker validates headings and references, not the meaning of scenario text.

The lifecycle has two additional traversals. One follows TLC edges from the initial state, branching from the first shortest path to each abstract state. It preserves Kotlin repeat counts and metadata through the production serializer and loader. The other generates actions from Kotlin state and requires every projected transition to exist in TLC. Both explore every bounded input from one concrete representative per abstract state. They do not enumerate all histories or out-of-model commands.

The mutation script copies build inputs into a temporary directory, runs a clean baseline and introduces six defects individually. A mutation must cause an assertion failure in its designated test. Missing reports, stale source anchors, compilation failures and surviving mutations fail the check. The original checkout stays untouched.

[ClockChanges](ClockChanges.tla) adds 208 transitions from 26 states for a fixed-time reminder. Replay samples both Berlin daylight-saving transitions, including backward jumps and missed alarms. A separate test changes the device time zone between snooze and a delayed wakeup. These tests do not cover all-day civil-time conversions.

## Machine-checked proofs

`python3 docs/tla/proofs.py` runs TLAPS in a temporary directory with strict checking and no cached proofs. It downloads the [rolling TLAPM build](https://github.com/tlaplus/tlapm/releases/tag/1.6.0-pre) on Apple Silicon and Linux (x86-64 or ARM64). Set `TLAPM` to a local executable to run offline or on another platform.

`Occurrences.tla` instantiates `OccurrenceCore.tla` with four keys and two occurrences. TLC checks that the instrumented replay satisfies the core specification. TLAPS checks the same actions without fixing those bounds. The Kotlin replay remains the implementation check.

`DismissalProof.tla` proves that dismissal records the key, ignored keys remain ignored, and no ignored key can be stored in a live or saved alert or fired. The core models retained records only. Expiry and storage failures are outside this theorem.

`IsolationProof.tla` proves that completion and undo flip exactly the selected occurrence's completion status and exchange its live and saved alerts. Other occurrences keep their status and alert visibility. Both actions preserve snoozes and dismissals and fire nothing. The proof also checks that only a toggle can change completion status. This scope matters because a later scan can intentionally combine reminders across occurrences, as demonstrated by the separate `OccurrenceIsolation.cfg` diagnostic.

## Recurring occurrences

[Occurrences](Occurrences.tla) checks two occurrences of one series with reminders at minutes 2 and 4, and 3 and 5. Both combination settings are initial states. The JVM suite replays 27,258 transitions from 6,176 states. Repeats fall beyond minute 6. Snoozes wait until minute 5 and do not compete while waiting. Completion saves only the selected occurrence’s alerts.

The settings describe combination across occurrences. To see the consequence, run TLC on `Occurrences` with [OccurrenceIsolation.cfg](OccurrenceIsolation.cfg). This diagnostic intentionally fails. A first scan at minute 3 fires reminder 3 and records reminder 2 as dismissed, even though they belong to different occurrences. With combination off both fire. The passing suite checks the current policy and keeps this alternative requirement separate.

## Additional bounded checks

Run `./gradlew testDebugUnitTest` for all replay tests. Each model covers its own state space. The suite does not explore every combination of failures across models.

| Model | States | Transitions | Scope |
| --- | ---: | ---: | --- |
| [CalendarChanges](CalendarChanges.tla) | 324 | 1,936 | Deletion, restoration, changing the reminder offset and moving the event while keeping the reminder time |
| [Wakeups](Wakeups.tla) | 1,440 | 1,440 | 720 scheduling inputs and their stable results, including repeat alignment, calls, snoozes, stop policies, rules and fallback. Button expiry is excluded. |
| [Persistence](Persistence.tla) | 14 | 33 | Crash before or after a whole-snapshot write, failed writes, publication and restart at the original reminder minute |
| [ConcurrentActions](ConcurrentActions.tla) | 320 | 577 | Four senders each submit once. Refresh, snooze A, dismiss A and dismiss B can arrive in any order, including during another command. |

The persistence model assumes each write either succeeds atomically or leaves the previous snapshot intact. A crash before commit can lose a pending dismissal. After commit, recovery must preserve it even if publication never happened. The JVM test simulates the disk with a JSON string.

The concurrency model assumes the single worker in [Notifier](../../app/src/main/java/de/agross/calendar/Notifier.kt) processes commands in queue order. It checks that a stale snooze cannot revive a dismissal and that unrelated edits survive. Weak fairness requires the worker to make progress whenever work remains. The test simulates the queue and calls Kotlin state operations at a fixed minute. It does not exercise Android threads, alarms or storage. TLC can print an edge more than once during temporal checking. Replay checks that repeated inputs have identical results and counts unique edges against TLC’s generated total.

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

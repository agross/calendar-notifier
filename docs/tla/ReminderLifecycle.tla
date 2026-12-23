----------------------- MODULE ReminderLifecycle -----------------------
EXTENDS Naturals

\* One occurrence, two reminder keys identified by their original minutes.
\* Time starts after an initial successful scan. Combining is disabled.
Keys == {2, 3}
EndMinute == 5
Minutes == 1..(EndMinute + 1)
VARIABLES now, checked, calendar, completed, active, saved, dismissed, fired
vars == <<now, checked, calendar, completed, active, saved, dismissed, fired>>

\* Partial functions represent State.alerts and State.completedAlerts.
Empty == [k \in {} |-> k]
New(k) == [due |-> k, delayed |-> FALSE, silent |-> FALSE]
Init ==
    /\ now = 1 /\ checked = 1 /\ calendar = Keys
    /\ completed = FALSE /\ active = Empty /\ saved = Empty
    /\ dismissed = {} /\ fired = {}

\* A scan samples the call state. The interval is one minute, so even a
\* late delivery schedules just one repeat for the following minute.
Scan(inCall) ==
    LET found == calendar \cap (checked..now)
        candidates == IF completed THEN {} ELSE
            ((DOMAIN active \cap calendar) \cup (found \ dismissed))
        keep == IF now > EndMinute THEN {} ELSE candidates
        prior(k) == IF k \in DOMAIN active THEN active[k] ELSE New(k)
        ready == {k \in keep : prior(k).due <= now}
        update(k) == IF k \notin ready THEN prior(k) ELSE
            [prior(k) EXCEPT !.due = now + 1,
                             !.delayed = IF inCall THEN @ ELSE FALSE]
    IN  /\ active' = [k \in keep |-> update(k)]
        /\ fired' = IF inCall THEN {} ELSE ready
        /\ dismissed' = dismissed \cup (candidates \ keep)
        /\ checked' = now
        /\ UNCHANGED <<now, calendar, completed, saved>>

Complete ==
    /\ ~completed /\ completed' = TRUE /\ saved' = active /\ active' = Empty
    /\ UNCHANGED <<now, checked, calendar, dismissed>>

\* Undo restores the snapshot. Only Scan can deliver a restored alert.
Undo ==
    /\ completed /\ completed' = FALSE /\ active' = saved /\ saved' = Empty
    /\ UNCHANGED <<now, checked, calendar, dismissed>>

\* Overridden only by the transition exporter. Keep labels out of the state.
RecordStep(op, key, arg, before, after) == TRUE
Emit(op, key, arg) == RecordStep(op, key, arg, vars, vars')

EditAlert(k) ==
    /\ UNCHANGED <<now, checked, calendar, completed, saved>>
    /\ \/ /\ active' = [j \in DOMAIN active \ {k} |-> active[j]]
          /\ dismissed' = dismissed \cup {k}
          /\ Emit("dismiss", k, 0)
       \/ /\ dismissed' = dismissed
          /\ \/ /\ active' = [active EXCEPT ![k].silent = TRUE]
                /\ Emit("silence", k, 0)
             \/ \E t \in (now + 1)..EndMinute :
                   /\ active' = [active EXCEPT ![k].due = t, ![k].delayed = TRUE]
                   /\ Emit("snooze", k, t)

Environment ==
    /\ UNCHANGED <<checked, completed, active, saved, dismissed>>
    /\ \/ /\ now <= EndMinute /\ now' = now + 1 /\ UNCHANGED calendar
       \/ /\ calendar' \in SUBSET Keys /\ UNCHANGED now

Next ==
    \/ \E call \in BOOLEAN : Scan(call) /\ Emit("scan", 0, IF call THEN 1 ELSE 0)
    \/ /\ fired' = {}
       /\ \/ Complete /\ Emit("complete", 0, 0)
          \/ Undo /\ Emit("undo", 0, 0)
          \/ Environment /\ Emit(IF now' = now THEN "calendar" ELSE "tick", 0, calendar')
          \/ \E k \in DOMAIN active : EditAlert(k)

Spec == Init /\ [][Next]_vars

ValidAlerts(a) ==
    /\ DOMAIN a \subseteq Keys
    /\ \A k \in DOMAIN a :
        a[k] \in [due : Minutes, delayed : BOOLEAN, silent : BOOLEAN]
TypeOK ==
    /\ now \in Minutes /\ checked \in 1..now /\ completed \in BOOLEAN
    /\ calendar \subseteq Keys /\ dismissed \subseteq Keys /\ fired \subseteq Keys
    /\ ValidAlerts(active) /\ ValidAlerts(saved)
CompletionScope == IF completed THEN active = Empty /\ fired = {} ELSE saved = Empty
DismissalSticks == dismissed \cap (DOMAIN active \cup DOMAIN saved \cup fired) = {}
DeliveryValid ==
    /\ fired \subseteq (calendar \cap DOMAIN active)
    /\ \A k \in fired : k <= now /\ now <= EndMinute /\ ~active[k].delayed
    /\ \A k \in fired : active[k].due > now

\* Check transitions too. A scan must respect the pre-scan deadline, even
\* when the original reminder is rediscovered at the inclusive scan boundary.
RespectsDeadline == [][\A k \in fired' \cap DOMAIN active : active[k].due <= now]_vars
UndoExact == [][(completed /\ ~completed') => active' = saved]_vars
=============================================================================

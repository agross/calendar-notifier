----------------------- MODULE OccurrenceCore -----------------------
EXTENDS Naturals
CONSTANTS Keys, Owners, Owner(_), Horizon, SnoozeUntil
VARIABLES combine, now, checked, done, alerts, delayed, ignored, fired
vars == <<combine, now, checked, done, alerts, delayed, ignored, fired>>

\* alerts includes the snapshots retained for completed owners.
Live == {k \in alerts : Owner(k) \notin done}
Init == /\ combine \in BOOLEAN /\ now = 1 /\ checked = 1
        /\ done = {} /\ alerts = {} /\ delayed = {} /\ ignored = {} /\ fired = {}
Found == {k \in (Keys \cap (checked..now)) \ ignored : Owner(k) \notin done}
Waiting == IF now < SnoozeUntil THEN Live \cap delayed ELSE {}
Candidates == (Live \cup Found) \ Waiting
Winners == IF combine THEN {k \in Candidates : \A j \in Candidates : j <= k}
           ELSE Candidates
Losers == Candidates \ Winners
Scan == /\ checked' = now /\ UNCHANGED <<combine, now, done>>
        /\ alerts' = (alerts \ Live) \cup Waiting \cup Winners
        /\ ignored' = ignored \cup Losers
        /\ delayed' = delayed \ (Live \ Waiting)
        /\ fired' = Winners \cap ((Found \ alerts) \cup delayed)

Edit == fired' = {} /\ UNCHANGED <<combine, checked>>
Tick == /\ Edit /\ now < Horizon /\ now' = now + 1
        /\ UNCHANGED <<done, alerts, delayed, ignored>>
Toggle(o) == /\ Edit /\ UNCHANGED <<now, alerts, delayed, ignored>>
             /\ done' = IF o \in done THEN done \ {o} ELSE done \cup {o}
Dismiss(k) == /\ Edit /\ UNCHANGED <<now, done>>
              /\ alerts' = alerts \ {k} /\ ignored' = ignored \cup {k}
              /\ delayed' = delayed \ {k}
Snooze(k) == /\ Edit /\ UNCHANGED <<now, done, alerts, ignored>>
             /\ now < SnoozeUntil /\ delayed' = delayed \cup {k}
Next == \/ Scan \/ Tick
        \/ \E o \in Owners : Toggle(o)
        \/ \E k \in Live : Dismiss(k) \/ Snooze(k)
Spec == Init /\ [][Next]_vars

\* No pruning in this model. The guarantee lasts while dismissal records are retained.
Excluded == ignored \cap (alerts \cup fired) = {}
Preserved == [][ignored \subseteq ignored']_vars

Saved == alerts \ Live
Changed(o) == (o \in done) # (o \in done')
Isolated(o) ==
    /\ UNCHANGED <<alerts, delayed, ignored>>
    /\ fired' = {}
    /\ \A j \in Owners \ {o} : ~Changed(j)
    /\ \A k \in alerts :
        IF Owner(k) = o
        THEN /\ (k \in Live') = (k \in Saved)
             /\ (k \in Saved') = (k \in Live)
        ELSE /\ (k \in Live') = (k \in Live)
             /\ (k \in Saved') = (k \in Saved)
LocalCompletion == [][\A o \in Owners : Changed(o) => Isolated(o)]_vars
=======================================================================

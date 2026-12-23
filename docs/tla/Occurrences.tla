------------------------- MODULE Occurrences -------------------------
EXTENDS Naturals, TLC, Sequences

\* Two occurrences of one series. Keys are distinct original minutes.
Keys == 2..5
Owners == {1, 2}
Owner(k) == IF k \in {2, 4} THEN 1 ELSE 2
VARIABLES combine, now, checked, done, alerts, delayed, ignored, fired
vars == <<combine, now, checked, done, alerts, delayed, ignored, fired>>
\* Completed owners retain their alerts as snapshots until undo.
Live == {k \in alerts : Owner(k) \notin done}
Init == /\ combine \in BOOLEAN /\ now = 1 /\ checked = 1
        /\ done = {} /\ alerts = {} /\ delayed = {} /\ ignored = {} /\ fired = {}
Found == {k \in (Keys \cap (checked..now)) \ ignored : Owner(k) \notin done}
Waiting == IF now < 5 THEN Live \cap delayed ELSE {}
Candidates == (Live \cup Found) \ Waiting
Winners == IF combine THEN {k \in Candidates : \A j \in Candidates : j <= k}
           ELSE Candidates
Losers == Candidates \ Winners
Scan == /\ checked' = now /\ UNCHANGED <<combine, now, done>>
        /\ alerts' = (alerts \ Live) \cup Waiting \cup Winners
        /\ ignored' = ignored \cup Losers
        /\ delayed' = delayed \ (Live \ Waiting)
        /\ fired' = Winners \cap ((Found \ alerts) \cup delayed)

\* The first repeat is beyond the horizon. All snoozes expire at minute 5.
Bit(b) == IF b THEN 1 ELSE 0
Mask(s) == Bit(2 \in s) + 2*Bit(3 \in s) + 4*Bit(4 \in s) + 8*Bit(5 \in s)
Row == <<Bit(combine), now, checked, Bit(1 \in done) + 2*Bit(2 \in done),
         Mask(alerts), Mask(delayed), Mask(ignored), Mask(fired)>>
Emit(op, key) == PrintT("STEP|" \o op \o "|" \o ToString(key) \o "|" \o ToString(Row) \o "|" \o ToString(Row'))
Next ==
    \/ Scan /\ Emit("scan", 0)
    \/ /\ fired' = {} /\ UNCHANGED <<combine, checked>>
       /\ \/ /\ now < 6 /\ now' = now + 1 /\ UNCHANGED <<done, alerts, delayed, ignored>>
             /\ Emit("tick", 0)
          \/ \E o \in Owners :
                /\ UNCHANGED <<now, alerts, delayed, ignored>>
                /\ done' = IF o \in done THEN done \ {o} ELSE done \cup {o}
                /\ Emit(IF o \in done THEN "undo" ELSE "complete", o)
          \/ \E k \in Live :
                /\ UNCHANGED <<now, done>>
                /\ \/ /\ alerts' = alerts \ {k} /\ ignored' = ignored \cup {k}
                      /\ delayed' = delayed \ {k} /\ Emit("dismiss", k)
                   \/ /\ now < 5 /\ delayed' = delayed \cup {k}
                      /\ UNCHANGED <<alerts, ignored>> /\ Emit("snooze", k)
Spec == Init /\ [][Next]_vars
Valid == /\ delayed \subseteq alerts /\ alerts \cap ignored = {} /\ fired \subseteq Live
         /\ alerts \cup ignored \subseteq Keys /\ done \subseteq Owners
LocalCompletion == [][\A o \in Owners : (o \in done) # (o \in done') =>
    /\ UNCHANGED <<alerts, delayed, ignored>>
    /\ \A j \in Owners \ {o} : (j \in done) = (j \in done')]_vars
Combination == [][Scan =>
    /\ Waiting \subseteq Live'
    /\ \A k \in Candidates : (k \in ignored') =
        (combine /\ \E j \in Candidates : j > k)
    /\ \A k \in Live' \ Waiting : \A j \in Live' \ Waiting : ~combine \/ k = j]_vars
\* Diagnostic hypothesis. The current series-wide policy violates it.
OccurrenceIsolation == [][Scan => \A k \in Losers :
    \E j \in Winners : Owner(j) = Owner(k)]_vars
=======================================================================

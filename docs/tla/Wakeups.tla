-------------------------- MODULE Wakeups --------------------------
EXTENDS Naturals, TLC, Sequences

\* Independent scheduling passes. Stop 0/1/2 = manual/start/end.
\* Mode 0/1/2/3 = fresh, repeating, snoozed, completed.
VARIABLES now, mode, stop, extra, rules, call, wake
inputs == <<now, mode, stop, extra, rules, call>>
vars == <<inputs, wake>>
Init == /\ now \in 1..8 /\ mode \in 0..3 /\ stop \in 0..2
        /\ extra \in 0..1 /\ rules \in 0..1 /\ call \in 0..1 /\ wake = 0
        /\ (mode \in {1, 2} => now >= 2)
Minute == 60000
Targets == IF mode = 3 THEN {} ELSE IF extra = 1 THEN {2, 4} ELSE {2}
Cutoff == CASE stop = 1 -> 5*Minute [] stop = 2 -> 7*Minute+1 [] OTHER -> 0
Live == {k \in Targets : k <= now /\ (stop = 0 \/ now*Minute < Cutoff)}
Due(k) == IF k = 2 /\ mode \in {1, 2} THEN 6 ELSE k
NextDue(k) == CASE Due(k) > now -> Due(k)
                [] call = 1 -> now + 1
                [] OTHER -> CHOOSE t \in (now+1)..(now+4) : (t-Due(k)) % 4 = 0
Deadlines == {(now+360)*Minute} \cup {k*Minute : k \in Targets}
             \cup {NextDue(k)*Minute : k \in Live}
             \cup (IF Live # {} THEN {Cutoff} ELSE {})
             \cup (IF rules = 1 THEN {5*Minute, 7*Minute} ELSE {})
Future == {t \in Deadlines : t > now*Minute}
Row == <<now, mode, stop, extra, rules, call, wake>>
Next == /\ UNCHANGED inputs
        /\ wake' = CHOOSE t \in Future : \A other \in Future : t <= other
        /\ PrintT("STEP|scan|0|" \o ToString(Row) \o "|" \o ToString(Row'))
Spec == Init /\ [][Next]_vars
NoOversleep == wake = 0 \/ (wake > now*Minute /\ \A t \in Future : wake <= t)
====================================================================

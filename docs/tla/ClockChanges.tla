----------------------- MODULE ClockChanges -----------------------
EXTENDS Naturals, TLC, Sequences

\* Every sample can move backwards, repeat, or skip multiple alarms.
\* One fixed instant at minute 3 with a two-minute repeat interval.
VARIABLES checked, due, fired, wake
vars == <<checked, due, fired, wake>>
Init == checked = 1 /\ due = 3 /\ fired = 0 /\ wake = 3
Next == \E t \in 1..8 :
    /\ checked' = t
    /\ fired' = IF t >= due THEN 1 ELSE 0
    /\ due' = IF t < due THEN due ELSE IF t < 5 THEN 5 ELSE IF t < 7 THEN 7 ELSE 9
    /\ wake' = IF t < 3 THEN 3 ELSE due'
    /\ PrintT("STEP|sample|" \o ToString(t) \o "|" \o ToString(vars) \o "|" \o ToString(vars'))
Spec == Init /\ [][Next]_vars
FutureWake == checked < wake /\ wake <= due
NoReplay == [][due' >= due /\ (fired' = 1 => checked' >= due /\ due' > due)]_vars
====================================================================

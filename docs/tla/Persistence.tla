------------------------- MODULE Persistence -------------------------
EXTENDS Naturals, TLC, Sequences

\* One alert at its original minute. Zero denotes no in-memory state.
Active == 1
Snoozed == 2
Dismissed == 3
VARIABLES live, draft, disk, committed
vars == <<live, draft, disk, committed>>
Init == live = Active /\ draft = 0 /\ disk = Active /\ committed = 0
Emit(op, arg) == PrintT("STEP|" \o op \o "|" \o ToString(arg) \o "|" \o ToString(vars) \o "|" \o ToString(vars'))
Next ==
    \/ /\ live # 0 /\ draft = 0 /\ live # Dismissed
       /\ draft' \in {Snoozed, Dismissed} /\ UNCHANGED <<live, disk, committed>>
       /\ Emit("prepare", draft')
    \/ /\ draft # 0 /\ committed = 0 /\ UNCHANGED <<live, draft>>
       /\ disk' = draft /\ committed' = 1 /\ Emit("commit", 0)
    \/ /\ draft # 0 /\ committed = 0 /\ UNCHANGED <<live, disk, committed>>
       /\ draft' = 0 /\ Emit("failedWrite", 0)
    \/ /\ committed = 1 /\ live' = draft /\ disk' = disk
       /\ draft' = 0 /\ committed' = 0 /\ Emit("publish", 0)
    \/ /\ live # 0 /\ live' = 0 /\ draft' = 0 /\ committed' = 0
       /\ disk' = disk /\ Emit("crash", 0)
    \/ /\ live = 0 /\ live' = disk /\ UNCHANGED <<draft, disk, committed>>
       /\ Emit("reload", 0)
    \/ /\ live # 0 /\ draft = 0 /\ UNCHANGED vars /\ Emit("refresh", 0)
Spec == Init /\ [][Next]_vars
Durable == [][disk = Dismissed => disk' = Dismissed]_vars
Consistent == IF committed = 1 THEN draft = disk ELSE live = 0 \/ live = disk
Recovery == [][live = 0 /\ live' # 0 => live' = disk]_vars
=======================================================================

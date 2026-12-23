---------------------- MODULE CalendarChanges ----------------------
EXTENDS Naturals, TLC, Sequences

\* One provider row. 0 deletes it, 1 restores the original, 2 changes
\* its offset, 3 moves the event while retaining the original alert time.
Target(v) == IF v = 2 THEN 3 ELSE 2
VARIABLES now, checked, version, active, dismissed, fired
vars == <<now, checked, version, active, dismissed, fired>>
Init == /\ now = 1 /\ checked = 1 /\ version = 1
        /\ active = 0 /\ dismissed = {} /\ fired = 0
Bit(i) == IF i \in dismissed THEN 2^(i-1) ELSE 0
Row == <<now, checked, version, active, Bit(1)+Bit(2)+Bit(3), fired>>
Emit(op, arg) == PrintT("STEP|" \o op \o "|" \o ToString(arg) \o "|" \o ToString(Row) \o "|" \o ToString(Row'))
Due == version # 0 /\ version \notin dismissed /\ Target(version) \in checked..now
Scan == /\ UNCHANGED <<now, version, dismissed>> /\ checked' = now
        /\ active' = IF Due \/ active = version THEN version ELSE 0
        /\ fired' = IF Due /\ active # version THEN version ELSE 0
Next ==
    \/ Scan /\ Emit("scan", 0)
    \/ /\ fired' = 0 /\ checked' = checked
       /\ \/ /\ now < 4 /\ now' = now + 1 /\ UNCHANGED <<active, version, dismissed>>
             /\ Emit("tick", 0)
          \/ \E v \in 0..3 : UNCHANGED <<now, active, dismissed>> /\ version' = v /\ Emit("edit", v)
          \/ /\ active # 0 /\ active' = 0 /\ dismissed' = dismissed \cup {active}
             /\ UNCHANGED <<now, version>> /\ Emit("dismiss", active)
Spec == Init /\ [][Next]_vars
Valid == active \notin dismissed /\ (fired = 0 \/ fired = active)
Reconciled == [][Scan => (active' = 0 \/ active' = version)]_vars
NewIdentity == [][Scan /\ Due /\ active # version => fired' = version]_vars
====================================================================

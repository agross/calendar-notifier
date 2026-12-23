---------------------- MODULE ConcurrentActions ----------------------
EXTENDS Naturals, TLC, Sequences

\* Concurrent senders submit once each. The single worker takes a fresh
\* snapshot when it starts a command. Enqueues can race with completion.
Refresh == 1
SnoozeA == 2
DismissA == 3
DismissB == 4
Commands == 1..4
VARIABLES sent, queue, worker, a, b
vars == <<sent, queue, worker, a, b>>
\* Alert states: 0 active, 1 snoozed, 2 dismissed.
Init == sent = {} /\ queue = <<>> /\ worker = 0 /\ a = 0 /\ b = 0
Pending == {queue[i] : i \in DOMAIN queue} \cup {worker}
Finished == sent \ Pending
Bit(i) == IF i \in sent THEN 2^(i-1) ELSE 0
Slot(i) == IF i <= Len(queue) THEN queue[i] ELSE 0
Row == <<Bit(1)+Bit(2)+Bit(3)+Bit(4), Slot(1), Slot(2), Slot(3), Slot(4), worker, a, b>>
Emit(op, arg) == PrintT("STEP|" \o op \o "|" \o ToString(arg) \o "|" \o ToString(Row) \o "|" \o ToString(Row'))
Submit == \E cmd \in Commands \ sent :
    /\ sent' = sent \cup {cmd} /\ queue' = Append(queue, cmd)
    /\ UNCHANGED <<worker, a, b>> /\ Emit("submit", cmd)
Start == /\ worker = 0 /\ queue # <<>>
         /\ worker' = Head(queue) /\ queue' = Tail(queue)
         /\ UNCHANGED <<sent, a, b>>
Finish == /\ worker # 0 /\ worker' = 0 /\ UNCHANGED <<sent, queue>>
          /\ a' = CASE worker = DismissA -> 2 [] worker = SnoozeA /\ a # 2 -> 1 [] OTHER -> a
          /\ b' = IF worker = DismissB THEN 2 ELSE b
Next == \/ Submit
        \/ Start /\ Emit("start", worker')
        \/ Finish /\ Emit("finish", worker)
        \/ Finished = Commands /\ UNCHANGED vars /\ Emit("idle", 0)
Spec == Init /\ [][Next]_vars /\ WF_vars(Start \/ Finish)
NoLostUpdate == /\ (a = 2) = (DismissA \in Finished)
                /\ (b = 2) = (DismissB \in Finished)
                /\ (a = 1) = (SnoozeA \in Finished /\ DismissA \notin Finished)
Drains == \A cmd \in Commands : cmd \in sent ~> cmd \in Finished
=======================================================================

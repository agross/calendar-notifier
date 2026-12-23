----------------------- MODULE ReminderProgress -----------------------
EXTENDS ReminderLifecycle

\* A process stop loses the last output but preserves all scheduler data.
VARIABLE running
allVars == <<vars, running>>
Restart == /\ ~running /\ running' = TRUE /\ UNCHANGED vars
Stop == /\ running /\ running' = FALSE /\ fired' = {}
        /\ UNCHANGED <<now, checked, calendar, completed, active, saved, dismissed>>

Tick == /\ now <= EndMinute /\ now' = now + 1
        /\ UNCHANGED <<calendar, checked, completed, active, saved, dismissed>> /\ fired' = {} /\ UNCHANGED running
Refresh == /\ running /\ (checked < now \/ (now > EndMinute /\ active # Empty))
           /\ UNCHANGED running /\ \E call \in BOOLEAN : Scan(call)
LiveNext ==
    \/ /\ checked > EndMinute /\ UNCHANGED allVars
    \/ /\ checked <= EndMinute
       /\ \/ Stop \/ Restart
          \/ /\ UNCHANGED running
             /\ \/ /\ running /\ Next
                \/ /\ ~running /\ Environment /\ fired' = {}

\* Even with repeated stops, a scan that keeps becoming possible must run.
FairRun == /\ WF_now(Tick) /\ WF_running(Restart) /\ SF_checked(Refresh)

Recovers == ~running ~> running
CatchesUp == \A t \in Minutes : now >= t ~> checked >= t
Expires == (now > EndMinute) ~> (now > EndMinute /\ active = Empty)

\* The first scan at the last eligible minute must happen before expiry
\* and sample a clear line. Earlier wakeups may be skipped or blocked.
LastChance == now = EndMinute /\ checked < EndMinute
Opportunity == LastChance => (now' = now /\ (checked' = checked \/ Scan(FALSE)))
TimelyNext == LiveNext /\ Opportunity

\* A missing alert can still be discovered in the inclusive scan window.
Pending(k) == /\ ~completed /\ k \in calendar /\ k \notin dismissed
              /\ checked < EndMinute /\ k <= now /\ now <= EndMinute
              /\ IF k \in DOMAIN active THEN active[k].due <= EndMinute
                 ELSE checked <= k
\* Expiry also adds keys to dismissed. It cannot satisfy a delivery promise.
Withdrawn(k) == now <= EndMinute /\ (completed \/ k \notin calendar \/ k \in dismissed)
\* Track outstanding deliveries across scans, including past expiry.
VARIABLE owed
tracked == <<allVars, owed>>
Track == owed' = {k \in Keys : (k \in owed \/ Pending(k)) /\
                               k \notin fired' /\ ~Withdrawn(k)'}
Delivers == <>[](owed = {})
NoMiss == now > EndMinute => owed = {}
FairSpec == /\ Init /\ running = TRUE /\ owed = {}
            /\ [][LiveNext /\ Track]_tracked /\ FairRun
TimelySpec == /\ Init /\ running = TRUE /\ owed = {}
              /\ [][TimelyNext /\ Track]_tracked
              /\ WF_now(Tick /\ ~LastChance) /\ WF_running(Restart)
              /\ SF_checked(Refresh /\ Opportunity)
=============================================================================

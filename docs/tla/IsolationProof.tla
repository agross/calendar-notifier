----------------------- MODULE IsolationProof -----------------------
EXTENDS OccurrenceCore, TLAPS

\* Verify the requested change too, so a no-op cannot satisfy isolation.
THEOREM ToggleEffect ==
    \A o \in Owners : Toggle(o) => (Changed(o) /\ Isolated(o))
BY SMT DEF Toggle, Edit, Changed, Isolated, Saved, Live

LEMMA OnlyToggle ==
    \A o \in Owners : (Next /\ Changed(o)) => Toggle(o)
BY SMT DEF Next, Scan, Tick, Dismiss, Snooze, Toggle, Changed

THEOREM CompletionIsolation == Spec => LocalCompletion
<1>1. [Next]_vars => [\A o \in Owners : Changed(o) => Isolated(o)]_vars
    BY OnlyToggle, ToggleEffect, SMT DEF vars
<1>2. QED BY <1>1, PTL DEF Spec, LocalCompletion
=======================================================================

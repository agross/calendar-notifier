----------------------- MODULE DismissalProof -----------------------
EXTENDS OccurrenceCore, TLAPS

THEOREM DismissRecords == \A k \in Live : Dismiss(k) => k \in ignored' /\ k \notin alerts'
BY SMT DEF Dismiss

THEOREM ScanKeepsExclusion == Excluded /\ Scan => Excluded'
<1>1. Waiting \subseteq Live /\ Winners \subseteq Candidates
    BY SMT DEF Waiting, Winners
<1>2. Live \subseteq alerts /\ Found \cap ignored = {}
    BY SMT DEF Live, Found
<1>3. (alerts \ Live) \cap Found = {} BY SMT DEF Live, Found
<1>4. Losers \cap ((alerts \ Live) \cup Waiting \cup Winners) = {}
    BY <1>3, SMT DEF Candidates, Losers
<1>5. Excluded => ignored \cap ((alerts \ Live) \cup Waiting \cup Winners) = {}
    BY <1>1, <1>2, SMT DEF Excluded, Candidates
<1>6. QED BY <1>4, <1>5, SMT DEF Excluded, Scan

THEOREM DismissalSafety == Spec => ([]Excluded /\ Preserved)
<1>1. Init => Excluded BY SMT DEF Init, Excluded
<1>2. Excluded /\ [Next]_vars => Excluded'
    BY ScanKeepsExclusion, SMT DEF Next, vars, Tick, Edit, Toggle, Dismiss, Snooze, Excluded
<1>3. [Next]_vars => [ignored \subseteq ignored']_vars
    BY SMT DEF Next, Scan, Tick, Toggle, Dismiss, Snooze, vars
<1>4. QED BY <1>1, <1>2, <1>3, PTL DEF Spec, Preserved
=======================================================================

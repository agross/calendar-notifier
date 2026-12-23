--------------------- MODULE ReminderTransitions ---------------------
EXTENDS ReminderLifecycle, TLC, Sequences

\* Fixed columns for the two original minutes. Zero denotes an absent alert.
Bit(b) == IF b THEN 1 ELSE 0
Mask(s) == Bit(2 \in s) + 2 * Bit(3 \in s)
AlertRow(a, k) == IF k \in DOMAIN a
                  THEN <<a[k].due, Bit(a[k].delayed), Bit(a[k].silent)>>
                  ELSE <<0, 0, 0>>
\* vars order: now, checked, calendar, completed, active, saved, dismissed, fired.
Row(s) == <<s[1], s[2], Mask(s[3]), Bit(s[4]), Mask(s[7]), Mask(s[8]),
            AlertRow(s[5], 2), AlertRow(s[5], 3), AlertRow(s[6], 2), AlertRow(s[6], 3)>>
Export(op, key, arg, before, after) ==
    LET value == IF op \in {"calendar", "tick"} THEN Mask(arg) ELSE arg
    IN PrintT("STEP|" \o op \o "|" \o ToString(key) \o "|" \o ToString(value)
              \o "|" \o ToString(Row(before)) \o "|" \o ToString(Row(after)))
=======================================================================

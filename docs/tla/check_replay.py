"""Fail CI when a required replay test disappears or is skipped."""
from pathlib import Path
import xml.etree.ElementTree as ET

REQUIRED = {
    'ReminderTransitionsTest': {
        'everyReachableTransitionMatchesKotlin',
        'carryConcreteStateAlongEveryShortestPrefixAndOneMoreStep',
        'kotlinGeneratedPathsStayInsideTheModel',
    },
    'OccurrencesTest': {'bothCombinationPolicies'},
    'CalendarChangesTest': {'providerEditsRespectOccurrenceAndReminderIdentity'},
    'WakeupsTest': {'earliestRequiredWakeMatchesTlc'},
    'PersistenceTest': {'interruptedWritesRecoverTheLastCommittedSnapshot'},
    'ConcurrentActionsTest': {'queuedEditsPreserveDismissalsAndSnoozes'},
    'ClockChangesTest': {
        'zoneChangeWhileAsleepDoesNotMoveAnAbsoluteReminder',
        'skippedAndRepeatedMinutesAcrossBothBerlinClockChanges',
    },
}


def check(results):
    for name, methods in REQUIRED.items():
        suite = ET.parse(results / f'TEST-de.agross.calendar.{name}.xml')
        passed = {case.get('name') for case in suite.iter('testcase')
                  if not any(child.tag in ('skipped', 'failure', 'error') for child in case)}
        if methods - passed:
            raise ValueError(f'{name} missing successful checks: {sorted(methods - passed)}')
    print(f'{sum(map(len, REQUIRED.values()))} required conformance checks passed')


if __name__ == '__main__':
    check(Path(__file__).resolve().parents[2] / 'app/build/test-results/testDebugUnitTest')

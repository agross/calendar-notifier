"""Run selected production mutations in a disposable copy. Require the intended test to fail."""
from pathlib import Path
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
# Source, exact edit, replacement, expected detecting test class.
MUTANTS = [
    ('Notifier.kt', 'alerts.find { it.key == key } ?: return this',
     'alerts.find { it.key == key } ?: alerts.firstOrNull() ?: return this', 'ConcurrentActionsTest'),
    ('Model.kt', 'if(a.key !in ignored)', 'if(true)', 'ReminderTransitionsTest'),
    ('Model.kt', 'alerts = alerts + restored)',
     'alerts = alerts + restored.map { Alert(it.event, it.original) })', 'ReminderTransitionsTest'),
    ('Model.kt', '!seen.add(e.id)', '!seen.add(e.key)', 'OccurrencesTest'),
    ('Model.kt', 'wake = minOf(wake,t)', 'wake = maxOf(wake,t)', 'WakeupsTest'),
    ('Model.kt', 'config.calls && inCall ->', 'false && inCall ->', 'ReminderTransitionsTest'),
]


def run(root, classes):
    report = root / 'app/build/test-results/testDebugUnitTest'
    shutil.rmtree(report, ignore_errors=True)
    args = ['./gradlew', 'testDebugUnitTest', '--console=plain']
    for name in sorted(classes):
        args.extend(['--tests', 'de.agross.calendar.' + name])
    result = subprocess.run(args, cwd=root, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    failures = []
    for name in classes:
        xml = report / f'TEST-de.agross.calendar.{name}.xml'
        if not xml.exists():
            raise RuntimeError(result.stdout)
        suite = ET.parse(xml).getroot()
        if int(suite.get('tests')) == 0 or int(suite.get('skipped')) or int(suite.get('errors')):
            raise RuntimeError(result.stdout)
        for failure in suite.iter('failure'):
            if failure.get('type') not in ('java.lang.AssertionError', 'org.junit.ComparisonFailure'):
                raise RuntimeError(failure.text)
            failures.append(name)
    if bool(result.returncode) != bool(failures):
        raise RuntimeError(result.stdout)
    return failures


def check(root):
    for name in ('app/src', 'docs/tla', 'gradle'):
        shutil.copytree(ROOT / name, root / name)
    for pattern in ('gradlew', '*.gradle.kts', 'gradle.properties', 'app/*.gradle.kts', 'app/*.pro'):
        for path in ROOT.glob(pattern):
            shutil.copy2(path, root / path.relative_to(ROOT))
    if run(root, {m[3] for m in MUTANTS}):
        raise RuntimeError('Unmodified baseline failed')
    survivors = []
    for file, old, new, test in MUTANTS:
        path = root / 'app/src/main/java/de/agross/calendar' / file
        original = path.read_text()
        if original.count(old) != 1:
            raise RuntimeError(f'Update mutation anchor in {file}: {old}')
        path.write_text(original.replace(old, new))
        try:
            if test in run(root, {test}):
                print(f'Killed by {test}: {new}', flush=True)
            else:
                survivors.append(new)
        finally:
            path.write_text(original)
    if survivors:
        raise SystemExit(f'Surviving mutations: {survivors}')


if __name__ == '__main__':
    with tempfile.TemporaryDirectory(prefix='reminder-mutants-') as directory:
        check(Path(directory))

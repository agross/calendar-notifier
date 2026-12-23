"""Verify the coverage map against current OpenSpec headings and active TLC checks."""
from collections import Counter
from pathlib import Path
import re

HERE = Path(__file__).resolve().parent
SPECS = HERE.parents[1] / 'openspec/specs'


def check():
    requirements = Counter()
    for spec in SPECS.glob('*/spec.md'):
        headings = re.findall(r'^###\s+Requirement:\s*(.+)$', spec.read_text(), re.M)
        if not headings:
            raise ValueError(f'No requirements in {spec}')
        requirements.update((spec.parent.name, title.strip()) for title in headings)

    mapped = Counter()
    partial = 0
    for line in (HERE / 'coverage.md').read_text().splitlines():
        if not line.startswith('| ') or line.startswith(('| Spec |', '| ---')):
            continue
        spec, title, references, reason = map(str.strip, line.strip('|').split('|'))
        mapped[spec, title] += 1
        if not reason or not references:
            raise ValueError(f'Missing scope or property in {line}')
        if references == 'Excluded':
            continue
        partial += 1
        for reference in references.split():
            config, prop = reference.split('.')
            checks = set()
            for row in (HERE / f'{config}.cfg').read_text().splitlines():
                words = row.split('\\*')[0].split()
                if words and words[0] in ('INVARIANT', 'INVARIANTS', 'PROPERTY', 'PROPERTIES'):
                    checks.update(words[1:])
            if prop not in checks:
                raise ValueError(f'Inactive TLC property {reference}')
    duplicates = [key for key, count in mapped.items() if count > 1]
    if not requirements or requirements != mapped or duplicates:
        raise ValueError(f'Missing {requirements - mapped}, extra {mapped - requirements}, duplicate {duplicates}')
    print(f'{len(mapped)} requirements, {partial} partially modeled, {len(mapped) - partial} excluded')


if __name__ == '__main__':
    check()

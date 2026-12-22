# Local Events Specification

## Purpose

Describe reminders and recurring entries stored in the app’s own calendar.

## Requirements

### Requirement: One-time reminders

The app SHALL store an individual reminder with coincident start and end and no recurrence interval.

#### Scenario: Single reminder

- **WHEN** a local reminder is saved for 15:00
- **THEN** it has a 15:00 start and end and no next occurrence

### Requirement: Recurring events

The app SHALL generate subsequent occurrences by adding the stored interval while the new start is at or before the last allowed date.

#### Scenario: Inclusive last start

- **WHEN** the interval is one hour, the current start is 09:00 and the last allowed start is 10:00
- **THEN** the next occurrence begins at 10:00

#### Scenario: End of series

- **WHEN** adding another interval would exceed the last allowed start
- **THEN** no further occurrence is generated

### Requirement: Missing entry

The scheduler SHALL remove stored alerts whose local event has disappeared.

#### Scenario: Deleted reminder

- **WHEN** a pending local alert references a deleted reminder
- **THEN** the next scheduling pass deletes that alert

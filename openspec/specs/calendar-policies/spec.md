# Calendar Policies Specification

## Purpose

Describe how calendars inherit settings and how all-day alerts differ from ordinary reminders.

## Requirements

### Requirement: Local profiles

A calendar SHALL use global notification settings until a separate profile is persisted.

#### Scenario: Inheritance

- **WHEN** the global interval changes and a calendar has no profile
- **THEN** that calendar uses the changed interval

#### Scenario: Inspecting inherited settings

- **WHEN** a user opens an inherited calendar profile and goes back or saves without changing any settings
- **THEN** the calendar keeps following the default profile and offers no reset action

#### Scenario: Snapshot

- **WHEN** a user changes a calendar setting while the global interval is five minutes and later changes the global interval to ten minutes
- **THEN** the saved calendar profile retains five minutes

#### Scenario: Reset

- **WHEN** the user deletes that profile
- **THEN** the calendar resumes using the current global interval

### Requirement: Calendar eligibility

The app SHALL skip disabled calendars when accepting device reminders and generating custom all-day alerts.

#### Scenario: Disabled source

- **WHEN** a reminder arrives from a calendar whose notifications are off
- **THEN** the app skips it even if the agenda shows that calendar

### Requirement: Reminder eligibility

The app SHALL require a configured reminder for every calendar entry before scheduling an alert, posting a notification or opening a reminder screen. This rule applies to timed and all-day entries, including recurring occurrences.

#### Scenario: Timed entry without a reminder

- **WHEN** a timed entry without a reminder reaches its start time on an enabled calendar
- **THEN** the app neither posts a notification nor opens a reminder screen

#### Scenario: Timed entry with a reminder

- **WHEN** a timed entry on an enabled calendar has a reminder ten minutes before its start
- **THEN** the entry is eligible for an alert ten minutes before it starts

### Requirement: All-day handling

Custom scheduling and suppression of stock all-day reminders SHALL be separate settings, both initially off. Custom scheduling SHALL only adjust the timing of all-day events that have a configured reminder.

#### Scenario: All-day entry without a reminder

- **WHEN** an all-day entry has no configured reminder and the calendar’s custom all-day alert time arrives
- **THEN** the scheduler skips the entry and the app neither posts a notification nor opens a reminder screen

#### Scenario: All-day entry with a reminder

- **WHEN** an all-day entry has a configured reminder and custom all-day scheduling is enabled on an enabled calendar
- **THEN** the entry is eligible for the custom alert at the configured time

#### Scenario: Default behavior

- **WHEN** a calendar supplies an all-day reminder with unchanged settings
- **THEN** the stock reminder remains eligible and no custom reminder is generated

#### Scenario: Same day

- **WHEN** custom handling is enabled at its default time and offset for an event with a reminder starting today
- **THEN** the scheduler considers the event when its processing window crosses nine hours after local midnight

#### Scenario: Advance notice

- **WHEN** the offset is one day and a single-day event with a reminder begins tomorrow in a week without a clock change
- **THEN** today’s custom check includes that event

#### Scenario: Suppress stock

- **WHEN** stock all-day alerts are disabled
- **THEN** the device alarm path skips all-day reminders while timed reminders remain eligible

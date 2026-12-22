# Alert Actions Specification

## Purpose

Distinguish operations on one alert from operations on an entire occurrence.

## Requirements

### Requirement: Snoozing

Snoozing SHALL move an alert back to pending, set its next reminder to the selected minute and reset its repeat count.

#### Scenario: Custom target

- **WHEN** a repeated alert is successfully snoozed to 14:32:45
- **THEN** its next target is 14:32:00 and its repeat count is zero

#### Scenario: Quick choices

- **WHEN** the user opens Snooze from an active alert, notification or full-screen reminder
- **THEN** the same list offers 5, 10, 15, 30 and 60 minutes from now, one day from now and 10 minutes before event start by default
- **AND** only future choices allowed by the event’s stop policy appear

#### Scenario: Choose one time per alert

- **WHEN** the user chooses 10 minutes before start at 09:30 for a 10:00 meeting
- **THEN** the current alert stops and returns at 09:50 with the normal repeat schedule
- **AND** the other choices schedule nothing and remain available for later snoozes when applicable

### Requirement: Configurable alert actions

Settings SHALL provide an ordered list of alert actions shared by all calendars with no limit on the number of entries. Users SHALL be able to add, move, edit and remove Snooze, Dismiss, Dismiss all reminders for this occurrence, Silence, Custom and signed minute choices. Positive minutes count from now and negative minutes count back from the event start. Zero is invalid.

#### Scenario: Choose a one-time return

- **WHEN** the user chooses Custom for an alert
- **THEN** the user can enter signed minutes or a specific date and time for that alert alone
- **AND** the configured list stays unchanged

#### Scenario: Direct actions

- **WHEN** an active or full-screen alert appears
- **THEN** it offers the applicable actions in the saved order and a minute choice snoozes the alert directly
- **AND** if none apply, Dismiss remains available

#### Scenario: Event already started

- **WHEN** an alert appears after the event starts, including an all-day event that began at midnight
- **THEN** the picker omits all negative choices and keeps applicable positive delays

#### Scenario: Customize the list

- **WHEN** the user adds, edits, moves or removes choices and saves
- **THEN** the saved order survives app restarts and settings backup and restore
- **AND** Snooze opens a picker with the configured delays, recent custom times and one-time time entry

#### Scenario: Reusing a delay

- **WHEN** the same custom delay is saved twice
- **THEN** the saved history contains one copy of that delay

### Requirement: Individual controls

The notification SHALL show the first three applicable actions in the configured order, defaulting to Snooze, Dismiss and Silence. Opening the alert SHALL expose the full list.

#### Scenario: Silence

- **WHEN** the user silences an active alert
- **THEN** the app records silence, suppresses ringtone and vibration eligibility and offers unsilence

#### Scenario: Unsilence

- **WHEN** the user clears silence
- **THEN** the alert becomes subject to the normal calendar sound and vibration rules again

#### Scenario: Dismiss

- **WHEN** the user dismisses one alert
- **THEN** that alert stops repeating without marking the occurrence complete

### Requirement: Occurrence completion

Completion SHALL match on source, event ID, begin and end. It SHALL dismiss matching alerts and exclude that occurrence from ordinary device reminder intake.

#### Scenario: Multiple reminders

- **WHEN** the user completes an occurrence with two stored reminders
- **THEN** both matching alerts are dismissed and a later stock reminder for that occurrence is skipped

#### Scenario: Recurring meeting

- **WHEN** the following week’s occurrence has the same source and event ID but different times
- **THEN** the previous completion does not match it

#### Scenario: Undo

- **WHEN** the user reverses completion
- **THEN** the app removes the matching completion record and restores the alerts removed by Dismiss all reminders for this occurrence, including after an app restart
- **AND** it rechecks the current calendar and stop policy, preserving repeat timing, silence and outstanding snoozes
- **AND** if an alert becomes active, the app opens the Active tab and restores its notification

#### Scenario: Undo after the original reminder time

- **WHEN** a 10:00 alert with a five-minute repeat is completed at 10:01 and reopened at 10:02
- **THEN** the alert is active immediately and the next repeat remains at 10:05
- **AND** individually dismissed reminders and deleted events remain absent

### Requirement: Empty alert view

The app SHALL clear alert notifications and close the active alert screen when no alerts remain.

#### Scenario: Last dismissal

- **WHEN** a scheduling pass finds neither newly due nor retained active alerts
- **THEN** the app cancels its alert notifications and requests closure of the alert screen

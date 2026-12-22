# Reminder Scheduling Specification

## Purpose

Determine when alarms enter the scheduler, repeat and stop.

## Requirements

### Requirement: Scheduling triggers

The scheduler SHALL process device reminders and re-evaluate alarms after lifecycle changes.

#### Scenario: Timestamp supplied

- **WHEN** an Android EVENT_REMINDER broadcast includes alarmTime
- **THEN** the app uses that time as the scheduling input

#### Scenario: Timestamp absent

- **WHEN** the broadcast omits alarmTime
- **THEN** the app uses the current time

#### Scenario: Recovery

- **WHEN** the device boots, the app is replaced or the time zone changes
- **THEN** the app requests a scheduling pass at the current time

### Requirement: Repeat cadence

The scheduler SHALL advance from the scheduling anchor to a future interval boundary. The default interval is five minutes.

#### Scenario: Late processing

- **WHEN** a five-minute repeat anchored at 10:00 is processed at 10:12
- **THEN** the next target is 10:15 without replaying missed ticks

#### Scenario: Minute rounding

- **WHEN** a five-minute interval starts at 10:00:30 and is processed at 10:01
- **THEN** the anchor rounds to 10:01 and the next target is 10:06

#### Scenario: Phone call

- **WHEN** call delay is enabled by default and the app detects a call while processing a due alert
- **THEN** the next reminder target is one minute from now

### Requirement: End conditions

Stored alerts SHALL default to manual dismissal. A calendar may instead stop repeats at event start or after event end. Repeat schedule and Sound & haptics SHALL edit the same stop policy independently of the numeric ringtone and vibration limit.

#### Scenario: Manual

- **WHEN** a meeting ends under the default policy
- **THEN** the end time alone does not dismiss the alert

#### Scenario: Start boundary

- **WHEN** At event start is selected for a reminder delivered before the event
- **THEN** the scheduler checks at the event start even if the next repeat would be later
- **AND** it removes the active reminder without firing a repeat at or after the start

#### Scenario: Explicit start reminder

- **WHEN** the calendar explicitly requests a reminder at event start and the start policy is selected
- **THEN** that reminder is delivered once without repeating

#### Scenario: End boundary

- **WHEN** the end policy is selected and processing occurs after the end
- **THEN** the scheduler dismisses the stored alert

#### Scenario: Deleted event

- **WHEN** a stored calendar alert no longer resolves to its event
- **THEN** the scheduler removes the orphaned alert

### Requirement: Similar alerts

Automatic consolidation SHALL be enabled by default and compare the event ID and source.

#### Scenario: Same series

- **WHEN** two active candidates have the same source and event ID but different occurrence times
- **THEN** the similarity check treats them as duplicates

#### Scenario: Separate events

- **WHEN** two calendar entries have the same title and different event IDs
- **THEN** the similarity check keeps them distinct

#### Scenario: Disabled consolidation

- **WHEN** the user turns off automatic dismissal of similar alerts
- **THEN** the similarity pass dismisses no alerts

### Requirement: Retained alerts

The scheduler SHALL distinguish alerts due for another delivery from already active alerts awaiting a future repeat.

#### Scenario: Refresh before the next repeat

- **WHEN** the scheduler refreshes an enabled, active alert before its next target and no end condition applies
- **THEN** it retains the alert for display without counting it as newly due

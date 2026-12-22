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

- **WHEN** the user enables one-click snoozing without editing the presets
- **THEN** the default intervals are 5, 15, 30 and 60 minutes and one day

#### Scenario: Reusing a delay

- **WHEN** the same custom delay is saved twice
- **THEN** the saved history contains one copy of that delay

### Requirement: Individual controls

The notification SHALL offer snooze, dismiss and a reversible silence action.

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
- **THEN** the app removes the matching completion record and requests reevaluation

### Requirement: Empty alert view

The app SHALL clear alert notifications and close the active alert screen when no alerts remain.

#### Scenario: Last dismissal

- **WHEN** a scheduling pass finds neither newly due nor retained active alerts
- **THEN** the app cancels its alert notifications and requests closure of the alert screen

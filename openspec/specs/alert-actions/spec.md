# Alert Actions Specification

## Purpose

Distinguish operations on one alert from operations on an entire occurrence.

## Requirements

### Requirement: Snoozing

Snoozing SHALL move an alert back to pending, set its next reminder to the selected minute and reset its repeat count.

The Snooze action SHALL snooze the alert for 10 minutes from now without opening a picker. Custom SHALL open the full picker with configured delays, recent custom times, signed minute entry and a date and time selector.

#### Scenario: Custom target

- **WHEN** a repeated alert is successfully snoozed to 14:32:45
- **THEN** its next target is 14:32:00 and its repeat count is zero

#### Scenario: Snooze in one tap

- **WHEN** the user taps Snooze at 09:30 on an active alert, notification or full-screen reminder
- **THEN** the alert stops immediately and returns at 09:40 without further input
- **AND** this works even if the user removed the 10-minute preset

#### Scenario: Default delay exceeds the stop policy

- **WHEN** the event’s stop policy rules out a reminder 10 minutes from now
- **THEN** Snooze is omitted and Custom still offers any valid shorter delays when configured

#### Scenario: Quick choices in Custom

- **WHEN** the user opens Custom from an active alert, notification or full-screen reminder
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
- **AND** Custom lists the applicable saved delays in their configured order

#### Scenario: Reusing a delay

- **WHEN** the same custom delay is saved twice
- **THEN** the saved history contains one copy of that delay

### Requirement: Alert action colors and layout

Active and full-screen alerts SHALL show labeled buttons in the saved order, using up to three columns. The settings editor SHALL use the same category colors on drag handles. Labels SHALL remain legible in light and dark mode.

#### Scenario: Identify actions by category

- **WHEN** an alert offers all action categories
- **THEN** Snooze and positive delays are green, presets before the appointment start are amber, Dismiss is red and Silence is blue
- **AND** Custom is outlined and neutral, and Dismiss all reminders for this occurrence is deep red with white text
- **AND** button edges contrast with the surrounding surface and labels have at least 4.5:1 contrast against their fill in both modes
- **AND** with Auto width, Custom and Dismiss all each occupy a full row at their configured positions

#### Scenario: Silence an alert

- **WHEN** Silence changes to Unsilence
- **THEN** the button stays blue and keeps its position

#### Scenario: Fit actions to the available space

- **WHEN** an alert shows minute presets
- **THEN** the buttons use compact labels such as “In 5 min” and “10 min before start”
- **AND** Auto uses fewer columns on narrow screens or with larger text without dropping or reordering actions

#### Scenario: Consistent spacing between choices

- **WHEN** the preview, an active alert or a full-screen reminder displays action buttons
- **THEN** adjacent buttons and rows have 16 dp gaps
- **AND** the full-screen action panel has 16 dp of padding on all sides

### Requirement: Per-action button width

The Add action and Edit action dialogs SHALL offer Auto, ⅓, ½ and Full for each action. Preview, active alerts and full-screen reminders SHALL lay out the displayed actions in order using their chosen widths. Width SHALL NOT affect duplicate detection, action behavior or notification selection.

#### Scenario: Mix fixed and automatic widths

- **WHEN** an action has a fixed width
- **THEN** it occupies the selected fraction of a row accounting for gaps, even on an incomplete row
- **AND** the next action starts a new row if it cannot fit, without moving later actions ahead of it
- **AND** Full always occupies its own row

#### Scenario: Use automatic sizing

- **WHEN** the user adds an action or restores a width to Auto
- **THEN** Auto is the default and gives Custom, Dismiss all and delays relative to event start a full row
- **AND** other Auto actions share the space left by fixed buttons in their row equally

#### Scenario: Preview a changed width

- **WHEN** the user applies a width change and opens Preview before saving
- **THEN** Preview uses the draft width while real alerts retain the saved width until Save changes

### Requirement: Preview alert actions

The action editor SHALL offer a read-only Preview of the current draft using the alert button layout, colors and labels. Preview SHALL neither save settings nor perform alert actions.

#### Scenario: Preview before saving

- **WHEN** the user changes the list and selects Preview
- **THEN** the preview shows all draft choices in their current order, including time choices without filtering for a specific event
- **AND** closing the preview returns to the unchanged draft

#### Scenario: Preview an empty list

- **WHEN** the user previews a list with no actions
- **THEN** the preview shows the fallback Dismiss button without adding it to the draft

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

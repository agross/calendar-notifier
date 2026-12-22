# Alert Presentation Specification

## Purpose

Describe configurable output and the rules that select it before Android delivers it.

## Requirements

### Requirement: Alert output

Calendar settings SHALL offer ringtone, spoken text, vibration pattern and LED settings. The default audio mode is ringtone playback.

#### Scenario: Ringtone

- **WHEN** sound is allowed and a nonempty ringtone is configured in sound mode
- **THEN** the app requests playback with the configured volume, repetitions and pause

#### Scenario: No ringtone

- **WHEN** the ringtone setting is empty
- **THEN** the calendar supplies no ringtone to play

### Requirement: Repeat limit

The app SHALL apply a positive consecutive repeat limit to ringtone and vibration eligibility independently of the repeat end policy.

#### Scenario: Limit reached

- **WHEN** the limit is three and the stored repeat count is three
- **THEN** the calendar supplies no ringtone and declines vibration without treating the limit itself as dismissal

#### Scenario: Unlimited

- **WHEN** the limit is zero and the alert is unsilenced
- **THEN** the repeat count alone blocks neither ringtone nor vibration

### Requirement: Spoken reminders

Speech mode SHALL choose a template by repeat count and expand event placeholders. Both templates default to the title and relevant moment.

#### Scenario: First delivery

- **WHEN** the repeat count is zero
- **THEN** the first-alert template is used

#### Scenario: Later delivery

- **WHEN** the repeat count is positive
- **THEN** the reminder template is used

#### Scenario: Upcoming event

- **WHEN** the relevant moment is requested before a timed meeting begins
- **THEN** the spoken text describes its upcoming start

#### Scenario: Meeting in progress

- **WHEN** the relevant moment is requested at 10:40 for a 10:00–11:00 meeting
- **THEN** the spoken text describes the approaching end

### Requirement: Quiet period configuration

The app SHALL offer one-off blocks and repeating weekday periods, initially disabled, with separate suppression choices for sound, vibration and LED.

#### Scenario: Repeating schedule

- **WHEN** the user chooses a repeating quiet period
- **THEN** the editor offers weekdays and start and end times

#### Scenario: Single block

- **WHEN** the user chooses a one-off period
- **THEN** the editor offers a start day and time and an end day and time

#### Scenario: Selective suppression

- **WHEN** the user selects sound suppression alone
- **THEN** the stored vibration and LED choices remain independent

### Requirement: Notification grouping

The app SHALL default to grouping notifications and support separate notifications with event-specific content.

#### Scenario: Untitled alert

- **WHEN** grouping is disabled and the event title is empty
- **THEN** the individual notification uses a localized missing-title label

#### Scenario: Local reminder

- **WHEN** a local one-time reminder is displayed separately
- **THEN** its notification identifies it as a reminder rather than a recurring event

### Requirement: Full-screen eligibility

The app SHALL evaluate full-screen presentation separately from posting a notification. Full-screen alerts, screen-on interruption suppression and showing alerts over the lock screen default to enabled.

#### Scenario: Screen in use

- **WHEN** a new alert requests full-screen display while the screen is on and the alert activity is hidden
- **THEN** the default policy declines to open the activity

#### Scenario: Screen off

- **WHEN** a new alert requests full-screen display while the screen is off
- **THEN** the default policy permits showing the activity over the lock screen

#### Scenario: Disabled globally

- **WHEN** full-screen alerts are disabled
- **THEN** the eligibility check declines full-screen presentation regardless of screen state

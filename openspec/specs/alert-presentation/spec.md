# Alert Presentation Specification

## Purpose

Define how reminders look, sound and vibrate, and how users can preview an alert before saving settings.

## Requirements

### Requirement: Full-screen event title wrapping
The full-screen alert SHALL center each line of the event title and allow automatic hyphenation using the current text locale.

#### Scenario: An event title wraps across lines
- **WHEN** the event title wraps onto multiple lines
- **THEN** each line is horizontally centered on the alert screen

#### Scenario: A long word exceeds the available width
- **WHEN** a word in the event title exceeds the available line width
- **AND** Android provides a suitable hyphenation point for the current locale
- **THEN** the title can wrap at that point without changing the stored event title

### Requirement: System appearance

The app SHALL follow Android’s light or dark appearance across the agenda, calendar list, settings and reminder screens. On Android 12 and later these screens SHALL use the system color palette for surfaces, event cards, text and controls. Alert actions SHALL retain their category colors in every palette and mode.

#### Scenario: Open the app in dark mode

- **WHEN** Android uses dark mode
- **THEN** the launch background, screens, cards and dialogs use dark surfaces with legible text and controls
- **AND** calendar markers retain their calendar colors

#### Scenario: Switch back to light mode

- **WHEN** Android switches to light mode
- **THEN** the app returns to light surfaces without requiring a separate app setting

#### Scenario: Change the system accent without changing mode

- **WHEN** the user changes the system palette on Android 12 or later and returns to the app
- **THEN** the agenda, calendar list, settings, active alerts and full-screen reminders use the new palette without an app setting
- **AND** changing the palette leaves the configured notification light preview color unchanged

#### Scenario: Recognize actions in every palette

- **WHEN** the user views an active alert, full-screen alert, action preview or editor drag handles after changing palette or mode
- **THEN** the full-screen alert uses the system surface and its matching text color
- **AND** action fills and labels adapt to light and dark mode while retaining green for delays, amber for before-start presets, red for Dismiss, blue for Silence, outlined neutral for Custom and deep red for Dismiss all
- **AND** action labels remain legible

### Requirement: Alert output

Calendar settings SHALL offer ringtone, spoken text, vibration pattern and LED settings. The default audio mode is ringtone playback.

#### Scenario: Ringtone

- **WHEN** sound is allowed and a nonempty ringtone is configured in sound mode
- **THEN** the app requests playback with the configured volume, repetitions and pause

#### Scenario: No ringtone

- **WHEN** the ringtone setting is empty
- **THEN** the calendar supplies no ringtone to play

### Requirement: Vibration and LED preview

Ringtone and speech previews SHALL use the selected vibration and LED settings even at zero volume.

#### Scenario: Preview an alert

- **WHEN** the user previews a ringtone or speech with Short or Double vibration selected
- **THEN** the selected pattern plays once for the entire alert, regardless of the number of ringtone plays
- **AND** stopping the preview, changing settings or leaving the screen cancels its effects without dismissing real reminders

#### Scenario: Ringer mode suppresses notification vibration

- **WHEN** a user previews a ringtone or speech with vibration enabled
- **THEN** the app requests the selected pattern as touch feedback, subject to Android’s haptic feedback settings
- **AND** scheduled reminders continue to use Android’s notification vibration policy

#### Scenario: Preview a notification light

- **WHEN** the user previews an alert with Green or Violet selected
- **THEN** the app shows that color on screen for up to three seconds even on devices without a notification light
- **AND** with notification permission it posts a temporary local notification on the corresponding reminder channel
- **AND** physical light output depends on the device and Android settings

#### Scenario: Preview without audio

- **WHEN** the volume is zero or the ringtone is set to None in ringtone mode
- **THEN** the user can still preview enabled vibration and LED effects without sound
- **AND** the app skips each effect set to Off and disables preview if no output remains

### Requirement: Speech preview

The app SHALL let users listen to the first and repeat speech templates separately using a sample event and the current unsaved volume.

#### Scenario: Compare speech templates

- **WHEN** the user edits the first and repeat templates for the sample Design review event on the Work calendar
- **THEN** the first preview expands the fields as if the meeting starts in ten minutes
- **AND** the repeat preview uses the same meeting forty minutes after it starts, with twenty minutes remaining
- **AND** each preview displays the expanded text and has its own playback control

#### Scenario: Listen before saving

- **WHEN** the user previews either template
- **THEN** the app speaks the displayed sample text using the same speech settings as a reminder without creating an event or scheduling an alert
- **AND** stopping, editing the template, starting another preview or leaving the screen stops the current utterance

### Requirement: Ringtone volume and preview

The app SHALL offer fixed volume by default and optional increasing volume for each ringtone profile. Playback SHALL leave system volume unchanged.

#### Scenario: Increasing volume

- **WHEN** increasing volume is enabled for an alert with two or more plays
- **THEN** the first play uses 20% of the selected maximum and successive plays increase in equal steps to the maximum on the final play
- **AND** each play holds its volume constant throughout the tone
- **AND** a later reminder for the same event starts the sequence again

#### Scenario: Five plays with pauses

- **WHEN** a preview or reminder uses increasing volume, five plays, a maximum of 65% and a one-second pause
- **THEN** the app plays the tone at 13%, 26%, 39%, 52% and 65% in order
- **AND** each of the four pauses starts when the preceding tone finishes

#### Scenario: Single play

- **WHEN** increasing volume is enabled with one play per alert
- **THEN** the tone plays at the selected maximum throughout
- **AND** the editor explains that increasing volume requires at least two plays

#### Scenario: Fixed volume

- **WHEN** increasing volume is disabled
- **THEN** each play uses the selected level throughout

#### Scenario: Preview before saving

- **WHEN** the user previews an audible ringtone
- **THEN** the app plays one complete alert using the unsaved play count, pause between plays, volume and increasing volume setting
- **AND** each new preview starts the same volume sequence as a new alert
- **AND** stopping the preview, changing the settings or leaving the screen cancels playback and pending plays, including during a pause, without scheduling a reminder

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

#### Scenario: Calendar reminder

- **WHEN** a calendar reminder is displayed separately
- **THEN** the notification identifies the event and its calendar

### Requirement: Full-screen eligibility

The app SHALL evaluate full-screen presentation separately from posting a notification. Full-screen alerts default to enabled both while unlocked and over the lock screen. Saved interruption preferences SHALL be respected.

#### Scenario: Keep a locked phone awake for a due reminder

- **WHEN** a full-screen reminder opens while the phone is locked
- **THEN** the app requests that the screen turn on and prevents automatic sleep for the first minute while the reminder is visible
- **AND** the app releases that request when the minute ends or the reminder closes, whichever comes first
- **AND** the user can still turn the screen off manually

#### Scenario: Fit reminder choices on screen

- **WHEN** a full-screen reminder opens
- **THEN** the app gives the event details and available choices priority over decorative spacing and the bell
- **AND** the bell shrinks or disappears before the user needs to scroll
- **AND** if the content still exceeds the available height, all choices remain reachable by scrolling without reducing button sizes or gaps

#### Scenario: Optional full-screen access

- **WHEN** the user opens the agenda with required permissions granted, lock-screen alerts enabled and full-screen access missing
- **THEN** the app offers to open Android’s full-screen notification settings once
- **AND** declining leaves notifications available and the user can request access later from Permissions

#### Scenario: Screen in use

- **WHEN** an unsilenced alert fires while unlocked with display over other apps allowed, a high-importance channel and Do Not Disturb off
- **THEN** the default policy opens the full-screen alert activity for the first ringing reminder and keeps the notification available

#### Scenario: Notification fallback

- **WHEN** the user disables full-screen presentation for the current screen state or Android denies the corresponding special access
- **THEN** the reminder still posts a notification without forcing an activity to open

#### Scenario: Screen on but locked

- **WHEN** the lock screen is visible and lock-screen alerts and full-screen intent access are enabled
- **THEN** the app requests a full-screen notification even if unlocked alerts are disabled

#### Scenario: Screen off

- **WHEN** a new alert requests full-screen display while the screen is off
- **THEN** the default policy permits showing the activity over the lock screen

#### Scenario: Disabled globally

- **WHEN** full-screen alerts are disabled
- **THEN** the eligibility check declines full-screen presentation regardless of screen state

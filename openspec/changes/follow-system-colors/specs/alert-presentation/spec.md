# Spec Delta

## MODIFIED Requirements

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
- **THEN** Snooze and delays retain their green, Dismiss its red, Silence its blue, Custom its outlined white and Dismiss all its dark red
- **AND** action labels remain legible

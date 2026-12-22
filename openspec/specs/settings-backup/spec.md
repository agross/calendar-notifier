# Settings Backup Specification

## Purpose

Preserve notification settings independently of calendars and their events.

## Requirements

### Requirement: Backup scope

A backup SHALL contain global settings, default calendar settings and individual calendar profiles. It SHALL exclude calendar entries, active alerts and completion history.

#### Scenario: Settings export

- **WHEN** a user exports settings while an alert is active
- **THEN** the backup includes the configured profiles without the alert or its event

#### Scenario: Alert action widths

- **WHEN** a user restores a settings backup
- **THEN** each action retains its saved width and position
- **AND** actions from older backups without a width use Auto

#### Scenario: Portable sounds

- **WHEN** a calendar uses a custom ringtone
- **THEN** the backup carries a ringtone reference without embedding its audio

### Requirement: Restore confirmation

The app SHALL restore selected settings without adding or changing calendar entries and allow the confirmation prompt to be suppressed.

#### Scenario: Confirmation enabled

- **WHEN** a user selects settings to restore with confirmation enabled
- **THEN** the prompt explains that settings reset before selected options are applied

#### Scenario: Confirmation suppressed

- **WHEN** the user previously disabled the restore prompt
- **THEN** the app starts the selected restore without displaying the prompt again

#### Scenario: Older export

- **WHEN** an earlier backup includes private entries and their profile
- **THEN** the app ignores those records and restores selected device calendar settings

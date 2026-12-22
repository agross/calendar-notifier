# Settings Backup Specification

## Purpose

Define which settings and local events users can back up and restore.

## Requirements

### Requirement: Backup scope

A backup SHALL contain global settings, default calendar settings, individual calendar profiles and a collection of app-local events. Active alert and completion state SHALL remain outside this export.

#### Scenario: Local entries

- **WHEN** the user exports with a local reminder and recurring event present
- **THEN** both are included alongside the settings

#### Scenario: Empty collection

- **WHEN** there are no local entries
- **THEN** the export records zero local entries and still contains settings

#### Scenario: Portable sounds

- **WHEN** a calendar uses a custom ringtone
- **THEN** the backup carries a ringtone reference without embedding its audio

### Requirement: Restore confirmation

The app SHALL distinguish settings-only restoration from restoration including local events and allow the confirmation prompt to be suppressed.

#### Scenario: Settings only

- **WHEN** the restore selection contains no local events and confirmation is enabled
- **THEN** the prompt explains that settings reset before selected options are applied

#### Scenario: With events

- **WHEN** the selection includes local entries and confirmation is enabled
- **THEN** the prompt additionally describes insertion of local events

#### Scenario: Confirmation suppressed

- **WHEN** the user previously disabled the restore prompt
- **THEN** the app starts the selected restore without displaying the prompt again

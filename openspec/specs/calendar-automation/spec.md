# Calendar Automation Specification

## Purpose

Describe permission selection and how the app evaluates calendar changes and active-event rules.

## Requirements

### Requirement: Permission selection

On Android 14 (API 34) and later, the app SHALL require only calendar read access and permission to post notifications to complete setup. Release builds SHALL NOT declare calendar write access.

#### Scenario: Required permissions granted

- **WHEN** the user grants calendar read access and permission to post notifications
- **THEN** the user can continue to the agenda without granting calendar write or phone state access

#### Scenario: Required permission missing

- **WHEN** the user has not granted calendar read access or permission to post notifications
- **THEN** the app disables Continue on the permissions screen

#### Scenario: Call detection

- **WHEN** the app prepares its permission request with call delay enabled
- **THEN** the request includes phone state access

### Requirement: Calendar changes

The app SHALL re-evaluate both alarm scheduling and event-dependent settings on a matching provider change or a change to reminder settings.

#### Scenario: Calendar edit

- **WHEN** the user changes a reminder in their calendar app and the calendar provider reports the change
- **THEN** it requests scheduling at the current time and a global settings refresh

#### Scenario: Unrelated provider

- **WHEN** a provider change has an unrelated host
- **THEN** the calendar change receiver ignores it

### Requirement: Active event rules

Active-event automation SHALL be opt-in. The app SHALL match enabled nonempty markers against visible active events using case-insensitive substring matching in the title or description.

#### Scenario: Time boundary

- **WHEN** an event runs from 10:00 to 11:00
- **THEN** it qualifies at 10:00 and no longer qualifies at 11:00

#### Scenario: Description match

- **WHEN** a visible active event contains +SILENT in its description and the silent rule uses +silent
- **THEN** the app detects the silent marker even when the title has no marker

#### Scenario: Hidden calendar

- **WHEN** a matching event belongs to a calendar marked invisible
- **THEN** the event contributes no global setting modifier

### Requirement: Airplane mode ownership

The app SHALL guard automatic airplane mode deactivation by checking who last changed the setting.

#### Scenario: External change

- **WHEN** no marker requests airplane mode and the app did not make the last airplane mode change
- **THEN** the automation leaves airplane mode alone

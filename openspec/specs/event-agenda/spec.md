# Event Agenda Specification

## Purpose

Define how time windows and calendar filters determine which events appear in the agenda.

## Requirements

### Requirement: Calendar source sections

The calendar list and agenda filter SHALL group calendars by source and sort both section headings and calendar names within each section alphabetically. The agenda filter SHALL keep All calendars first.

#### Scenario: Local calendars and multiple Google accounts

- **WHEN** Android provides local calendars and calendars from two Google accounts
- **THEN** local calendars appear under Device and each Google account has its own Google Calendar heading with its account address
- **AND** calendars with identical names remain independently selectable by ID

### Requirement: Calendar colors

The calendar list and agenda SHALL use the color Android supplies for each calendar ID. Calendar names and reminder status SHALL remain readable independently of color.

#### Scenario: Identify a calendar across screens

- **WHEN** an event appears in the agenda
- **THEN** its color marker matches its calendar in the calendar list, filter, Up next card and event details wherever shown
- **AND** the week strip shows a marker for each of the first four distinct calendars with entries on that day
- **AND** an event without a reminder retains its calendar color and shows its reminder status separately

#### Scenario: Missing calendar color

- **WHEN** Android supplies no color for a calendar
- **THEN** the app uses the current theme’s primary accent for that calendar’s markers
- **AND** the markers follow changes to that accent while calendars with assigned colors retain them

#### Scenario: Calendar color changes

- **WHEN** a synced calendar changes color and the app refreshes
- **THEN** its calendar row, agenda filter, upcoming entries and snoozed entries use the updated color
- **AND** other calendars keep their own colors even when their names match

### Requirement: Viewing windows

The agenda SHALL show future and snoozed entries independently. Both default to seven days measured from local midnight.

#### Scenario: Default window

- **WHEN** the agenda opens at noon on Monday in a week without a clock change
- **THEN** both windows start at noon and extend to the following Monday at midnight

#### Scenario: Earlier events

- **WHEN** the user includes earlier events from today
- **THEN** both lower bounds move to midnight without changing the upper bounds

#### Scenario: Unlimited snoozes

- **WHEN** the snoozed window is enabled with a nonpositive duration
- **THEN** the snoozed query has no upper time limit

#### Scenario: Separate lists

- **WHEN** the user hides future entries but keeps snoozed entries enabled
- **THEN** the agenda retains the snoozed query and omits the future query

### Requirement: Calendar filtering

The agenda SHALL support selecting one calendar and filtering disabled calendars independently of alert delivery.

#### Scenario: Combined view

- **WHEN** one of two calendars has notifications disabled
- **THEN** the default combined view omits entries from that calendar

#### Scenario: Explicit selection

- **WHEN** the user selects the disabled calendar
- **THEN** its entries become eligible for display without enabling notifications

### Requirement: Events without alarms

The agenda SHALL include events without alarms by default.

#### Scenario: No alarm

- **WHEN** an enabled calendar has an upcoming event without a reminder
- **THEN** it is eligible for the agenda, but its inclusion does not schedule an alert or open a reminder screen

#### Scenario: Restrict the list

- **WHEN** the user disables inclusion of events without alarms
- **THEN** the agenda excludes those entries

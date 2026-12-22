# Event Agenda Specification

## Purpose

Define how time windows and calendar filters determine which events appear in the agenda.

## Requirements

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

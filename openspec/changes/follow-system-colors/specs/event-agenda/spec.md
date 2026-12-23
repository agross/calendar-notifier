# Spec Delta

## MODIFIED Requirements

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

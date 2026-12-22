# Spec Delta

## ADDED Requirements

### Requirement: Alert action list gestures

In Settings, users SHALL be able to drag an action to any position and swipe it left or right to remove it without opening a dialog. Gestures SHALL edit only the draft list until the user selects Save changes. Tapping a row SHALL retain access to edit, move and remove controls.

#### Scenario: Drag across multiple rows

- **GIVEN** the list contains Snooze, Dismiss, Silence and Custom in that order
- **WHEN** the user drags Custom above Snooze and drops it
- **THEN** the list shows Custom, Snooze, Dismiss and Silence in that order
- **AND** dragging Custom back below Silence restores the original order

#### Scenario: Swipe left

- **WHEN** the user swipes Dismiss left in a list containing Snooze, Dismiss and Silence
- **THEN** only Snooze and Silence remain in that order
- **AND** no alert is dismissed

#### Scenario: Swipe right

- **WHEN** the user swipes Silence right in a list containing Snooze, Dismiss and Silence
- **THEN** only Snooze and Dismiss remain in that order
- **AND** no alert is silenced

#### Scenario: Unfinished gesture or scrolling

- **WHEN** the user cancels a drag, releases a swipe short of the deletion threshold or scrolls vertically outside a drag
- **THEN** the list keeps its previous contents and order
- **AND** the edit dialog stays closed

#### Scenario: Save the edited list

- **WHEN** the user reorders actions, swipes one away and selects Save changes
- **THEN** reopening Settings shows the remaining actions in the new order
- **AND** new notifications use the first three applicable actions from that order

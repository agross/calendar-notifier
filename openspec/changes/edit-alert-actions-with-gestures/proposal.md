# Proposal

## Why

Moving an alert action several places requires opening its dialog for each step. Removing an action also requires opening the dialog.

## What Changes

- Drag an action up or down to place it anywhere in the list.
- Swipe left or right to remove one action.
- Keep tap-to-edit, dialog controls and explicit saving.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `alert-actions` gains gestures for editing the ordered list in Settings.

## Impact

Changes affect `AlertActionEditor` in `SnoozePresets.kt` and its UI tests. The saved action format, backup format and notification selection rules stay unchanged.

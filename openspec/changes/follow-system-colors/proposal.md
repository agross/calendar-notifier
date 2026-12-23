# Proposal

## Why

Calendar Notifier follows Android’s light and dark modes but keeps a teal palette when users choose other system colors. Users should recognize their phone’s theme while keeping familiar alert actions easy to identify.

## What Changes

- Follow Android’s dynamic palette on Android 12 and later, including changes within the same light or dark mode.
- Use dynamic colors on every supported version. The app already requires Android 14.
- Theme surfaces, controls and event cards. Preserve alert action colors, calendar colors and notification light previews.
- Use the current primary accent when Android supplies no calendar color.

## Capabilities

### New Capabilities

### Modified Capabilities

- `alert-presentation` — Extend system appearance to dynamic colors across the app.
- `event-agenda` — Replace the teal-only fallback for missing calendar colors with the active primary accent.

## Impact

The shared Compose theme, event cards, screen-specific color uses and appearance tests are affected. The existing `alert-actions` color contract stays intact. No new preference, permission, backup field or scheduling change is needed.

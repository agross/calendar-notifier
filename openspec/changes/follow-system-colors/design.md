# Design

## Context

`MainActivity` and `RingActivity` share `CalendarTheme`. It selects two fixed schemes by system mode. Most components already consume theme roles, but `Hero` combines ink, mint, white and peach directly. The `teal` accessor already reads the primary role, including for calendars missing a provider color.

## Goals / Non-Goals

Keep one source of theme colors across both activities. Preserve the visual vocabulary of actions and calendar markers. Keep layout, action order, notification behavior and user settings unchanged. Android controls the notification shade.

## Decisions

1. Resolve the [Material 3 dynamic scheme](https://developer.android.com/develop/ui/compose/designsystems/material3#dynamic_color_schemes) in `CalendarTheme` with `LocalContext.current`, `isSystemInDarkTheme()` and `dynamicLightColorScheme` or `dynamicDarkColorScheme`. The app requires API 34, so every supported device provides dynamic colors. Remove both static palettes. Android already resolves wallpaper and user-selected colors. Sampling wallpaper would miss user overrides. Avoid caching by dark mode alone because palette changes can leave this flag unchanged.
2. Use `primaryContainer` with `onPrimaryContainer` for the event card and hints, and `primary` with `onPrimary` for the icon disc. Use paired surface and content roles for ordinary screens. Pairing colors avoids hard-coded white text on pale cards. Check tab selection contrast where neighboring surface tones are similar.
3. Keep alert fills, foregrounds and outlines independent of theme roles, including editor handles and previews. A theme can assign any hue to primary. Preserve provider markers and notification light samples as data. Give a missing-color marker a contrasting edge when it shares its background hue.

[Compare Iris, Lagoon and Terracotta in both modes](palettes.html). These example palettes illustrate role mapping. The selector belongs only to the mockup. Production colors come from Android. The examples illustrate a configured set of actions and do not prescribe labels, layout or new controls.

## Risks / Trade-offs

- A stale palette can survive a mode-independent system change. Test returning from system settings and opening a fresh full-screen alert.
- Device palettes vary. Compare theme roles against Android on the test device. Reserve exact color assertions for fixed actions and known provider values.
- Theme changes can leave a fixed accent on a secondary screen. Inspect both activities and exercise dialogs, selected tabs, hints and launch transitions in both modes.

# Tasks

## 1. Follow Android appearance

- [x] 1.1 Resolve dynamic light and dark schemes in `CalendarTheme` and test the selected roles against platform colors. All supported devices run API 34 or later.
- [x] 1.2 Apply paired theme roles to `Hero`, hints and other fixed decorative colors. Extend `ThemeTest` and check text, icons and selected tabs in contrasting schemes.

## 2. Preserve meaningful colors

- [x] 2.1 Verify calendar markers with and without a supplied color under two different primary accents. Extend provider or Compose tests to confirm only missing colors track the accent.
- [x] 2.2 Extend `ActionButtonsTest` and editor coverage to compare every category in light and dark palettes. Check preview, outlines, labels and drag handles against the existing action colors.

## 3. Check both activities

- [x] 3.1 Change the system palette without switching mode, then toggle dark mode. Verify the agenda, calendars, settings, dialogs, active alert and full-screen reminder follow both changes. Confirm the notification light preview retains its chosen color.
- [x] 3.2 Run unit and connected tests on the minimum supported Android version (API 34). No pre-31 devices are supported.

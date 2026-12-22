# Calendar Notifier

Calendar Notifier is a Kotlin and Jetpack Compose app for Android 14 and newer. It reads device calendars and repeats alerts until the configured end condition. Entries without an alert reminder stay silent, including all-day and recurring entries.

See the [behavior specifications](openspec/specs/) and [screen designs](docs/design/README.md).

## Build and install

Use JDK 17. Set `JAVA_HOME` to the JDK and `ANDROID_HOME` to an Android SDK containing the command-line tools. Put their `bin` directory on `PATH`. Android Studio and Docker are optional. No Docker images are used.

```sh
sdkmanager --sdk_root="$ANDROID_HOME" 'platforms;android-35' 'build-tools;35.0.0' 'platform-tools'
./gradlew assembleDebug testDebugUnitTest lintDebug
./gradlew installDebug
```

The last step needs a connected device or running emulator. The installable debug build is `app/build/outputs/apk/debug/app-debug.apk`. The application ID is `de.agross.calendar`. Release signing is not configured.

On the development Mac, run `source .tools/env` from the repository root to use the ignored project-local installation. The JDK is under `.tools/jdk/Contents/Home` and the SDK under `.tools/sdk`. Other checkouts can use a standard SDK and JDK installation.

| Tool | Version used |
| --- | --- |
| Eclipse Temurin, macOS ARM64 | 17.0.21.1 |
| Gradle wrapper / Android Gradle Plugin | 8.11.1 / 8.9.2 |
| Kotlin, Compose compiler and serialization plugins | 2.1.21 |
| Compose BOM / Activity Compose / kotlinx.serialization JSON | 2025.05.01 / 1.10.1 / 1.8.1 |
| Android command-line tools / platform-tools | 12.0 / 37.0.3 |
| Android SDK platform / build-tools | API 35 revision 2 / 35.0.0 |
| Minimum / target API | 34 / 35 |
| Android Emulator / Google APIs ARM64 system image | 37.3.10 / API 34 revision 14 |
| JUnit / AndroidX Test runner / rules | 4.13.2 / 1.6.2 / 1.6.1 |

## Android integration tests

Use a disposable emulator with no personal accounts. The tests grant calendar and notification permissions, create a temporary local calendar and post a test notification. Android instrumentation needs exclusive access to UI automation. End any active UI automation session before starting tests.

```sh
sdkmanager --sdk_root="$ANDROID_HOME" 'emulator' 'system-images;android-34;google_apis;arm64-v8a'
"$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager" create avd --name CalendarNotifier34 --device pixel_6 --package 'system-images;android-34;google_apis;arm64-v8a'
```

On Intel or AMD hosts, replace `arm64-v8a` with `x86_64`. Start the virtual device from Device Manager or the emulator CLI, then run `./gradlew connectedDebugAndroidTest`. The development Mac already has the `CalendarNotifier34` virtual device.

## First run and limitations

- Grant calendar and notification access. Phone state is optional and enables delaying alerts during calls. For precise delivery, open **Settings → Permissions → Alarms & reminders**. Without access Android can delay alarms. Full-screen alerts require separate access and depend on screen state and Android policy.
- Create and edit events, recurrences and reminders in your regular calendar app. Opening a calendar profile copies the defaults. **Use defaults again** restores inheritance. Calendar Notifier does not silence notifications from other calendar apps.
- Device entries need an alert or default reminder row. Email-only reminders do not qualify. The scheduler looks 33 days ahead and refreshes on calendar changes, lifecycle events and scheduled checks. Very long advance reminders may fall outside this window.
- Event rules are opt-in. Do Not Disturb rules require policy access. Airplane mode opens a system settings prompt because ordinary apps cannot toggle it. LED output depends on hardware and notification channel settings.
- **Backup & restore** exports unencrypted JSON through the system file picker. Protect the file as personal data. Profiles use device calendar IDs and ringtones use device references. Check both after moving to another phone. Active alerts and completion history stay out of exports.

## Local checks

Use the Node.js version in `.node-version`. Run `npm ci`, then `npm run validate:openspec`.
Run `actionlint` to check GitHub Actions workflows.

## GitHub Actions

CI validates OpenSpec on pull requests, pushes to `main` and `renovate/**`, and manual runs.
After a successful push build on `main`, CI creates a GitHub release with a commit-based changelog.
The tag is `0.<CI run number>.0`.

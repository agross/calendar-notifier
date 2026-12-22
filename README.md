# Calendar Notifier

Calendar Notifier is a Kotlin and Jetpack Compose app for Android 14 and newer. It reads device calendars and repeats alerts until the configured end condition. Entries without an alert reminder stay silent, including all-day and recurring entries.

<img src="docs/agenda.png" width="320" alt="Calendar Notifier agenda showing the next event and reminder times for three color-coded calendars">

See the [behavior specifications](openspec/specs/) and [screen designs](docs/design/README.md).

## License

Calendar Notifier is licensed under the [GNU Affero General Public License, version 3 only](LICENSE) (`AGPL-3.0-only`).
Third-party components retain their respective licenses.

## Build and install

Local builds use JDK 17 and CI uses JDK 25. Both target JVM 17. Set `JAVA_HOME` to the JDK and `ANDROID_HOME` to an Android SDK containing the command-line tools. Put their `bin` directory on `PATH`. Android Studio and Docker are optional. No Docker images are used.

```sh
sdkmanager --sdk_root="$ANDROID_HOME" 'platforms;android-37.1' 'build-tools;36.0.0' 'platform-tools'
./gradlew assembleDebug testDebugUnitTest lintDebug
./gradlew installDebug
```

The last step needs a connected device or running emulator. The installable debug build is `app/build/outputs/apk/debug/app-debug.apk`. The application ID is `de.therightstuff.calendar_notifier`. Local release builds are unsigned. GitHub Actions signs release APKs separately.

On the development Mac, run `source .tools/env` from the repository root to use the ignored project-local installation. The JDK is under `.tools/jdk/Contents/Home` and the SDK under `.tools/sdk`. Other checkouts can use a standard SDK and JDK installation.

| Tool | Version used |
| --- | --- |
| Eclipse Temurin, macOS ARM64 | 17.0.21.1 |
| Gradle wrapper / Android Gradle Plugin | 9.9.4 / 9.5.3 |
| Compose compiler and serialization plugins | 2.5.0 |
| Compose BOM / Activity Compose / kotlinx.serialization JSON | 2026.12.00 / 1.10.1 / 1.8.1 |
| Android command-line tools / platform-tools | 12.0 / 37.0.3 |
| Android SDK platform / build-tools | API 37.1 / 36.0.0 |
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
- Create and edit events, recurrences and reminders in your regular calendar app. Changing a calendar setting creates a separate profile. **Use defaults again** restores inheritance. Calendar Notifier does not silence notifications from other calendar apps.
- Device entries need an alert or default reminder row. Email-only reminders do not qualify. The scheduler looks 33 days ahead and refreshes on calendar changes, lifecycle events and scheduled checks. Very long advance reminders may fall outside this window.
- Event rules are opt-in. Do Not Disturb rules require policy access. Airplane mode opens a system settings prompt because ordinary apps cannot toggle it. LED output depends on hardware and notification channel settings.
- **Backup & restore** exports unencrypted JSON through the system file picker. Protect the file as personal data. Profiles use device calendar IDs and ringtones use device references. Check both after moving to another phone. Active alerts and completion history stay out of exports.

## Local checks

Use the Node.js version in `.node-version`. Run `npm ci`, then `npm run validate:openspec`.
Run `actionlint` to check GitHub Actions workflows.

## GitHub Actions

Pull requests, pushes to `main` and `renovate/**`, and manual runs validate OpenSpec, build debug and release APKs, run Android lint and JVM tests, and run instrumentation tests on an Android 14 Google APIs x86_64 emulator. Download the debug APK and reports from the workflow run.

Only successful pushes to `main` publish a GitHub release. The release includes a commit changelog, a signed APK and its SHA-256 checksum. The tag and APK version name are `0.<CI run number>.0`. The Android version code is the run number plus 15 to reserve the existing local build numbers.

Before the first push, configure these repository secrets under **Settings → Secrets and variables → Actions**. The publishing job fails before creating a release if signing is unavailable.

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded release keystore file |
| `ANDROID_STORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | Signing key alias |
| `ANDROID_KEY_PASSWORD` | Signing key password, which may match the keystore password |

### Set up release signing

Generate the key once outside the checkout. On the development Mac, run `source .tools/env` first. Choose a strong password when prompted and store it in a password manager.

```sh
(
  umask 077
  keytool -genkeypair -storetype PKCS12 \
    -keystore "$HOME/.android/calendar-notifier.p12" \
    -alias calendar-notifier -keyalg RSA -keysize 3072 \
    -validity 10000 -dname "CN=Calendar Notifier"
)
```

Once the GitHub repository exists, sign in with `gh auth login` if needed. Replace `OWNER` below. Enter the same password at both secret prompts for this PKCS12 keystore. The final command lists secret names without revealing values.

```sh
repo=OWNER/calendar-notifier
base64 < "$HOME/.android/calendar-notifier.p12" | gh secret set ANDROID_KEYSTORE_BASE64 --repo "$repo"
gh secret set ANDROID_KEY_ALIAS --repo "$repo" --body calendar-notifier
gh secret set ANDROID_STORE_PASSWORD --repo "$repo"
gh secret set ANDROID_KEY_PASSWORD --repo "$repo"
gh secret list --repo "$repo"
```

Keep a secure backup of the release key and reuse it for upgrades. A release signed with a different key cannot update the development build in place. Export settings before uninstalling that build.

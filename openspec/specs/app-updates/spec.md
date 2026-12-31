# App updates

## Purpose

Help people discover new Calendar Notifier releases and install verified updates with Android confirmation while keeping reminders independent of GitHub availability.

## Requirements

### Requirement: Automatic and manual checks
The app SHALL check the latest stable release of `agross/calendar-notifier` over HTTPS daily in the background, even while the app is closed, subject to Android scheduling and network availability. Users SHALL be able to check manually without resetting the daily schedule. Both triggers SHALL respect server retry deadlines and share any request already in progress. Requests SHALL omit calendar data, settings and personal identifiers.

#### Scenario: Daily check while closed
- **WHEN** the user launches the app for the first time
- **THEN** the app schedules one recurring check every 24 hours without delaying startup
- **AND** closing the app or rebooting the device preserves the schedule and reopening creates no duplicate
- **AND** a newer version found in the background appears the next time the user opens the main screen, even offline

#### Scenario: Android defers a check
- **WHEN** the device is offline or Android restricts background work across one or more scheduled checks
- **THEN** the app performs one check when conditions permit without replaying missed checks

#### Scenario: User requests a fresh check
- **WHEN** the user selects Check for updates before the daily interval ends and no server restriction applies
- **THEN** the app shows progress and starts a check or joins the active check
- **AND** the user sees the outcome of that request

#### Scenario: Reminder fires with the app closed
- **WHEN** a reminder becomes due while the main screen is closed
- **THEN** the reminder runs without initiating an update check

### Requirement: Daily update notification
A successful daily check that finds a newer eligible release SHALL post a single notification showing the version on a separate App updates channel when notifications are allowed. Tapping it SHALL open the main screen without starting a download. A successful daily check with no offer SHALL clear the notification. Manual checks alone, failed checks and checks skipped during backoff SHALL NOT post notifications.

#### Scenario: Daily check finds an update
- **WHEN** a daily check finds a newer eligible version and notifications are allowed
- **THEN** the app shows that version in one notification, replacing any previous update notification
- **AND** tapping it opens the app for review

#### Scenario: Cached update during backoff
- **WHEN** the daily job skips a request because of a server retry deadline
- **THEN** the cached offer does not trigger a notification

### Requirement: Release comparison and download
The app SHALL compare numeric version components in order, treating missing trailing components as zero. Only a newer stable release with a matching GitHub APK SHALL produce an update offer. The offer SHALL show the version, available release notes, a primary Download and install action and a separate direct APK fallback. Checking alone SHALL never download the APK, request installation access or launch the installer.

#### Scenario: Newer release includes a checksum
- **WHEN** the installed version is `0.99.0` and GitHub publishes stable `0.100.0` with `calendar-notifier-0.100.0.apk` and its `.sha256` file
- **THEN** the main screen offers `0.100.0` with both actions even if release notes are absent
- **AND** only choosing the fallback opens the APK's direct HTTPS download URL on GitHub

#### Scenario: Already current or ahead
- **WHEN** a manual check finds a stable version equal to or older than the installed version, including `0.15.0` against installed `0.15`
- **THEN** the app reports no newer release and removes any previous download offer

#### Scenario: Unusable release
- **WHEN** the response is malformed, describes a draft or prerelease, has an invalid version, or offers a newer version without a matching APK at the project's GitHub release URL
- **THEN** the app treats the check as unsuccessful and offers no link from that response

#### Scenario: No application can open the link
- **WHEN** Android cannot open the download URL
- **THEN** the app explains the problem inline and keeps the link available for another attempt

### Requirement: User-controlled in-app download
GitHub builds SHALL download the selected APK inside the app only on request, show progress and allow cancellation. Downloads SHALL leave calendars and reminders usable. The app SHALL discard incomplete files and never open the browser automatically.

#### Scenario: User starts and cancels a download
- **WHEN** the user chooses Download and install
- **THEN** the app shows progress for the selected release and a cancel action
- **AND** cancelling stops the transfer, removes partial files and returns to the offer without launching the installer

#### Scenario: Transfer fails
- **WHEN** the connection drops, a transfer stalls or the device runs out of storage
- **THEN** the app stops the transfer within a bounded time, explains the failure and offers a fresh attempt or the browser fallback
- **AND** no incomplete download reaches the installer

### Requirement: APK verification
Before handing an APK to Android, the app SHALL verify its SHA-256 against the selected release's checksum, validate its signature against the installed signer, match the installed package name and selected version, and require a higher version code. Failed verification SHALL block installation and discard the file.

#### Scenario: Verification cannot establish a valid update
- **WHEN** the checksum is missing, malformed or mismatched, the APK is invalid, or any identity or version check fails
- **THEN** the app explains why it cannot verify the update and offers a fresh check
- **AND** it neither starts installation nor suggests bypassing the failed verification through the browser

### Requirement: Android installation confirmation
The app SHALL request installation access only as part of a user-initiated update. It SHALL require Android's installation confirmation for every verified update and preserve the current installation if the user declines or installation fails.

#### Scenario: Installation access is unavailable
- **WHEN** an update is available for download and Android does not allow Calendar Notifier to request installation
- **THEN** the offer explains the required access and shows Open installation settings before any download attempt
- **AND** choosing it opens the app-specific system setting where available
- **AND** granting access hides the button without starting a download unless the user already chose Download and install
- **AND** it rechecks access on return and leaves retry and the browser fallback available if access is denied

#### Scenario: User approves a verified update
- **WHEN** verification succeeds and installation access is granted
- **THEN** Android prompts the user to confirm the update
- **AND** after successful installation the next launch retains settings and removes the offer for the installed version

#### Scenario: Installation is cancelled or fails
- **WHEN** the user cancels the Android prompt or Android reports an installation failure
- **THEN** the app clears temporary files, distinguishes cancellation from failure and explains any failure
- **AND** it waits for an explicit retry before making another installation request

### Requirement: Recovery from failed checks
Checks SHALL finish within a finite timeout and leave calendar access, scheduling and alert delivery available throughout. A failure SHALL never count as confirmation that the app is current. The app SHALL avoid immediate automatic retries and allow users to retry manually once any server restriction expires.

#### Scenario: Automatic check fails offline
- **WHEN** an automatic check fails because the device is offline, DNS or TLS fails, the request times out or GitHub returns an error
- **THEN** the app ends progress without an interrupting dialog or notification
- **AND** any previously confirmed newer version remains marked as last known only while it exceeds the installed version

#### Scenario: Manual check fails and connectivity returns
- **WHEN** a manual check fails
- **THEN** the app shows a brief inline failure message and a retry action
- **AND** a successful retry replaces the failure and any stale result with the current result

#### Scenario: GitHub limits requests
- **WHEN** GitHub specifies a retry delay or rate limit reset time
- **THEN** the app suppresses both manual and automatic requests until the deadline, including across restarts
- **AND** the manual check control indicates when the user can try again

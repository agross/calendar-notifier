#!/usr/bin/env bash
set -euo pipefail

# A fresh CI emulator may still be indexing its built-in sounds at boot.
[[ ${GITHUB_ACTIONS:-} == true && $(adb get-serialno) == emulator-* ]]
for attempt in {1..30}; do
    tone=$(adb shell content query --uri content://media/internal/audio/media \
        --projection _id --where is_notification=1 | sed -n '1s/^Row: 0 _id=\([0-9]*\).*/\1/p')
    if [[ -n "$tone" ]]; then break; fi
    echo "Waiting for Android notification sounds ($attempt/30)"
    sleep 2
done
: "${tone:?No notification sounds available on the emulator}"
adb shell settings put system notification_sound "content://media/internal/audio/media/$tone"

if ! ./gradlew --stacktrace connectedDebugAndroidTest; then
    adb logcat -d -t 2000 Calendar:W MediaPlayer:W MediaPlayerNative:W AudioTrack:W '*:S'
    exit 1
fi

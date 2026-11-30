#!/usr/bin/env bash
# Exercise model download failure and retry on a disposable Android emulator.
set -euo pipefail

sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}
adb="$sdk/platform-tools/adb"
avdmanager="$sdk/cmdline-tools/latest/bin/avdmanager"
emulator="$sdk/emulator/emulator"
apk="$(cd "$(dirname "$0")/.." && pwd)/app/build/outputs/apk/debug/app-debug.apk"
port=${IYH_TEST_EMULATOR_PORT:-5560}
serial="emulator-$port"
image='system-images;android-35;google_apis;arm64-v8a'
avd_name="IYH_Recovery_$$"
test_avd_home=$(mktemp -d "${TMPDIR:-/tmp/}iyh-avd.XXXXXXXX")
emulator_pid=''

cleanup() {
    if [[ -n "$emulator_pid" ]]; then
        kill "$emulator_pid" 2>/dev/null || true
        wait "$emulator_pid" 2>/dev/null || true
    fi
    rm -rf "$test_avd_home"
}
trap cleanup EXIT

if "$adb" devices | awk 'NR > 1 {print $1}' | grep -Fxq "$serial"; then
    echo "Emulator port $port is already in use." >&2
    exit 1
fi
if [[ ! -f "$apk" ]]; then
    echo "Build the debug APK before running this test." >&2
    exit 1
fi
export ANDROID_AVD_HOME="$test_avd_home"
printf 'no\n' | "$avdmanager" create avd -n "$avd_name" -k "$image" -d pixel_6 >/dev/null
"$emulator" -avd "$avd_name" -port "$port" -no-window -no-audio -no-snapshot -gpu swiftshader_indirect >"$test_avd_home/emulator.log" 2>&1 &
emulator_pid=$!

wait_for_boot() {
    local end=$((SECONDS + 180))
    while (( SECONDS < end )); do
        if [[ $("$adb" -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r') == 1 ]]; then return 0; fi
        if ! kill -0 "$emulator_pid" 2>/dev/null; then cat "$test_avd_home/emulator.log" >&2; return 1; fi
        sleep 2
    done
    echo "Emulator did not boot in time." >&2
    return 1
}

wait_for_text() {
    local text=$1 end=$((SECONDS + $2))
    while (( SECONDS < end )); do
        "$adb" -s "$serial" shell uiautomator dump /sdcard/recovery-test.xml >/dev/null 2>&1 || true
        "$adb" -s "$serial" shell cat /sdcard/recovery-test.xml >"$test_avd_home/ui.xml" 2>/dev/null || true
        if grep -Fq "$text" "$test_avd_home/ui.xml"; then return 0; fi
        sleep 2
    done
    echo "Timed out waiting for: $text" >&2
    cat "$test_avd_home/ui.xml" >&2
    return 1
}

wait_for_boot
"$adb" -s "$serial" shell cmd connectivity airplane-mode enable
"$adb" -s "$serial" shell svc wifi disable
"$adb" -s "$serial" install -r "$apk" >/dev/null
"$adb" -s "$serial" shell am start -n com.inyourhand/.MainActivity >/dev/null
wait_for_text 'Retry download' 60
"$adb" -s "$serial" shell cmd connectivity airplane-mode disable
"$adb" -s "$serial" shell svc wifi enable
coordinates=$(python3 - "$test_avd_home/ui.xml" <<'PY'
import re
import sys
import xml.etree.ElementTree as ET
for node in ET.parse(sys.argv[1]).iter('node'):
    if node.get('text') == 'Retry download':
        x1, y1, x2, y2 = map(int, re.findall(r'\d+', node.get('bounds', '')))
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
else:
    raise SystemExit('Retry button not found')
PY
)
# The coordinates are generated from Android's UI hierarchy.
read -r x y <<< "$coordinates"
"$adb" -s "$serial" shell input tap "$x" "$y"
wait_for_text 'Draw a letter. Scribble to delete.' 90
"$adb" -s "$serial" shell cmd connectivity airplane-mode enable
"$adb" -s "$serial" shell svc wifi disable
"$adb" -s "$serial" shell am force-stop com.inyourhand
"$adb" -s "$serial" shell am start -n com.inyourhand/.MainActivity >/dev/null
wait_for_text 'Draw a letter. Scribble to delete.' 30
echo 'PASS: offline download exposes retry, reconnecting succeeds, and the installed model works offline.'

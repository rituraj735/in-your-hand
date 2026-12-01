#!/usr/bin/env bash
# Exercise calibration and both switch directions using only a specified Android emulator.
set -euo pipefail
serial="${IYH_EMULATOR_SERIAL:-emulator-5554}"
case "$serial" in emulator-*) ;; *) echo "Use an emulator serial, not a physical phone." >&2; exit 1 ;; esac
adb_bin="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
log_file=$(mktemp "${TMPDIR:-/tmp}/iyh-hand-test.XXXXXX")
original=$($adb_bin -s "$serial" emu sensor get acceleration | tr -d '\r' | sed -n 's/^acceleration = //p')
if [[ -z "$original" ]]; then echo "Unable to read emulator acceleration." >&2; exit 1; fi
cleanup() {
  "$adb_bin" -s "$serial" emu sensor set acceleration "$original" >/dev/null || true
  rm -f "$log_file"
}
trap cleanup EXIT
"$adb_bin" -s "$serial" install -r app/build/outputs/apk/debug/app-debug.apk
"$adb_bin" -s "$serial" install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
"$adb_bin" -s "$serial" emu sensor set acceleration -4:8.9:0.8 >/dev/null
"$adb_bin" -s "$serial" shell am instrument -r -w -e iyh_sensor_test true -e class com.inyourhand.HandCalibrationFlowTest com.inyourhand.test/androidx.test.runner.AndroidJUnitRunner >"$log_file" 2>&1 &
runner_pid=$!
failed=false
for phase in right_calibration left_switch right_switch; do
  found=false
  for ((attempt = 0; attempt < 160; attempt++)); do
    if grep -q "iyh_phase=$phase" "$log_file"; then found=true; break; fi
    if ! kill -0 "$runner_pid" 2>/dev/null; then break; fi
    sleep 0.25
  done
  if [[ "$found" != true ]]; then echo "Missing calibration phase: $phase" >&2; failed=true; break; fi
  case "$phase" in
    right_calibration|right_switch) "$adb_bin" -s "$serial" emu sensor set acceleration 4:8.9:0.8 >/dev/null ;;
    left_switch) "$adb_bin" -s "$serial" emu sensor set acceleration -4:8.9:0.8 >/dev/null ;;
  esac
done
wait "$runner_pid" || failed=true
cat "$log_file"
if [[ "$failed" == true ]] || ! grep -q 'OK (1 test)' "$log_file"; then exit 1; fi

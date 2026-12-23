#!/usr/bin/env bash
# Runs inside reactivecircus/android-emulator-runner, on the booted emulator.
# The action executes the `script:` block line by line, each line in its own
# shell, so shell variables do NOT survive between lines. Everything therefore
# lives here, in one real script.
set -x

PKG=com.qirshak.app
mkdir -p shots
rm -rf e2e/generated
mkdir -p e2e/generated

ls -l apk
APK=$(ls apk/*.apk | head -1)
echo "installing $APK"

adb shell settings put global verifier_verify_adb_installs 0 || true
adb install -r -t "$APK"
adb shell pm list packages | grep -i qirshak || true
adb shell dumpsys package "$PKG" | grep -i versionName || true

# Pre-grant the runtime permissions the welcome screen asks for, so a system
# dialog does not sit in front of the first screen and hide a real failure.
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS || true
adb shell pm grant "$PKG" android.permission.READ_CALENDAR || true
adb shell pm grant "$PKG" android.permission.WRITE_CALENDAR || true
adb shell appops set "$PKG" SCHEDULE_EXACT_ALARM allow || true

adb shell settings put global window_animation_scale 0 || true
adb shell settings put global transition_animation_scale 0 || true
adb shell settings put global animator_duration_scale 0 || true

# The emulator's own launcher is slow to start on a shared runner and throws
# "Pixel Launcher isn't responding" in front of the app. That dialog is not the
# app's problem, and it hid every flow on the first run: switch the system error
# dialogs off, and still dismiss one if it appears.
adb shell settings put global hide_error_dialogs 1 || true
dismiss_dialogs() {
  adb shell uiautomator dump /sdcard/ui_dialog.xml >/dev/null 2>&1 || return 0
  adb shell cat /sdcard/ui_dialog.xml > /tmp/ui_dialog.xml 2>/dev/null || return 0
  python3 - /tmp/ui_dialog.xml <<'PY' || true
import re, subprocess, sys
try:
    xml = open(sys.argv[1], encoding="utf-8", errors="ignore").read()
except OSError:
    sys.exit(0)
if "responding" not in xml and "has stopped" not in xml:
    sys.exit(0)
for label in ("Wait", "Close app", "OK"):
    m = re.search(r'text="%s"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"' % re.escape(label), xml)
    if m:
        x = (int(m.group(1)) + int(m.group(3))) // 2
        y = (int(m.group(2)) + int(m.group(4))) // 2
        subprocess.run(["adb", "shell", "input", "tap", str(x), str(y)], check=False)
        print("dismissed a system dialog:", label)
        break
PY
}

# Let the device settle after boot before the first flow.
for i in $(seq 1 30); do
  [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && break
  sleep 2
done
sleep 10
dismiss_dialogs

# Split the single readable suite file into one flow per "# @flow <name>" block.
if [ -f e2e/flows.yaml ]; then
  awk '/^# @flow /{name=$3; f="e2e/generated/" name ".yaml"; next} {if (f!="") print >> f}' e2e/flows.yaml
fi
# Shared steps live in generated/helpers/ so the run loop never treats them as flows.
mkdir -p e2e/generated/helpers
cat > e2e/generated/helpers/dismiss_intro.yaml <<'HELPER'
# The app explains each feature once, in a dialog. This closes it when it is there
# and does nothing when it is not.
- tapOn:
    id: "feature_intro_ok_.*"
    optional: true
HELPER
ls -l e2e/generated e2e/generated/helpers

echo "flow,status,note" > shots/summary.csv
for f in e2e/generated/*.yaml; do
  [ -e "$f" ] || continue
  n=$(basename "$f" .yaml)
  mkdir -p "shots/$n"
  dismiss_dialogs
  EXTRA=""
  if maestro test --help 2>&1 | grep -q -- "--test-output-dir"; then
    EXTRA="--test-output-dir shots/$n"
  fi
  # اللوج الكامل لكل فلو على ملف، عشان لما مايسترو يموت من غير ما يطبع أي حاجة
  # (زي ما حصل في 08_settings في رن ٢٥٠) يبقى فيه أثر نقراه في الـartifact.
  if maestro test "$f" $EXTRA > "shots/${n}-maestro.log" 2>&1; then
    echo "$n,PASS," >> shots/summary.csv
  else
    echo "$n,FAIL,see shots/${n}-maestro.log" >> shots/summary.csv
    echo "--- maestro output for $n (tail) ---"
    tail -n 40 "shots/${n}-maestro.log" || true
    echo "--- memory ---"
    free -m || true
    echo "--- kernel messages (tail) ---"
    adb shell dmesg 2>/dev/null | tail -n 15 || true
  fi
  # A screenshot and the accessibility tree after every flow: a state that the
  # flow itself did not capture still survives in the artifact.
  adb exec-out screencap -p > "shots/${n}-final.png" || true
  adb shell uiautomator dump "/sdcard/ui_${n}.xml" >/dev/null 2>&1 || true
  adb pull "/sdcard/ui_${n}.xml" "shots/${n}-ui.xml" >/dev/null 2>&1 || true
  # A crash dialog in front of the app is a failure of the flow, not a pass.
  if adb shell dumpsys window windows 2>/dev/null | grep -qi "Application Error\|is not responding"; then
    echo "$n,FAIL,crash or ANR dialog on screen" >> shots/summary.csv
    adb exec-out screencap -p > "shots/${n}-crash.png" || true
  fi
done

echo "===== SUMMARY ====="
cat shots/summary.csv
adb logcat -d > shots/logcat.txt || true
ls -la shots

# The flows are the gate: a red flow makes the job red, exactly like a red unit test.
if grep -q ',FAIL,' shots/summary.csv; then
  echo "at least one flow failed; see shots/summary.csv and the per-flow logs"
  exit 1
fi

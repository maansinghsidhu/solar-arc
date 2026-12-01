#!/usr/bin/env bash
set -euo pipefail

mkdir -p maestro-artifacts

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
echo "Installing $APK..."
adb install -r "$APK"

# Dismiss any cold-boot System UI ANR dialogs before running flows
adb shell settings put secure anr_show_background 0 || true
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
FLOWS=$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \) 2>/dev/null | sort || true)
if [ -n "$FLOWS" ]; then
  for flow in $FLOWS; do
    flow_name=$(basename "$flow" .yaml)
    echo "=== Running Maestro flow: $flow_name ==="
    adb wait-for-device
    FLOW_EXIT=0
    MAESTRO_NO_ANALYTICS=1 maestro test "$flow" \
      --format junit \
      --output "maestro-artifacts/report-${flow_name}.xml" \
      --debug-output "maestro-artifacts/debug/${flow_name}" || FLOW_EXIT=$?
    if [ "$FLOW_EXIT" -ne 0 ]; then
      echo "Flow FAILED: $flow_name (exit $FLOW_EXIT)"
      MAESTRO_EXIT=1
    else
      echo "Flow PASSED: $flow_name"
    fi
    sleep 2
  done
else
  echo "No .maestro/*.yaml flows found; capturing launch screenshot only."
  adb shell monkey -p io.appfactory.solararc -c android.intent.category.LAUNCHER 1
  sleep 4
fi

find . -maxdepth 1 -name '*.png' -exec mv -f {} maestro-artifacts/ \; 2>/dev/null || true
find maestro-artifacts/debug -name '*.png' -exec cp -f {} maestro-artifacts/ \; 2>/dev/null || true
adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

exit "$MAESTRO_EXIT"

#!/usr/bin/env bash
set -euo pipefail

APP_ID="io.appfactory.solararc"
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)

mkdir -p maestro-artifacts maestro-artifacts/buttons maestro-artifacts/i18n maestro-artifacts/debug

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
echo "Installing $APK..."
adb install -r "$APK"

# Dismiss any cold-boot System UI ANR dialogs before running flows
adb shell settings put secure show_first_crash_dialog 0 || true
adb shell settings put global anr_show_background 0 || true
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
  adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1
  sleep 4
fi

# Collect button screenshots written by Maestro (from cwd, .maestro, debug-output, or ~/.maestro/tests)
find . .maestro maestro-artifacts/debug "$HOME/.maestro" -type f -name '[0-9][0-9]_*.png' \
  ! -path './maestro-artifacts/i18n/*' ! -path './maestro-artifacts/buttons/*' \
  -exec cp -f {} maestro-artifacts/buttons/ \; 2>/dev/null || true
find . -maxdepth 1 -name '*.png' ! -name 'final-screen.png' -exec mv -f {} maestro-artifacts/buttons/ \; 2>/dev/null || true
adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# 13-Language Real Emulator Screenshot Sweep
echo "=== Starting 13-Language Emulator Screenshot Sweep ==="
adb shell pm clear "$APP_ID" || true
adb logcat -c || true

find_tab_settings_coords() {
  adb shell uiautomator dump /sdcard/uidump.xml >/dev/null 2>&1 || true
  adb pull /sdcard/uidump.xml /tmp/uidump.xml >/dev/null 2>&1 || true
  python3 - <<'PYEOF'
import re, xml.etree.ElementTree as ET
try:
    tree = ET.parse('/tmp/uidump.xml')
    for node in tree.iter('node'):
        if node.attrib.get('resource-id') == 'tab_settings':
            b = node.attrib.get('bounds', '')
            m = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', b)
            if m:
                x1, y1, x2, y2 = map(int, m.groups())
                print(f"{(x1 + x2) // 2} {(y1 + y2) // 2}")
                raise SystemExit(0)
except Exception:
    pass
print("")
PYEOF
}

for LOCALE in "${LOCALES[@]}"; do
  echo "--- Locale sweep: $LOCALE ---"
  adb logcat -c || true
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb shell am force-stop "$APP_ID"
  adb shell am start -W -n "${APP_ID}/.MainActivity" >/dev/null
  sleep 3

  # Wait briefly if Today Observatory still settling
  TAB_COORDS=""
  for _ in 1 2 3 4; do
    TAB_COORDS=$(find_tab_settings_coords)
    if [ -n "$TAB_COORDS" ]; then
      break
    fi
    sleep 1
  done

  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_today.png"

  if [ -n "$TAB_COORDS" ]; then
    read -r TX TY <<< "$TAB_COORDS"
    adb shell input tap "$TX" "$TY"
    sleep 2
  else
    echo "WARNING: Could not locate tab_settings for $LOCALE; tapping fallback"
    adb shell input tap 940 2260
    sleep 2
  fi
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"

  if adb logcat -d | grep -q "FATAL EXCEPTION"; then
    echo "ERROR: FATAL EXCEPTION detected in logcat for locale $LOCALE!"
    adb logcat -d | grep -A 25 "FATAL EXCEPTION" || true
    MAESTRO_EXIT=1
  fi
done

adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

# Generate Contact Sheets (buttons_contact_sheet.png and i18n_contact_sheet.png)
echo "=== Generating Contact Sheets ==="
python3 -c "import PIL" 2>/dev/null || python3 -m pip install --quiet pillow
python3 - <<'PYEOF'
import pathlib
from PIL import Image, ImageDraw, ImageFont

def build_sheet(paths, out_path, cols=4, thumb_w=360, thumb_h=780):
    if not paths:
        print(f"No images for {out_path}")
        return
    rows = (len(paths) + cols - 1) // cols
    pad = 16
    label_h = 34
    cell_w = thumb_w + pad
    cell_h = thumb_h + label_h + pad
    sheet = Image.new("RGB", (cols * cell_w + pad, rows * cell_h + pad), (15, 20, 34))
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default()

    for idx, p in enumerate(paths):
        r, c = divmod(idx, cols)
        x = pad + c * cell_w
        y = pad + r * cell_h
        try:
            with Image.open(p) as im:
                im = im.convert("RGB")
                im.thumbnail((thumb_w, thumb_h), Image.Resampling.LANCZOS)
                sheet.paste(im, (x, y + label_h))
        except Exception as exc:
            draw.text((x + 8, y + label_h + 20), f"ERR: {exc}", fill=(255, 100, 100), font=font)
        draw.text((x + 4, y + 8), p.name, fill=(245, 196, 81), font=font)

    sheet.save(out_path, optimize=True)
    print(f"Saved {out_path} ({len(paths)} images)")

btn_dir = pathlib.Path("maestro-artifacts/buttons")
btn_imgs = sorted(btn_dir.glob("*.png"))
build_sheet(btn_imgs, pathlib.Path("maestro-artifacts/buttons_contact_sheet.png"), cols=4)

locales = ["en", "es", "pt-BR", "fr", "de", "it", "ja", "ko", "zh-CN", "hi", "id", "tr", "ar"]
i18n_dir = pathlib.Path("maestro-artifacts/i18n")
i18n_imgs = []
for loc in locales:
    for suffix in ("01_today.png", "02_settings.png"):
        cand = i18n_dir / f"{loc}_{suffix}"
        if cand.exists():
            i18n_imgs.append(cand)
build_sheet(i18n_imgs, pathlib.Path("maestro-artifacts/i18n_contact_sheet.png"), cols=4)
PYEOF

BTN_COUNT=$(ls -1 maestro-artifacts/buttons/*.png 2>/dev/null | wc -l)
I18N_COUNT=$(ls -1 maestro-artifacts/i18n/*.png 2>/dev/null | wc -l)
echo "Button screenshots count: $BTN_COUNT"
echo "i18n screenshots count: $I18N_COUNT"
if [ "$BTN_COUNT" -eq 0 ]; then
  echo "ERROR: Expected button screenshots in maestro-artifacts/buttons/, found 0!"
  find . "$HOME/.maestro" -name '*.png' 2>/dev/null || true
  MAESTRO_EXIT=1
fi

exit "$MAESTRO_EXIT"

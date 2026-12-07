#!/usr/bin/env bash
set -euo pipefail

mkdir -p artifacts/screenshots
adb logcat -c
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.acnesia.styleverse/.MainActivity
sleep 8
if adb logcat -d -t 3000 | grep -q "FATAL EXCEPTION"; then
  adb logcat -d -t 3000
  exit 1
fi

capture() {
  local name="$1"
  adb shell screencap -p "/sdcard/$name.png"
  adb pull "/sdcard/$name.png" "artifacts/screenshots/$name.png" >/dev/null
}

tap_text() {
  local target="$1"
  adb shell uiautomator dump /sdcard/styleverse-window.xml >/dev/null
  adb pull /sdcard/styleverse-window.xml artifacts/styleverse-window.xml >/dev/null
  local bounds
  bounds="$(python3 - "$target" artifacts/styleverse-window.xml <<'PY'
import sys, xml.etree.ElementTree as ET
target, filename = sys.argv[1:]
root = ET.parse(filename).getroot()
for node in root.iter('node'):
    if node.attrib.get('text') == target:
        value = node.attrib.get('bounds', '')
        if value:
            print(value)
            break
PY
)"
  if [[ -z "$bounds" ]]; then
    echo "Accessible control not found: $target" >&2
    cat artifacts/styleverse-window.xml >&2
    exit 1
  fi
  local x y
  read -r x y < <(python3 - "$bounds" <<'PY'
import re, sys
nums = [int(value) for value in re.findall(r'\d+', sys.argv[1])]
print((nums[0] + nums[2]) // 2, (nums[1] + nums[3]) // 2)
PY
)
  adb shell input tap "$x" "$y"
  sleep 2
}

capture 01-bienvenue
adb shell uiautomator dump /sdcard/styleverse-window.xml >/dev/null
adb pull /sdcard/styleverse-window.xml artifacts/styleverse-window.xml >/dev/null
grep -q "Bienvenue dans StyleVerse" artifacts/styleverse-window.xml
tap_text "Commencer hors ligne"
capture 02-accueil
tap_text "Dressing"
capture 03-dressing
tap_text "Styliste"
capture 04-styliste
tap_text "Looks"
capture 05-looks
tap_text "Profil"
capture 06-profil
adb shell uiautomator dump /sdcard/styleverse-window.xml >/dev/null
adb pull /sdcard/styleverse-window.xml artifacts/styleverse-window.xml >/dev/null
grep -q "TON COMPTE LOCAL" artifacts/styleverse-window.xml

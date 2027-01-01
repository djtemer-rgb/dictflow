#!/bin/bash
# Dedicated API 36 test AVD, 1080x2340 @420, Settings search open, empty,
# 24dp bubble at default location, auto mode, debug fixture as described in README.
set -eu
case "${ANDROID_SERIAL:-}" in emulator-*) ;; *) echo "Use a test emulator";exit 1;; esac
adb shell dumpsys window | grep mCurrentFocus | grep -q 'settings.intelligence.*SearchActivity'
adb shell run-as studio.t3mer.dictflow.test ls files/qa.pcm >/dev/null
tap(){ adb shell input tap "$1" "$2"; }
tap 892 622
sleep 2.45
if [ "$1" = pause ]; then tap 900 717; sleep .6; fi
adb shell input keyevent 67 67 67 67 67 67 67
adb shell input text 'DictFlow.'
adb shell input keyevent 122
if [ "$1" = pause ]; then sleep .7; tap 900 717; fi
sleep 4.65
adb shell input keyevent 123
sleep 6
adb shell uiautomator dump /data/local/tmp/df.xml >/dev/null
adb exec-out cat /data/local/tmp/df.xml | python3 -c 'import sys,xml.etree.ElementTree as ET
t=next(v.get("text") for v in ET.parse(sys.stdin).iter("node") if v.get("class")=="android.widget.EditText")
print(t)
assert t.count("DictFlow")==1 and "погода" not in t and t.index("Please open")<t.index("DictFlow")<t.index("Завтра") and "в парк" in t'

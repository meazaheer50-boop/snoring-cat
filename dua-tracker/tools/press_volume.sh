#!/bin/sh
# UI test helper, run on the computer beside the emulator. When the test asks (by creating the file
# below), presses the emulated hardware volume-down key four times, then removes the file.
ask=/data/local/tmp/press_volume
i=0
while [ $i -lt 900 ]; do
  if adb shell "[ -e $ask ] && echo yes" 2>/dev/null | grep -q yes; then
    adb shell getevent -pl | grep -E "add device|name|VOLUME"
    (timeout 12 adb shell getevent -lt > ../getevent.txt 2>&1 &)
    sleep 1
    for n in 1 2 3 4; do
      adb emu event send EV_KEY:KEY_VOLUMEDOWN:1 EV_SYN:0:0
      sleep 0.1
      adb emu event send EV_KEY:KEY_VOLUMEDOWN:0 EV_SYN:0:0
      sleep 0.5
    done
    sleep 2
    adb shell dumpsys media_session | grep -A40 "Sessions Stack" | head -24
    adb shell dumpsys audio | grep -iE "volume|adjust" | tail -15
    adb logcat -d | grep -iE "ZikrCounter|MediaSessionService|WindowManager.*(key|intercept)" | tail -30
    adb shell rm -f $ask
    sleep 10
    cat ../getevent.txt
    exit 0
  fi
  sleep 1
  i=$((i + 1))
done

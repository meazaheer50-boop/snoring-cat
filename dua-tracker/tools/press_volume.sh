#!/bin/sh
# UI test helper, run on the computer beside the emulator. When the test asks (by creating the file
# below), presses the emulated hardware volume-down key four times, then removes the file.
ask=/data/local/tmp/press_volume
i=0
while [ $i -lt 900 ]; do
  if adb shell "[ -e $ask ] && echo yes" 2>/dev/null | grep -q yes; then
    for n in 1 2 3 4; do
      adb emu event send 1:114:1 0:0:0
      sleep 0.1
      adb emu event send 1:114:0 0:0:0
      sleep 0.5
    done
    adb shell rm -f $ask
    exit 0
  fi
  sleep 1
  i=$((i + 1))
done

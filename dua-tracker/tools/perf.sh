#!/bin/sh
# Switches tabs again and again and prints how long the frames took. Usage: perf.sh <apk> <name>
P=com.dailydua.tracker
adb uninstall $P >/dev/null 2>&1
adb install "$1" >/dev/null
adb shell appops set --uid $P MANAGE_EXTERNAL_STORAGE allow
adb shell cmd package compile -m speed -f $P >/dev/null
adb shell am start -n $P/.MainActivity >/dev/null
sleep 14
adb shell input tap 818 1589   # Got it
sleep 3
for round in warm 1 2 3; do
  adb shell dumpsys gfxinfo $P reset >/dev/null
  for i in 1 2 3 4 5; do
    for x in 980 100 470 100; do adb shell input tap $x 2160; sleep 0.8; done
  done
  echo "== $2 round $round"
  adb shell dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|50th percentile|90th percentile|95th percentile|99th percentile" | head -6
done
adb shell input tap 980 2160; sleep 2
adb exec-out screencap -p > "../perf_$2.png"

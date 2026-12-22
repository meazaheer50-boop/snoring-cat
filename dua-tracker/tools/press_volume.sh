#!/bin/sh
# UI test helper, run on the computer beside the emulator (after `adb root`). When the test asks (by
# creating the file below), presses the hardware volume-down key four times, then removes the file.
ask=/data/local/tmp/press_volume
i=0
while [ $i -lt 900 ]; do
  if adb shell "[ -e $ask ] && echo yes" 2>/dev/null | grep -q yes; then
    node=$(adb shell getevent -pl | awk '/add device/{d=$4} /KEY_VOLUMEDOWN/{print d; exit}' | tr -d '\r')
    echo "volume key on $node"
    adb shell cmd media_session volume --stream 3 --get | grep -i "volume is"
    for n in 1 2 3 4; do
      adb shell "sendevent $node 1 114 1; sendevent $node 0 0 0; sleep 0.1; sendevent $node 1 114 0; sendevent $node 0 0 0"
      sleep 0.5
    done
    sleep 1
    adb shell cmd media_session volume --stream 3 --get | grep -i "volume is"
    adb logcat -d | grep "MediaSessionService: Adjusting" | tail -8
    adb shell rm -f $ask
    exit 0
  fi
  sleep 1
  i=$((i + 1))
done

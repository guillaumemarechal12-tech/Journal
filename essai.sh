P=be.guillaume.journal
exec > >(tee sortie.txt) 2>&1
cap(){ adb exec-out screencap -p > $1.png; }
tap(){ adb shell input tap $1 $2; sleep 2; }
lance(){ adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 6; }
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
lance; sleep 15; adb shell am force-stop $P; sleep 2; lance; sleep 6; tap 110 640; sleep 2; tap 400 800; sleep 4
adb shell input text "Force%slundi%spuis%scourse"; sleep 3; cap 1
adb shell input swipe 100 500 100 500 3600; sleep 1; cap 2
adb shell input swipe 470 500 470 500 900; sleep 1; cap 3
adb shell input swipe 470 500 470 500 3600; sleep 1; cap 4
adb shell input keyevent BACK; sleep 1; cap 5
tap 90 500; cap 6
adb shell am force-stop $P; sleep 1; lance; cap 7; tap 110 640; cap 8
adb logcat -d | grep -E "FATAL|CONSOLE" | tail
exit 0

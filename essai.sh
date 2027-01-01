P=be.guillaume.journal
exec > >(tee sortie.txt) 2>&1
cap(){ adb exec-out screencap -p > $1.png; }
tap(){ adb shell input tap $1 $2; sleep 2; }
lance(){ adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 6; }
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
lance; tap 110 640; tap 400 800; sleep 2
adb shell input text "Force%slundi%spuis%scourse"; sleep 3; cap 1
adb shell input swipe 100 500 100 500 3500; sleep 2; cap 2
adb shell input keyevent BACK; sleep 2; cap 3
adb shell am force-stop $P; sleep 1; lance; tap 110 640; cap 4
adb shell input motionevent DOWN 1040 1240; sleep 1; adb shell input motionevent MOVE 1040 1330; sleep 1; cap 5; adb shell input motionevent UP 1040 1330; sleep 1
adb shell input keyevent BACK; sleep 1; adb shell input keyevent BACK; sleep 2
tap 826 187; cap 6; tap 220 2250; sleep 3; cap 7
adb shell input keyevent BACK; sleep 2; cap 8
adb logcat -d | grep -E "FATAL|CONSOLE" | tail
exit 0

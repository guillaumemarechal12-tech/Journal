P=be.guillaume.journal
exec > >(tee sortie.txt) 2>&1
cap(){ adb exec-out screencap -p > $1.png; }
# centre d'un élément d'après son texte
pos(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | python3 -c "
import sys,re
t=sys.argv[1]
for n in re.findall(r'<node[^>]*>',sys.stdin.read()):
    a=dict(re.findall(r'([\w-]+)=\"([^\"]*)\"',n))
    if t in (a.get('text'),a.get('content-desc')):
        x,y,X,Y=map(int,re.findall(r'\d+',a['bounds']));print((x+X)//2,(y+Y)//2);break" "$1"; }
tap(){ p=$(pos "$1"); echo "tap $1 -> $p"; [ -n "$p" ] && adb shell input tap $p; sleep 2; }
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
adb shell am start -W -n $P/.MainActivity; sleep 8; cap 1
tap Sports; adb shell input tap 400 700; sleep 2
adb shell input text "Lundi%sforce%smardi%scourse"; sleep 3; cap 2
# appui long de 3,3 s sur un mot du texte
adb shell input swipe 150 412 150 412 3400; sleep 2; cap 3
adb shell input keyevent BACK; sleep 1; adb shell am force-stop $P; sleep 1
adb shell am start -W -n $P/.MainActivity; sleep 4; tap Sports; cap 4
adb shell input keyevent BACK; sleep 2
S=$(adb shell wm size | grep -o '[0-9]*x[0-9]*'); W=${S%x*}; H=${S#*x}
adb shell input motionevent DOWN $((W-30)) $((H/2)); sleep 1; adb shell input motionevent MOVE $((W-30)) $((H/2+60)); sleep 1; cap 5; adb shell input motionevent UP $((W-30)) $((H/2+60)); sleep 1
adb shell input keyevent BACK; sleep 1
tap "Modifier les sujets"; cap 6; tap Exporter; sleep 3; cap 7; adb shell input keyevent BACK; sleep 1
adb shell input keyevent HOME; sleep 1; adb shell input swipe $((W/2)) $((H*3/4)) $((W/2)) $((H/5)) 300; sleep 3; cap 8
adb logcat -d | grep -E "FATAL|AndroidRuntime|chromium.*CONSOLE|be.guillaume" | tail -30
adb shell run-as $P ls -l databases
exit 0

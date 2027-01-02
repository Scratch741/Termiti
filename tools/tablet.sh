#!/bin/bash
# Ovládání tabletu z Git Bash: bash tools/tablet.sh tap 960 606 wait 2 shot menu   → build/tablet/menu.jpg (960×600, polovina skutečných souřadnic)
# Příkazy: tap x y | swipe x1 y1 x2 y2 | wait s | key kód | shot jméno | start | install. Jiné zařízení: TAB=<sériové číslo>.
export MSYS_NO_PATHCONV=1; A="$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"; T=${TAB:-R52N605XFGL}; D=build/tablet; P=com.example.termiti.debug; mkdir -p $D
while [ $# -gt 0 ]; do case $1 in
 tap) "$A" -s $T shell input tap $2 $3; shift 3;;
 swipe) "$A" -s $T shell input swipe $2 $3 $4 $5 350; shift 5;;
 wait) sleep $2; shift 2;; key) "$A" -s $T shell input keyevent $2; shift 2;;
 shot) "$A" -s $T exec-out screencap -p > $D/$2.png; python -c "from PIL import Image;Image.open('$D/$2.png').convert('RGB').resize((960,600)).save('$D/$2.jpg',quality=85)"; echo $D/$2.jpg; shift 2;;
 start) "$A" -s $T shell am start -S -n $P/com.example.termiti.MainActivity > /dev/null; shift;;
 install) "$A" -s $T install -r app/build/outputs/apk/perf/app-perf.apk | tail -1; shift;;
 *) echo "neznámý příkaz $1"; exit 1;; esac; done

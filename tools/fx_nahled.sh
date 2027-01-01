#!/bin/sh
# Náhled animací karet do mřížky snímků: sh tools/fx_nahled.sh <výstupní složka> 184,175 [krok 0.2] [wall 0/1] [dir 1/-1]; CROP=1 = detail strany hrajícího
# Vykreslí je androidTest FxPreview na emulátoru; předtím: ./gradlew installDebug installDebugAndroidTest -PfxPreview
D=${DEV:-emulator-5580}; A="${ADB:-$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe}"; export MSYS_NO_PATHCONV=1
"$A" -s $D logcat -c; "$A" -s $D shell am instrument -w -e class com.example.termiti.FxPreview -e ids "$2" -e step "${3:-0.2}" -e wall "${4:-0}" -e dir "${5:-1}" -e crop "${CROP:-0}" com.example.termiti.fx.test/androidx.test.runner.AndroidJUnitRunner | grep -v "^$" | tail -4
"$A" -s $D logcat -d -s FXPREVIEW:I | grep -o "FXPREVIEW.*"
for i in $(echo "$2" | tr , ' '); do "$A" -s $D pull /sdcard/Android/data/com.example.termiti.fx/files/fx/$i.jpg "$1/" >/dev/null; done

#!/bin/bash
# Sestaví hru pro tablet a pustí všechny testy aplikace: bash tools/sestav.sh   (2–4 minuty; v pořádku = „rc 0“ a jen failures="0")
L=$(mktemp); ./gradlew assemblePerf testDebugUnitTest --console=plain -q > $L 2>&1; echo rc $?; grep -E "^e:|FAILED|went wrong" -A3 $L | head -20
cat app/build/test-results/testDebugUnitTest/*.xml | grep -oE 'failures="[0-9]+"' | sort | uniq -c

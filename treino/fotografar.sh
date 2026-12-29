#!/usr/bin/env bash
# Instala o app no celular virtual, passeia pelas telas e traz as fotos para telas/.
adb install -r mobile/build/outputs/apk/debug/mobile-debug.apk
adb install -r mobile/build/outputs/apk/androidTest/debug/mobile-debug-androidTest.apk
adb shell am instrument -w com.lucasarr.treino.test/androidx.test.runner.AndroidJUnitRunner | tee instrumento.log
mkdir -p telas
for nome in $(adb shell run-as com.lucasarr.treino ls files/telas | tr -d '\r'); do
  adb exec-out run-as com.lucasarr.treino cat "files/telas/$nome" > "telas/$nome"
done
if ! grep -q "^OK (" instrumento.log; then
  grep -E "Exception|Error|at com.lucasarr" instrumento.log | head -12 | sed 's/^/::error::/'
  exit 1
fi

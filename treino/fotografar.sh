#!/usr/bin/env bash
# Uso: fotografar.sh mobile|wear. Instala no aparelho virtual, passeia pelas telas e traz as fotos.
m=$1
adb install -r $m/build/outputs/apk/debug/$m-debug.apk
adb install -r $m/build/outputs/apk/androidTest/debug/$m-debug-androidTest.apk
if [ "$m" = mobile ]; then
  adb shell pm grant com.lucasarr.treino android.permission.ACCESS_FINE_LOCATION
fi
if [ "$m" = wear ]; then
  for p in BODY_SENSORS ACTIVITY_RECOGNITION ACCESS_FINE_LOCATION; do adb shell pm grant com.lucasarr.treino android.permission.$p; done
fi
adb shell am instrument -w com.lucasarr.treino.test/androidx.test.runner.AndroidJUnitRunner | tee instrumento.log
mkdir -p telas
for nome in $(adb shell run-as com.lucasarr.treino ls files/telas | tr -d '\r'); do
  adb exec-out run-as com.lucasarr.treino cat "files/telas/$nome" > "telas/$nome"
done
if ! grep -q "^OK (" instrumento.log; then
  grep -E "Exception|Error|Não achei|at com.lucasarr" instrumento.log | head -12 | sed 's/^/::error::/'
  exit 1
fi

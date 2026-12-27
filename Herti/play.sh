#!/bin/bash
# Play sem Android Studio: compila, instala e abre o Herti no emulador.
# Uso: ./play.sh            (tablet/padrão: emulator-5554, AVD Pixel_6a)
#      ./play.sh 5556       (celular: emulator-5556, AVD Small_Phone)
# Assets novos em res/ entram sozinhos: o Gradle recompila o que mudou.
# Nunca roda no aparelho Samsung: sempre usa um emulador pelo número da porta.

set -e
cd "$(dirname "$0")"

PORTA="${1:-5554}"
SERIAL="emulator-$PORTA"
if [ "$PORTA" = "5556" ]; then AVD="Small_Phone"; else AVD="Pixel_6a"; fi

export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
SDK="$HOME/Library/Android/sdk"
export PATH="$SDK/platform-tools:$PATH"
export ANDROID_SERIAL="$SERIAL"

# Liga o emulador se ele não estiver aberto.
if ! adb devices | grep -q "^$SERIAL[[:space:]]*device"; then
  echo "▶ Abrindo o emulador $AVD ($SERIAL)..."
  nohup "$SDK/emulator/emulator" -avd "$AVD" -port "$PORTA" </dev/null >/dev/null 2>&1 &
  adb wait-for-device
  until [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; do sleep 2; done
fi

echo "▶ Compilando e instalando no $SERIAL..."
./gradlew installDebug -q

echo "▶ Abrindo o app..."
adb shell am force-stop com.games.herti
adb shell am start -n com.games.herti/.MainActivity >/dev/null
echo "✔ Pronto: Herti atualizado e aberto no $SERIAL."

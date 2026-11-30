#!/bin/zsh
# Conecta la laptop al Control Hub por Wi-Fi para subir código desde Android Studio.
# 1. Conecta la laptop al Wi-Fi del robot.
# 2. Corre:  ./conectar_robot.sh
# 3. En Android Studio escoge "REV Robotics Control Hub" y dale Run.

ADB="$HOME/Library/Android/sdk/platform-tools/adb"
IP="192.168.43.1:5555"

if [ ! -x "$ADB" ]; then
  echo "No encontré adb en $ADB. Abre Android Studio > Settings > Android SDK > SDK Tools e instala 'Android SDK Platform-Tools'."
  exit 1
fi

echo "Conectando a $IP ..."
# Si quedó una conexión vieja ("offline"), se cierra primero para reconectar limpio
"$ADB" disconnect "$IP" >/dev/null 2>&1
"$ADB" connect "$IP"
echo
"$ADB" devices

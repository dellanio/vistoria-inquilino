#!/usr/bin/env bash
set -euo pipefail
# Executar apenas em emulador de teste.
[[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || { echo 'Use um emulador.'; exit 1; }
# Na branch, exercitar o fluxo completo. Na tag, validar o próprio binário de distribuição.
if [[ "${GITHUB_REF:-}" != refs/tags/* || $# == 0 ]]; then
  bash gradlew :app:connectedDebugAndroidTest :app:assembleDebug
fi
package=br.com.conferirimovel
apk=app/build/outputs/apk/debug/app-debug.apk
if (( $# > 0 )); then
  (cd "$1" && sha256sum -c vistoria-inquilino-teste.apk.sha256)
  apk="$1/vistoria-inquilino-teste.apk"
  package=br.com.conferirimovel.teste
fi
adb install -r --user 0 "$apk"
mkdir -p app/build/captures
scale="$(adb shell settings get system font_scale | tr -d '\r')"
night="$(adb shell cmd uimode night | tr -d '\r' | awk '{print $NF}')"
restore_settings() {
  if [[ "$scale" == null ]]; then adb shell settings delete system font_scale; else adb shell settings put system font_scale "$scale"; fi
  case "$night" in yes|no|auto) adb shell cmd uimode night "$night" ;; esac
}
trap restore_settings EXIT
api="$(adb shell getprop ro.build.version.sdk | tr -d '\r')"
density="$(adb shell wm density | tr -d '\r' | awk 'NF {v=$NF} END {print v}')"
activity="$package/br.com.conferirimovel.MainActivity"
captures=()
start_app() {
  local status
  status="$(adb shell am start -W "$@" -n "$activity")"
  printf '%s\n' "$status"
  grep -q 'Status: ok' <<< "$status"
}
capture() {
  local path="app/build/captures/$1.png"
  sleep 3
  adb shell pidof "$package" | grep -E '[0-9]+'
  adb exec-out screencap -p > "$path"
  test -s "$path"
  captures+=("$path")
}
adb shell settings put system font_scale 1.3
for mode in no yes; do
  adb shell cmd uimode night "$mode"
  start_app -S
  capture "night-$mode"
done
if (( api >= 37 )); then
  adb shell cmd uimode night no
  capture live-no
  adb shell input keyevent KEYCODE_HOME
  start_app
  capture resume-no
  adb shell cmd uimode night yes
  capture live-yes
fi
java -Djava.awt.headless=true scripts/VerificarBarra.java "$api" "$density" "${captures[@]}"

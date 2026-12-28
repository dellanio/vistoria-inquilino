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
for mode in no yes; do
  adb shell cmd uimode night "$mode"
  adb shell settings put system font_scale 1.3
  status="$(adb shell am start -W -S -n "$package/br.com.conferirimovel.MainActivity")"
  printf '%s\n' "$status"
  grep -q 'Status: ok' <<< "$status"
  sleep 3
  adb shell pidof "$package" | grep -E '[0-9]+'
  adb exec-out screencap -p > "app/build/captures/night-$mode.png"
  test -s "app/build/captures/night-$mode.png"
done

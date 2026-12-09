# Capturas de tienda (IA Chat)

Capturas **reales** de la app (respuestas generadas por el modelo en el
simulador / emulador), compuestas sobre el fondo de la marca con titular y
marco (`compose.py`, fondos en `bg/`). `build_all.py` las genera todas:

| Carpeta raw | Dispositivo | Destino |
|---|---|---|
| `iphone/` | iPhone 6,9" (1320 × 2868) | `fastlane/screenshots/es-MX/` |
| `ipad/` | iPad Pro 13" (2064 × 2752) | `fastlane/screenshots/es-MX/ipad_*` |
| `duo_interior/` | iPhone Duo abierto, horizontal (2853 × 2007) | `fastlane/screenshots/es-MX/APP_IPHONE_DUO/` |
| `duo_exterior/` | iPhone Duo cerrado (1398 × 2034) | `fastlane/screenshots/es-MX/APP_IPHONE_DUO/` |
| `android_phone/` | teléfono | `metadata/android/es-US/images/phoneScreenshots/` |
| `android_fold/` | plegable abierto (7") | `.../sevenInchScreenshots/` |
| `android_tablet/` | tablet horizontal (10") | `.../tenInchScreenshots/` |

```sh
python3 fastlane/store_screenshots/build_all.py <carpeta raw>
```

## Capturar

Se usan los ganchos de depuración `demo_*` (`DemoHooks.kt`, sólo existen en
builds de depuración): eligen el modelo descargado, esperan a que cargue,
adjuntan una imagen o un PDF y envían el mensaje al modelo. Hace falta un
modelo descargado en el simulador/emulador (Gemma-4-E2B-it).

```sh
# iOS
xcrun simctl launch --terminate-running-process <udid> com.neomambi.iachat \
  -demo_model auto -demo_theme dark -demo_metrics true -demo_prompt "Hola"
# Android (las comillas simples internas hacen falta por `adb shell`)
adb shell am start -S -n com.neomambi.iachat/.MainActivity \
  --es demo_model auto --es demo_prompt "'Hola, ¿qué tal?'"
```

Otros: `demo_image`/`demo_document` (ruta local; en Android dentro de
`/sdcard/Android/data/com.neomambi.iachat/files/`), `demo_section`
(`models|catalog|settings`), `demo_attach_menu true`, `demo_drawer true`,
`demo_send false`.

En el iPhone Duo la bisagra sólo se mueve a mano en DeviceHub (abrirlo y
girarlo a horizontal para el interior); cada pantalla se captura con
`xcrun devicectl device capture screenshot --device <udid> --display-unique-id <id>`.

## Subir

- App Store: `fastlane ios release` sube iPhone + iPad con deliver y después el
  set del iPhone Duo (`fastlane ios iphone_duo_screenshots` para sólo ese).
- Google Play: `fastlane android screenshots`.

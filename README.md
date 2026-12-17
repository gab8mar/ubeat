# ubeat

Creador de beats intuitivo y gratuito para Android (Android 8.0+ / API 26+).

> Proyecto independiente enfocado en simplicidad extrema. Coexiste de forma separada con *HaceBeats*.

## Flujo en 3 pasos

1. **Selector de instrumentos**: Cuadro deslizable para elegir entre *Drums, Claps, Snare, Hi-Hat, Bajo, Piano, Violín, Synth, Voces* y *SFX* con vista previa sonora inmediata y librería gratuita en nube (`catalog.json` con verificación SHA-256).
2. **Editor dual intercambiable**: Alterna con un toque entre **Cuadritos** (*Step Sequencer* 16/32 pasos) y **Piano Roll** táctil con escalas musicales opcionales, además de grabación de voz con presets DSP de un toque en C++.
3. **Timeline multipista**: Organiza bloques por pista con controles de *Mute*, *Solo*, persistencia en Room y exportación offline a MP3 (LAME 128/192/320 kbps) en `Music/ubeat` + compartir por WhatsApp.

## Identidad visual

Soporte nativo para **Modo Claro** y **Modo Oscuro** (Material 3) basado en la paleta del logo:
- Azul principal: `#1D4ED8`
- Rojo coral: `#FF4B4B`
- Navy oscuro: `#0F172A`
- Blanco: `#FFFFFF`

## Estrategia de ramas (GitFlow)

- `main`: versión estable de producción (`v1.0.0`).
- `develop`: integración continua de fases validadas.
- `ftr/fase-*`: ramas de desarrollo por fase.

| Fase | Rama | Estado | Alcance |
|---|---|---|---|
| Fase 1 | `ftr/fase-1-ui-theme` | Completada | Scaffolding Kotlin/Compose, tema Claro/Oscuro, logo vectorial y navegación |
| Fase 2 | `ftr/fase-2-oboe-audio` | Completada | NDK/CMake + Google Oboe, motor C++17 multicanal, JNI y pack base embebido |
| Fase 3 | `ftr/fase-3-loop-editor` | Completada | Selector por scroll, Step Sequencer 16/32, Piano Roll con escalas y Play/Stop/BPM |
| Fase 4 | `ftr/fase-4-timeline-room` | Completada | Timeline multipista con bloques movibles, Mute/Solo y persistencia Room |
| Fase 5 | `ftr/fase-5-voice-cloud` | Completada | Grabación vocal con presets DSP C++ de un toque y gestor `catalog.json` SHA-256 |
| Fase 6 | `ftr/fase-6-mp3-export` | Completada | Renderizado offline LAME MP3, compartir por WhatsApp y APK Release `v1.0.0` |

## Compilación en Windows (regla de disco `E:`)

Configura `GRADLE_USER_HOME` en `E:\.gradle` antes de ejecutar Gradle:

```powershell
$env:GRADLE_USER_HOME = "E:\.gradle"
.\gradlew.bat :app:assembleDebug :app:assembleRelease :app:testDebugUnitTest
```

> **Nota sobre firma del APK Release:** Para facilitar la instalación directa de pruebas desde GitHub Releases sin requerir un `keystore.properties` externo, `buildTypes.release` usa `signingConfigs.debug` como respaldo. Para publicación en Google Play Store, configura un `signingConfig` propio con tu keystore de producción.

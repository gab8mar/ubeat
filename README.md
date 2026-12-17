# ubeat

Creador de beats intuitivo y gratuito para Android (Android 8.0+ / API 26+).

> Proyecto independiente enfocado en simplicidad extrema. Coexiste de forma separada con *HaceBeats*.

## Flujo en 3 pasos

1. **Selector de instrumentos**: Cuadro deslizable para elegir entre *Drums, Claps, Snare, Hi-Hat, Bajo, Piano, Violín, Synth, Voces* y *SFX*.
2. **Editor dual intercambiable**: Alterna con un toque entre **Cuadritos** (*Step Sequencer* 16/32 pasos) y **Piano Roll** táctil.
3. **Timeline multipista**: Organiza bloques por pista con controles rápidos de *Mute* y *Solo*.

## Identidad visual

Soporte nativo para **Modo Claro** y **Modo Oscuro** (Material 3) basado en la paleta del logo:
- Azul principal: `#1D4ED8`
- Rojo coral: `#FF4B4B`
- Navy oscuro: `#0F172A`
- Blanco: `#FFFFFF`

## Estrategia de ramas (GitFlow)

- `main`: versión estable de producción.
- `develop`: integración continua de fases validadas.
- `ftr/fase-*`: ramas de desarrollo por fase.

| Fase | Rama | Alcance |
|---|---|---|
| Fase 1 | `ftr/fase-1-ui-theme` | Scaffolding Kotlin/Compose, tema Claro/Oscuro, logo vectorial y navegación entre Selector, Editor Dual y Timeline |
| Fase 2 | `ftr/fase-2-oboe-audio` | NDK/CMake + Google Oboe, motor C++ multicanal, JNI y pack base embebido |
| Fase 3 | `ftr/fase-3-loop-editor` | Selector por scroll, Step Sequencer 16/32 pasos, Piano Roll táctil y Play/Stop/BPM |
| Fase 4 | `ftr/fase-4-timeline-room` | Timeline multipista con bloques, Mute/Solo y persistencia Room |
| Fase 5 | `ftr/fase-5-voice-cloud` | Grabación vocal con presets DSP de un toque y gestor `catalog.json` gratuito |
| Fase 6 | `ftr/fase-6-mp3-export` | Renderizado offline LAME MP3, compartir por WhatsApp y validación en gama baja |

## Compilación en Windows (regla de disco `E:`)

Configura `GRADLE_USER_HOME` en `E:\.gradle` antes de ejecutar Gradle:

```powershell
$env:GRADLE_USER_HOME = "E:\.gradle"
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

# Plan Técnico — Elegant Linux Mint Cinnamon

1. **Adaptar `buildElegantPipelineInfo` en `shared/.../rechord/ElegantPlayerBridge.kt`:**
   - Añadir parámetros opcionales con defaults retrocompatibles (`platformLabel`, `decoderPrefix`, `resamplerHint`, `outputFallbackLabel`, `engineLabel`).
   - En Android el comportamiento es idéntico al actual (cero regresiones).
   - En Desktop Linux se pasan los valores reales de `PipeWire / PulseAudio / ALSA` y motor `libmpv / FFmpeg`.
2. **Identidad Elegant y Tema en `:desktopApp`:**
   - Título de ventana `Elegant`, `awt.app.id = "Elegant"`, `WM_CLASS = "Elegant"`, íconos en `desktopApp/src/desktopMain/resources/logo.png` y `logo_dark.png` generados desde `assets/elegant-logo.png`.
   - `desktopApp/build.gradle.kts`: `packageName = "Elegant"`, `vendor = "DarwinSin"`, descripción y `.desktop` Linux Mint Cinnamon (`Categories=AudioVideo;Audio;Player;`, `StartupWMClass=Elegant`).
3. **Conectar ReChord completo a `desktopApp` (`DesktopElegantPlayerHost.kt` + `FullscreenPlayer.kt`):**
   - Wrapper `DesktopElegantPlayerHost` que enlaza `ElegantNowPlayingScreen` con `PlayerState`, `LyricsState`, `DesktopPlaybackController` y `Settings.shared`.
   - Selector de skins (`DEFAULT`, `VINYL`, `PICTURE_DISC`, `POSTER`) persistido y accesible desde `FullscreenPlayerView` con botón discreto + `ElegantSkinPickerDialog`.
   - Incluye `ReChordAudioStudioDialog` (10 funciones: Vinyl Studio, Scratch/Pitch Scrubbing, Audio Path Banner, EQ 12 bandas/presets, ReplayGain, memoria de volumen por DAC/salida, buffer look-ahead/Gapless, Lead-In Silence, modo horizontal y bucle A-B con Fade-Out) y `AudioPipelineDialog`.
4. **Integración Linux Mint Cinnamon & Empaquetado dual:**
   - Verificar `desktopApp/build.gradle.kts` y `scripts/build_appimage.sh` para Linux `.deb` + `AppImage` + lanzador `.desktop`.
5. **Compilación y verificación empírica (Gate 3–5):**
   - Compilar con `--no-daemon --max-workers=1`, ejecutar tests unitarios relevantes y validar artefactos.

# Tareas — Elegant Linux Mint Cinnamon

- [x] **T1:** Crear rama `feat/linux-cinnamon` y artefactos `.specify/`.
- [x] **T2:** Parametrizar `buildElegantPipelineInfo` en `ElegantPlayerBridge.kt` para Linux (100% retrocompatible con Android).
- [x] **T3:** Aplicar identidad `Elegant` (nombre, `WM_CLASS`, íconos) en `desktopApp/src/jvmMain/kotlin/.../Main.kt`, `desktopApp/build.gradle.kts` y recursos.
- [x] **T4:** Crear `DesktopElegantPlayerHost.kt` e integrar skins ReChord + `ElegantSkinPickerDialog` + `ReChordAudioStudioDialog` + `AudioPipelineDialog` en `FullscreenPlayer.kt`.
- [x] **T5:** Configurar metadatos `.desktop` e integración Linux Mint Cinnamon en empaquetado `.deb` y `AppImage`.
- [x] **T6:** Compilar `:desktopApp:compileKotlinJvm`, `:desktopApp:packageDeb` y generar `Elegant-x86_64.AppImage`.
- [x] **T7:** Auditar diff, verificar cero regresiones y cerrar ciclo PERA.

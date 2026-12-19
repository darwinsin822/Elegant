# Tareas — Elegant Linux Mint Cinnamon

- [x] **T1:** Crear rama `feat/linux-cinnamon` y artefactos `.specify/`.
- [ ] **T2:** Parametrizar `buildElegantPipelineInfo` en `ElegantPlayerBridge.kt` para Linux (100% retrocompatible con Android).
- [ ] **T3:** Aplicar identidad `Elegant` (nombre, `WM_CLASS`, íconos) en `desktopApp/src/jvmMain/kotlin/.../Main.kt`, `desktopApp/build.gradle.kts` y recursos.
- [ ] **T4:** Crear `DesktopElegantPlayerHost.kt` e integrar skins ReChord + `ElegantSkinPickerDialog` + `ReChordAudioStudioDialog` + `AudioPipelineDialog` en `FullscreenPlayer.kt`.
- [ ] **T5:** Configurar metadatos `.desktop` e integración Linux Mint Cinnamon en empaquetado `.deb` y `AppImage`.
- [ ] **T6:** Compilar `:desktopApp:compileKotlinJvm`, correr pruebas y construir `.deb` + `AppImage`.
- [ ] **T7:** Auditar diff, verificar cero regresiones y cerrar ciclo PERA.

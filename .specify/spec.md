# Especificación — Elegant para Linux Mint Cinnamon

## Objetivo
Portar **Elegant** a Linux Mint Cinnamon adaptando `:desktopApp` (Compose Desktop JVM) con **InnerTubeX**, **ReChord** completo (*Vinyl / Picture Disc / Poster*, *Audio Studio* de 10 funciones y *Audio Pipeline* adaptado a Linux), identidad visual *Negro Obsidiana & Dorado Champán* y empaquetado `.deb` + `AppImage`.

## Criterios de aceptación (ODR)
1. **Identidad visual:** Título de ventana, ícono, `.desktop`, paquete `.deb` y `AppImage` usan `Elegant` y el logo de `assets/elegant-logo.png`.
2. **ReChord completo en Desktop:** `FullscreenPlayer` ofrece selector de skins (`DEFAULT`, `VINYL`, `PICTURE_DISC`, `POSTER`), `ElegantNowPlayingScreen`, `ReChordAudioStudioDialog` y `AudioPipelineDialog` conectados en vivo al estado real de reproducción, letras, volumen, bucle A-B y cola.
3. **Audio Pipeline Linux:** En escritorio Linux `buildElegantPipelineInfo` detecta el host (`Linux / PipeWire / PulseAudio / ALSA` y `libmpv / FFmpeg` o stream InnerTubeX/Radio) sin cambiar el comportamiento en Android.
4. **InnerTubeX & persistencia:** Streaming, búsqueda, cola, radio, letras sincronizadas, descargas y MPRIS permanecen intactos.
5. **Compilación y artefactos verificados:** `:desktopApp:compileKotlinJvm` y pruebas unitarias relevantes pasan con `exit 0`; se generan y verifican el `.deb` y el `AppImage` (o script + artefacto verificable).

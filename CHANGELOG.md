# Changelog

Todos los cambios relevantes de **Elegant** se documentan en este archivo siguiendo el formato [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).

## [Unreleased]

### Added
- **Elegant Hi-Fi Engine** (*Hear Every Detail*): motor DSP compartido en Float32 con ecualizador paramétrico de hasta 10 bandas, seis perfiles por dispositivo (`Pure Hi-Fi`, `Speaker Pro`, `Deep Bass`, `Studio Pro`, `Spatial Sound`, `Balanced`), compresor y escena espacial opcionales, limitador sin latencia, presets y restauración de valores por defecto.
- Página **Elegant Hi-Fi Engine** en Ajustes → Reproducción con perfiles, ecualizador interactivo, visualizador espectral existente, estado real de fuente/salida, estado DSP y Bit-Perfect honesto (`CONFIRMED`, `NOT_VERIFIABLE`, `UNAVAILABLE`, `DSP_ACTIVE`).
- Detección de dispositivo de salida y formato de fuente en Android, con estado Bit-Perfect independiente por dispositivo y bloqueo de offload cuando hay DSP activo.

### Changed
- La cadena Android aplica normalización → Hi-Fi → ecualizador heredado (omitido con Hi-Fi activo) y conserva el analizador espectral existente.
- Instalaciones existentes conservan su cadena de audio previa (Hi-Fi desactivado por migración); las instalaciones nuevas inician con Hi-Fi activo y perfil Balanced.
- Música local filtra, ordena y prepara la cola fuera del hilo de la interfaz. Una selección nueva cancela la preparación anterior.

### Fixed
- La barra superior de Música local permanece visible al desplazarse y el encabezado de carpeta ya no se desliza al entrar o salir.

## [14.0.8] - 2026-12-26

### Added
- Tema **Discman** portado desde ElegantDisc: disco con carátula giratoria, número de pista, controles dedicados, **pausa progresiva** con desaceleración del giro y **diez colores** persistentes seleccionables desde el selector de temas y Ajustes → Apariencia. El giro respeta el RPM de Audio Studio y usa la carátula embebida en archivos locales o la portada en streaming.
- Ordenación de álbumes locales por **disco**, **número de pista**, **numeración del archivo** como respaldo y **título alfabético** al final; la reproducción y la búsqueda dentro del álbum conservan ese orden.
- Limpieza de **canciones duplicadas** por carpeta desde el menú `⋮` de Música del dispositivo, conservando una copia de cada grupo.
- Carátula embebida para pistas locales en el reproductor y en las vistas de Música del dispositivo.
- Ajuste **Mantener pantalla encendida durante las letras** en Ajustes → Reproducción.

### Changed
- Retirados **Audio Pipeline**, **Audio Path** y **Fidelity Score**; se conservan ReChord Audio Studio, ecualizador, ReplayGain, bucle A-B, monitor de pistas y demás controles.
- Se conserva el descargador heredado de ReChord (`ReChordLocalDownloader`, plantillas y ajustes de descarga).
- Selector de temas y tonos de Discman accesible desde el reproductor; los skins Vinyl, Picture Disc, Poster y Clásico mantienen su comportamiento.

## [14.0.7] - 2026-12-25

### Added
- Carátula embebida para pistas locales y fondo dinámico a partir de la portada en los skins.
- Limpieza de archivos idénticos por carpeta conservando una copia de cada grupo.
- Ajuste para mantener la pantalla encendida durante las letras.

### Changed
- Documentación de versión y notas de compilación actualizadas.

## [14.0.4] - 2026-12-15

### Added
- Identidad visual propia **Negro Obsidiana & Dorado Champán** (`#090A0D` / `#E8C882`), splash screen y logotipo adaptativo/monocromático para `com.elegant.music` (`versionCode 158`).
- Reproductor unificado `ElegantNowPlayingScreen` con skins **Vinilo Clásico** (`VINYL`), **Disco de Arte** (`PICTURE_DISC`), **Póster Letras** (`POSTER`) y **Clásico** (`DEFAULT`), con selector de 5 acabados de vinilo y brazo metálico articulado.
- **ReChord Audio Studio** (`ReChordAudioStudioDialog`) con 10 funciones integradas: Vinyl Studio (RPM `33⅓` / `45` / `78`, tamaño de etiqueta, surcos y reflejo especular), Scratch/Pitch Scrubbing táctil, Audio Path Banner (`BIT-PERFECT` / `HI-RES DIRECT` / `ORIGINAL QUALITY` / `ANDROID MIXER`), ecualizador gráfico de 12 bandas con Preamp y Limitador, ReplayGain, memoria de volumen por salida/DAC con Safe Cap, monitor de buffer look-ahead de 3 pistas y Gapless, Lead-In Silence (`0–500 ms`), modo horizontal dedicado y bucle A-B con temporizador Fade-Out.
- Modal **Audio Pipeline** (`AudioPipelineDialog`) con medidor animado *Fidelity Score* (`0–100`) y ruta de señal en vivo (`TRACK INFO` → `DECODER` → `RESAMPLER` → `OUTPUT`).
- Documentación formal de cumplimiento GPL-3.0: archivos `NOTICE`, `CHANGELOG.md`, secciones de atribución en `README.md` y encabezados de trazabilidad en archivos derivados.

### Changed
- Reemplazo del identificador de paquete a `com.elegant.music` y etiquetas de aplicación a `Elegant` / `Elegant Debug` en `androidApp/build.gradle.kts`.
- Integración de `ElegantPlayerHost` y `ElegantSkinPickerDialog` en `PlayerScreen.kt`, conectando progreso en vivo, sincronización palabra por palabra (`WordTimestamp`), traducción/romanización y salidas de audio de MetroSpot.
- Optimización de compilación Android para dispositivos ARM64 / ARMv7 con R8 y recursos WebP adaptativos.

### Derived from
- **MetroSpot** (`darwinsin822/MetroSpot`, GPL-3.0): base de streaming InnerTubeX (`v0.11.9`), descargas offline multi-motor, radio en vivo (Radio-Browser), música local, letras sincronizadas, Listen Together y Google Cast / DLNA.
- **Metrolist** (`MetrolistGroup/Metrolist`, GPL-3.0) e **InnerTune** (`z-huang/InnerTune`, GPL-3.0): arquitectura base Kotlin Multiplatform / Compose y núcleo de cliente YouTube Music.
- **ReChord** (`dabestakoh/ReChord`, GPL-3.0), **BitChord** (`kushagrasinghx/BitChord`, GPL-3.0), **Mochy Music** (`realidkroo/Mochy-Music`, GPL-3.0) y **Auris** (`OreoMuncher45/Auris`, GPL-3.0): inspiración visual y funcional de los skins Vinyl/Poster, Audio Path Banner, Audio Studio y Audio Fidelity UI.

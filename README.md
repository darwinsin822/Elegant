<div align="center">
  <img src="assets/elegant-logo.png" alt="Elegant" width="136" height="136" />
  <h1>Elegant</h1>
  <p><strong>Reproductor para Android con música local, streaming, descargas privadas y temas Discman, Vinyl, Picture Disc y Poster.</strong></p>

  <p>
    <a href="https://github.com/darwinsin822/Elegant/releases/download/v1.1.0/Elegant-android-1.1.0.apk">
      <img src="https://img.shields.io/badge/Descargar%20APK-v1.1.0-E8C882?style=for-the-badge&logo=android&logoColor=090A0D&labelColor=090A0D" alt="Descargar Elegant 1.1.0 APK" />
    </a>
    <a href="https://github.com/darwinsin822/Elegant/releases/latest">
      <img src="https://img.shields.io/github/v/release/darwinsin822/Elegant?style=for-the-badge&color=E8C882&labelColor=090A0D" alt="Último Release" />
    </a>
    <a href="https://github.com/darwinsin822/Elegant/blob/main/LICENSE">
      <img src="https://img.shields.io/github/license/darwinsin822/Elegant?style=for-the-badge&labelColor=090A0D" alt="Licencia GPL-3.0" />
    </a>
  </p>

  <p>
    <a href="https://github.com/darwinsin822/Elegant/releases/download/v1.1.0/Elegant-android-1.1.0.apk"><strong>⬇ Descarga directa · Elegant 1.1.0 APK (Android 7.0+ · ARM64 / ARMv7)</strong></a>
  </p>
</div>

---

## Segunda opción: Elegant Disc para streaming

**¿Se corta el streaming en Elegant?** Prueba [**Elegant Disc 1.1.0 para Android**](https://github.com/darwinsin822/Elegant/releases/download/v1.1.0/ElegantDisc-android-1.1.0.apk). Es una edición más ligera que puede ofrecer una reproducción más estable. El problema de streaming en Elegant sigue pendiente.

| Edición | Streaming y descargas privadas | Música local (Local Music) |
| --- | --- | --- |
| [Elegant 1.1.0 · Audio R1](https://github.com/darwinsin822/Elegant/releases/download/v1.1.0/Elegant-android-1.1.0.apk) | Sí | Sí, reproduce los archivos del teléfono |
| [Elegant Disc 1.1.0](https://github.com/darwinsin822/Elegant/releases/download/v1.1.0/ElegantDisc-android-1.1.0.apk) | Sí | No incluye el módulo |

Puedes instalar **las dos aplicaciones a la vez**. Disc usa el paquete `com.elegant.disc` y mantiene su propia biblioteca, ajustes y descargas. Las descargas privadas no se transfieren entre aplicaciones. [Código fuente de Elegant Disc](https://github.com/darwinsin822/ElegantDisc/tree/v1.1.0).

## Actualizar a Elegant 1.1.0

Esta versión usa la base de [Elegant Disc 1.1.0](https://github.com/darwinsin822/ElegantDisc/releases/tag/v1.1.0) y el módulo de música local de Elegant. **Desde Elegant 14.0.9**, instala el APK sobre la aplicación existente. No la desinstales. El número visible vuelve a 1.1.0, pero el código de Android sube de 163 a 164. El actualizador de la serie 14 puede no ofrecer este cambio automáticamente.

## Capturas de versiones anteriores

<div align="center">
  <table>
    <tr>
      <td align="center">
        <img src="assets/screenshots/elegant-home.jpg" alt="Elegant Inicio" width="260" />
        <br />
        <sub><strong>Inicio</strong> · Identidad Negro Obsidiana &amp; Dorado Champán con mini-player dinámico</sub>
      </td>
      <td align="center">
        <img src="assets/screenshots/elegant-vinyl-player.jpg" alt="Elegant Reproductor Vinilo" width="260" />
        <br />
        <sub><strong>Reproductor Vinyl</strong> · Disco dorado giratorio, barra de continuidad y tinte por carátula</sub>
      </td>
    </tr>
    <tr>
      <td align="center">
        <img src="assets/screenshots/elegant-audio-studio.jpg" alt="Elegant Audio Studio" width="260" />
        <br />
        <sub><strong>Audio Studio</strong> · Ecualizador de 12 bandas, Preamp, Limitador y ReplayGain</sub>
      </td>
    </tr>
  </table>
</div>

---

## Descarga

- **[Descargar Elegant 1.1.0 APK](https://github.com/darwinsin822/Elegant/releases/download/v1.1.0/Elegant-android-1.1.0.apk)** (`Android 7.0+` · `ARM64 / ARMv7`)
- **Página de Releases:** [github.com/darwinsin822/Elegant/releases/latest](https://github.com/darwinsin822/Elegant/releases/latest)
- **Paquete:** `com.elegant.music` (`versionCode 164`)
- **[Verificar SHA-256](https://github.com/darwinsin822/Elegant/releases/download/v1.1.0/SHA256SUMS.txt)**

---

## Características principales

- **Música local:** concede acceso al audio del dispositivo para explorar carpetas, artistas, álbumes y canciones. La biblioteca permite buscar, ordenar y reproducir sin conexión.
- **Descargas:** los nuevos archivos se cifran dentro de la app. Puedes configurar las pestañas Música local y Descargas por separado en Apariencia.
- **Discman:** disco giratorio, diez colores de iluminación y temas Obsidiana Violeta y Obsidiana Dorada.
- **ReChord Audio Studio:**
  1. **Vinyl Studio** (RPM `33⅓` / `45` / `78`, tamaño de etiqueta, intensidad de surcos y reflejo especular).
  2. **Scratch / Pitch Scrubbing** táctil sobre el disco giratorio.
  4. **Ecualizador gráfico de 12 bandas** con Preamp, Limitador suave y 8 presets audiófilos.
  5. **ReplayGain & Normalización** (*Off*, *Track*, *Album*, *Smart Auto*).
  6. **Memoria de volumen por salida / DAC** con límite seguro (*Safe Cap %*).
  7. **Monitor de buffer look-ahead de 3 pistas** y estado *Gapless*.
  8. **Lead-In Silence configurable** (`0–500 ms`) y *Sample-Rate Switching*.
  9. **Modo horizontal (Landscape)** dedicado para Vinyl y Poster.
  10. **Bucle A-B interactivo** con marcadores en la barra de progreso y **temporizador de sesión (Fade-Out)**.
- **Streaming, descargas offline, radio en vivo y música local** en una sola app sin anuncios, con selector de tono del vinilo (Negro Mate o Color de Carátula), editor manual de letras estilo Musicolet y gestión avanzada de carpetas locales con submenú (`⋮`).

---

## Compilación desde el código fuente

Requiere JDK 21/25, Android SDK 37.1, NDK r30 y CMake 4.1.2:

```bash
git submodule update --init --recursive
./gradlew :androidApp:assembleRelease --no-daemon --max-workers=1
```

---

## Créditos y atribución

Elegant es un trabajo derivado que integra y adapta componentes de los siguientes proyectos de código abierto bajo licencia **GNU GPL-3.0** (véase [NOTICE](NOTICE) para el detalle completo):

| Proyecto | Autor / Titular | URL | Licencia | Qué se reutilizó | Qué se modificó |
| --- | --- | --- | --- | --- | --- |
| **MetroSpot** | DarwinSin (Darwin Pinargote Franco) | [github.com/darwinsin822/MetroSpot](https://github.com/darwinsin822/MetroSpot) | GPL-3.0 | Base de streaming InnerTubeX, descargas offline multi-motor, radio en vivo (Radio-Browser), música local, letras sincronizadas y arquitectura KMP | Rebrand completo a `com.elegant.music`, paleta Negro Obsidiana & Dorado Champán, integración de `ElegantPlayerHost` y optimización ARM64/WebP |
| **Metrolist** | Metrolist Project y colaboradores | [github.com/MetrolistGroup/Metrolist](https://github.com/MetrolistGroup/Metrolist) | GPL-3.0 | Arquitectura Kotlin Multiplatform / Compose, base de datos, cola de reproducción y cliente YouTube Music (base de MetroSpot) | Integración de skins alternativos en `PlayerScreen.kt` y tema visual propio de Elegant |
| **InnerTune** | Zion Huang (`@z-huang`) y colaboradores | [github.com/z-huang/InnerTune](https://github.com/z-huang/InnerTune) | GPL-3.0 | Antecesor directo en la cadena de derivación de Metrolist (estructura de cliente YouTube Music y núcleo InnerTube) | Heredado a través de Metrolist / MetroSpot con nueva capa de presentación y estudio de audio |
| **ReChord** | Marlon (`@dabestakoh`) y colaboradores | [github.com/dabestakoh/ReChord](https://github.com/dabestakoh/ReChord) | GPL-3.0 | Concepto visual e interfaz de reproductor Vinyl, Picture Disc, Poster, Audio Path Banner, Audio Pipeline y funciones audiófilas | Reimplementado en Compose Multiplatform dentro del árbol de MetroSpot + integración en `ReChordAudioStudioDialog` |
| **BitChord** | Kushagra Singh (`@kushagrasinghx`) y colaboradores | [github.com/kushagrasinghx/BitChord](https://github.com/kushagrasinghx/BitChord) | GPL-3.0 | Fundación técnica upstream de ReChord para arquitectura de reproducción y flujos base | Referenciado en la cadena de derivación de los módulos visuales y de audio de ReChord |
| **Mochy Music** | `@realidkroo` | [github.com/realidkroo/Mochy-Music](https://github.com/realidkroo/Mochy-Music) | GPL-3.0 | Concepto visual original de los skins *Vinyl* y *Poster* curvo con letras expresivas | Adaptado a la paleta dinámica por carátula y Dorado Champán de Elegant |
| **Auris** | `@OreoMuncher45` | [github.com/OreoMuncher45/Auris](https://github.com/OreoMuncher45/Auris) | GPL-3.0 | Concepto e interfaz de *Audio Fidelity UI* y medidor *Fidelity Score* (0–100) | Integrado en `AudioPipelineDialog.kt` con pulso luminoso en tiempo real y detección de origen (Local / InnerTubeX / Radio) |

---

## Cambios respecto de los proyectos originales

A partir del linaje de **MetroSpot / Metrolist / InnerTune** y los conceptos de **ReChord / BitChord / Mochy Music / Auris**, **Elegant** introduce las siguientes modificaciones propias documentadas en [CHANGELOG.md](CHANGELOG.md):

- **Identidad y empaquetado propios:** paquete `com.elegant.music`, esquema visual *Negro Obsidiana & Dorado Champán* (`#090A0D` / `#E8C882`), logotipo adaptativo/monocromático y splash screen propio.
- **Reproductor unificado (`ElegantNowPlayingScreen`):** skins intercambiables (`VINYL`, `PICTURE_DISC`, `POSTER`, `DEFAULT`), brazo metálico animado por física de resorte, extracción dinámica de paleta por carátula y sincronización palabra por palabra (`WordTimestamp`).
- **Elegant Disc 1.1.0:** reproductor, temas y almacenamiento privado cifrado. Consulta [NOTICE](NOTICE) para conocer el origen de cada componente.

---

## Licencia

**Elegant** se distribuye como software libre bajo la licencia **[GNU General Public License v3.0 (GPL-3.0)](LICENSE)**. El código fuente completo y correspondiente de esta aplicación está disponible públicamente en este repositorio (`https://github.com/darwinsin822/Elegant`), manteniendo intactos los avisos de copyright y licencia de todos los proyectos derivados (véase [NOTICE](NOTICE) y [CHANGELOG.md](CHANGELOG.md)).

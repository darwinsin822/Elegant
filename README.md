<div align="center">
  <img src="assets/elegant-logo.png" alt="Elegant" width="136" height="136" />
  <h1>Elegant</h1>
  <p><strong>Reproductor musical audiófilo para Android en Negro Obsidiana &amp; Dorado Champán con estética Vinyl/Poster/Discman, ReChord Audio Studio y gestión avanzada de música local.</strong></p>

  <p>
    <a href="https://github.com/darwinsin822/Elegant/releases/download/v14.0.8/Elegant-v14.0.8.apk">
      <img src="https://img.shields.io/badge/Descargar%20APK-v14.0.8%20(32.4%20MB)-E8C882?style=for-the-badge&logo=android&logoColor=090A0D&labelColor=090A0D" alt="Descargar Elegant v14.0.8 APK" />
    </a>
    <a href="https://github.com/darwinsin822/Elegant/releases/latest">
      <img src="https://img.shields.io/github/v/release/darwinsin822/Elegant?style=for-the-badge&color=E8C882&labelColor=090A0D" alt="Último Release" />
    </a>
    <a href="https://github.com/darwinsin822/Elegant/blob/main/LICENSE">
      <img src="https://img.shields.io/github/license/darwinsin822/Elegant?style=for-the-badge&labelColor=090A0D" alt="Licencia GPL-3.0" />
    </a>
  </p>

  <p>
    <a href="https://github.com/darwinsin822/Elegant/releases/download/v14.0.8/Elegant-v14.0.8.apk"><strong>⬇ Descarga directa · Elegant v14.0.8 APK (Android 7.0+ · ARM64 / ARMv7)</strong></a>
  </p>
</div>

---

## En desarrollo · Elegant Hi-Fi Engine

La descarga estable de arriba corresponde a v14.0.8. Para probar esta rama, compila el APK de depuración y abre **Ajustes → Reproducción → Elegant Hi-Fi Engine**. Puedes elegir entre seis perfiles por dispositivo y ajustar hasta diez bandas. **Pure Hi-Fi** omite el procesamiento del motor y la normalización, pero Android no confirma la transparencia de la señal en el DAC.

En **Música del dispositivo**, la cabecera de la carpeta se mantiene fija. La búsqueda, el ordenamiento y la preparación de la cola local se ejecutan fuera del hilo de la interfaz.

[Arquitectura](docs/hifi/HIFI_ARCHITECTURE.md) · [Compatibilidad de audio](docs/hifi/HIFI_COMPATIBILITY.md) · [Pruebas y mediciones](docs/hifi/HIFI_TEST_REPORT.md)

## Capturas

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

- **[Descargar Elegant v14.0.8 APK](https://github.com/darwinsin822/Elegant/releases/download/v14.0.8/Elegant-v14.0.8.apk)** (32,4 MB · `Android 7.0+` · `ARM64 / ARMv7`)
- **[Versiones anteriores en GitHub Releases](https://github.com/darwinsin822/Elegant/releases)**
- **Paquete:** `com.elegant.music` (`versionCode 162`)
- **SHA-256:** `6fc77b3a7e08e373025197c86e4a262e4acd887256fbe9a595cb50af7ef8407d`

## Novedades de la versión 14.0.8

- **Discman:** nuevo tema con disco y carátula giratoria, pausa progresiva, número de pista, controles dedicados y diez colores persistentes. El giro sigue el RPM de Audio Studio; la carátula funciona con archivos locales y streaming.
- **Orden de álbumes locales:** las pistas se ordenan por disco, número de pista, numeración del archivo como respaldo y título alfabético al final; la reproducción respeta ese orden.
- **Limpieza de duplicados locales:** el menú `⋮` de una carpeta permite revisar y eliminar archivos idénticos conservando una copia de cada grupo.
- **Carátula embebida local:** las pistas locales muestran su portada embebida en Música del dispositivo y en el reproductor.
- **Letras:** en Ajustes → Reproducción, **Mantener pantalla encendida durante las letras** evita que se apague la pantalla mientras suena música y se ve la letra.
- **Sin Audio Pipeline ni Fidelity Score:** se retiran esas pantallas y telemetría; se conservan Audio Studio, ecualizador, ReplayGain, bucle A-B, monitor de pistas y el descargador heredado de ReChord.

---

## Características principales

- **Identidad Negro Obsidiana & Dorado Champán:** paleta propia (`#090A0D` / `#E8C882`) en toda la app, splash screen y logo adaptativo/monocromático.
- **Skins Vinyl, Picture Disc, Poster, Discman y Clásico:** vinilo giratorio con cinco acabados y brazo metálico, disco de arte, póster con letras expresivas, Discman con diez acentos y reproductor clásico.
- **ReChord Audio Studio:**
  1. **Vinyl Studio** (RPM `33⅓` / `45` / `78`, tamaño de etiqueta, intensidad de surcos y reflejo especular).
  2. **Scratch / Pitch Scrubbing** táctil sobre el disco giratorio.
  3. **Ecualizador gráfico de 12 bandas** con Preamp, Limitador suave y 8 presets audiófilos.
  4. **ReplayGain & Normalización** (*Off*, *Track*, *Album*, *Smart Auto*).
  5. **Memoria de volumen por salida / DAC** con límite seguro (*Safe Cap %*).
  6. **Monitor de buffer look-ahead** y estado *Gapless*.
  7. **Lead-In Silence configurable** (`0–500 ms`) y *Sample-Rate Switching*.
  8. **Modo horizontal** dedicado para Vinyl y Poster.
  9. **Bucle A-B interactivo** con marcadores en la barra de progreso y temporizador de sesión (*Fade-Out*).
- **Música del dispositivo:** álbumes ordenados por disco y pista con respaldo por numeración del archivo, búsqueda que conserva el orden, carátulas embebidas, detección de duplicados por carpeta y submenú `⋮` para excluir, renombrar o fijar carpetas.
- **Streaming, radio en vivo y música local** en una sola app sin anuncios, con letras sincronizadas, traducción/romanización, editor manual de letras estilo Musicolet y ajuste para mantener la pantalla encendida durante las letras.
- **Descargas offline:** se conserva el descargador heredado de ReChord con plantillas de ruta, ajustes de formato y cola de descargas; la descarga cifrada interna mantiene su propio flujo.
- **Optimizado para Android real:** binarios ARM64/ARMv7 únicamente, R8 y recursos gráficos optimizados.

---

## Compilación desde el código fuente

Requiere JDK 21, Android SDK 37.1, NDK r30 y CMake 4.1.2. En un clon nuevo de esta rama, prepara las revisiones usadas en la compilación de prueba. La base incluye `.gitmodules`, pero no registra los dos enlaces de submódulo en Git:

```bash
git clone https://github.com/MetrolistGroup/metroproto.git metroproto
git -C metroproto checkout --detach c65557e90e90c23e62101e69bbdc98af9f6c7ce5
git clone https://github.com/xiph/opus.git opusDecoder/src/main/jni/libopus
git -C opusDecoder/src/main/jni/libopus checkout --detach 8d6e81ca73c0d9258400e13ba508a34f65f6fba6
./gradlew :androidApp:assembleDebug --no-daemon --max-workers=1
```

El APK de prueba se genera en `androidApp/build/outputs/apk/debug/androidApp-debug.apk` y se instala como `com.elegant.music.debug`. Para compilar la variante de distribución usa `:androidApp:assembleRelease`.

Para actualizar una instalación existente, firma el APK con el mismo certificado. El APK de release usa `com.elegant.music` y excluye las ABIs x86/x86_64.

---

## Créditos y atribución

Elegant es un trabajo derivado que integra y adapta componentes de los siguientes proyectos de código abierto bajo licencia **GNU GPL-3.0** (véase [NOTICE](NOTICE) para el detalle completo):

| Proyecto | Autor / Titular | URL | Licencia | Qué se reutilizó | Qué se modificó |
| --- | --- | --- | --- | --- | --- |
| **MetroSpot** | DarwinSin (Darwin Pinargote Franco) | [github.com/darwinsin822/MetroSpot](https://github.com/darwinsin822/MetroSpot) | GPL-3.0 | Base de streaming InnerTubeX, descargas offline multi-motor, radio en vivo (Radio-Browser), música local, letras sincronizadas y arquitectura KMP | Rebrand completo a `com.elegant.music`, paleta Negro Obsidiana & Dorado Champán, integración de `ElegantPlayerHost` y optimización ARM64/WebP |
| **Metrolist** | Metrolist Project y colaboradores | [github.com/MetrolistGroup/Metrolist](https://github.com/MetrolistGroup/Metrolist) | GPL-3.0 | Arquitectura Kotlin Multiplatform / Compose, base de datos, cola de reproducción y cliente YouTube Music (base de MetroSpot) | Integración de skins alternativos en `PlayerScreen.kt` y tema visual propio de Elegant |
| **InnerTune** | Zion Huang (`@z-huang`) y colaboradores | [github.com/z-huang/InnerTune](https://github.com/z-huang/InnerTune) | GPL-3.0 | Antecesor directo en la cadena de derivación de Metrolist (estructura de cliente YouTube Music y núcleo InnerTube) | Heredado a través de Metrolist / MetroSpot con nueva capa de presentación y estudio de audio |
| **ReChord** | Marlon (`@dabestakoh`) y colaboradores | [github.com/dabestakoh/ReChord](https://github.com/dabestakoh/ReChord) | GPL-3.0 | Concepto visual e interfaz de reproductor Vinyl, Picture Disc, Poster, controles circulares y funciones audiófilas; descargador local y plantillas | Reimplementado en Compose Multiplatform dentro del árbol de MetroSpot + integración en `ReChordAudioStudioDialog`; Audio Path, Audio Pipeline y Fidelity Score retirados en 14.0.8 |
| **BitChord** | Kushagra Singh (`@kushagrasinghx`) y colaboradores | [github.com/kushagrasinghx/BitChord](https://github.com/kushagrasinghx/BitChord) | GPL-3.0 | Fundación técnica upstream de ReChord para arquitectura de reproducción y flujos base | Referenciado en la cadena de derivación de los módulos visuales y de audio de ReChord |
| **Mochy Music** | `@realidkroo` | [github.com/realidkroo/Mochy-Music](https://github.com/realidkroo/Mochy-Music) | GPL-3.0 | Concepto visual original de los skins *Vinyl* y *Poster* curvo con letras expresivas | Adaptado a la paleta dinámica por carátula y Dorado Champán de Elegant |
| **Auris** | `@OreoMuncher45` | [github.com/OreoMuncher45/Auris](https://github.com/OreoMuncher45/Auris) | GPL-3.0 | Concepto e interfaz de *Audio Fidelity UI* y medidor *Fidelity Score* (0–100) | Integración anterior de Audio Path y Fidelity Score retirada por imprecisión; se conserva la atribución del concepto |
| **Elegant Disc** | DarwinSin (Darwin Pinargote Franco) | [github.com/darwinsin822/ElegantDisc](https://github.com/darwinsin822/ElegantDisc) | GPL-3.0 | Tema **Discman** con disco y carátula giratoria, diez colores persistentes y controles dedicados | Adaptado a Elegant 14.0.8 con pausa progresiva, RPM de Audio Studio, carátula local/streaming y selector de temas |

---

## Cambios respecto de los proyectos originales

A partir del linaje de **MetroSpot / Metrolist / InnerTune** y los conceptos de **ReChord / BitChord / Mochy Music / Auris**, **Elegant** introduce las siguientes modificaciones propias documentadas en [CHANGELOG.md](CHANGELOG.md):

- **Identidad y empaquetado propios:** paquete `com.elegant.music`, esquema visual *Negro Obsidiana & Dorado Champán* (`#090A0D` / `#E8C882`), logotipo adaptativo/monocromático y splash screen propio.
- **Reproductor unificado (`ElegantNowPlayingScreen`):** skins intercambiables (`VINYL`, `PICTURE_DISC`, `POSTER`, `DISCMAN`, `DEFAULT`), brazo metálico animado por física de resorte, extracción dinámica de paleta por carátula y sincronización palabra por palabra (`WordTimestamp`).
- **Discman (`DiscmanPlayer`):** carátula giratoria con desaceleración progresiva al pausar, diez acentos persistentes, RPM heredado de Audio Studio y soporte de portadas locales embebidas y remotas.
- **ReChord Audio Studio (`ReChordAudioStudioDialog`):** panel unificado de controles (Vinyl Studio, Scratch/Pitch Scrubbing, EQ de 12 bandas con Preamp y Limitador, ReplayGain, memoria de volumen por DAC, buffer look-ahead/Gapless, Lead-In Silence, modo horizontal y bucle A-B con Fade-Out).
- **Gestión local:** orden de álbumes por disco/pista con respaldo por nombre de archivo, carátula embebida, detección de duplicados por carpeta y ajuste de pantalla encendida durante letras.
- **Optimización Android (ARM64/ARMv7, R8 y WebP):** el APK incluye las dos arquitecturas ARM y recursos gráficos optimizados.

---

## Licencia

**Elegant** se distribuye como software libre bajo la licencia **[GNU General Public License v3.0 (GPL-3.0)](LICENSE)**. El código fuente completo y correspondiente de esta aplicación está disponible públicamente en este repositorio (`https://github.com/darwinsin822/Elegant`), manteniendo intactos los avisos de copyright y licencia de todos los proyectos derivados (véase [NOTICE](NOTICE) y [CHANGELOG.md](CHANGELOG.md)).

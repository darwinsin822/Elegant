# Elegant Hi-Fi Engine — Verificación

Base: `fb67ef4`. La página se abre en Android desde Ajustes → Reproducción → Elegant Hi-Fi Engine. Para recuperar MetroEQ y la normalización previa, desactiva el motor. En Pure Hi-Fi se omiten ambos efectos, pero el volumen de seguridad, la velocidad y las transiciones del reproductor siguen aplicándose.

## Comprobaciones

- `python3 scripts/check_compose_resource_escapes.py`: correcto tras sustituir el escape de porcentaje por el recurso compartido.
- `git diff --check`: correcto.
- `adb devices`: sin dispositivos. No hay resultados físicos de salida o latencia.
- Primera ejecución de `:shared:desktopTest` con filtros Hi-Fi, ParametricEqualizer y Settings: 88 de 91 pasaron, incluidas las 19 de Hi-Fi. Fallaron `declaredTypesRoundTripForImplicitAndExplicitKeys`, `failedWritesDoNotUpdateTheCachedValue` y `unchangedValuesAreNotWrittenAgain`. Se separó el marcador de instalación de la preferencia exportable; las cuatro pruebas afectadas (tres corregidas y la de instalación) pasaron en la repetición.
- ktlint 1.8.0: los nuevos archivos Kotlin Hi-Fi pasan la comprobación.
- `:androidApp:compileDebugKotlin` y `:androidApp:assembleDebug`: correctos. APK debug en `androidApp/build/outputs/apk/debug/androidApp-debug.apk`, SHA-256 `f3603c6aab3ab744889c45bcd8c7ecb474dc4f497448d885828ddb73328f0b95`, versión 14.0.8, `com.elegant.music.debug`, ARM64/ARMv7. La primera compilación de pruebas Android falló por el retorno de `ByteBuffer.flip()` en el test nuevo; corregido. Pasaron 44 pruebas Android seleccionadas: 6 de `HiFiAudioProcessorTest`, 4 de `HiFiCapabilityDetectorTest`, 2 de `AudioOffloadEligibilityTest`, 6 de `EqualizerAudioProcessorTest`, 5 de `NormalizationAudioProcessorTest`, 4 de `MusicAudioSinkTest` y 17 de `AudioOutputRecoveryTest`.

- `apksigner verify --verbose` confirmó la firma v2 del APK debug.
- Regresión compartida: pasaron 59 pruebas de ecualización, 34 de migración y 7 de navegación.
- Regresión Android: inicialmente pasaron 111 de 120. Ocho pruebas de `ExoPlaybackPlayerTest` suponían una ruta sin DSP. Se hizo explícita esa configuración y se añadió una prueba de Balanced → Pure Hi-Fi. La prueba gapless también falló en aislamiento esperando `STATE_READY`. Se sustituyó el límite de 500 iteraciones por un plazo monotónico de 10 s para el hilo real de Media3, con salida inmediata si hay un error del reproductor. Se conservaron las comprobaciones de transición y sesión.
- `./gradlew :androidApp:testDebugUnitTest --tests '*ExoPlaybackPlayerTest' --max-workers=1 --no-daemon`: pasaron las 55 pruebas, sin omisiones, incluidas gapless y la conmutación de offload. El ajuste solo afecta a las pruebas; el APK mantiene la firma y el hash anteriores.

## Música local y ajustes de Metrolist

La compilación actualizada `:androidApp:assembleDebug` y la selección de `:androidApp:testDebugUnitTest` terminaron correctamente: 98 pruebas, sin fallos, errores ni omisiones. Incluyen 55 de ExoPlayer, 7 de música local, 7 de PlayerConnection, 10 de Hi-Fi, 17 de recuperación de salida y 2 de offload.

APK actualizado: `Elegant-HiFi-14.0.8-Apolo-debug.apk`, 76 892 684 bytes, paquete `com.elegant.music.debug` (162), ARM64 y ARMv7. Firma v2 verificada con el mismo certificado que el debug anterior. SHA-256: `45851cf622b3cf9274ca11eb55100f15a08836172356b320bcbf3ff204c366a4`.

En JDK 21 se comparó una referencia Java equivalente al orden anterior (minúsculas en cada comparación, `Locale.ROOT`) con `sortedForPlayback(TITLE_ASC)` de las clases Kotlin compiladas. Se usaron 10 000 títulos sintéticos «Canción Á» con sufijo aleatorio de 0 a 8999, semilla 42, 12 pasadas de calentamiento y 31 medidas por variante, alternando el orden. Se comprobó la igualdad de la lista completa en cada pasada.

| Ordenación | Mediana | Bytes asignados por el hilo (mediana) |
| --- | ---: | ---: |
| Referencia Java | 180,80 ms | 13 577 976 |
| Claves normalizadas una vez por pista | 43,36 ms | 972 264 |

Medición con `System.nanoTime()` y `ThreadMXBean` durante trabajo de compilación. No mide FPS, latencia de audio ni tiempo de respuesta de Android. En un dispositivo queda por comprobar el encabezado al desplazarse y regresar de una carpeta, las búsquedas rápidas, la reproducción al cambiar de pantalla y los ajustes con temas claro, oscuro y AMOLED y fuente ampliada.

## Rendimiento

Medición local con JDK 21 sobre las clases de la primera compilación compartida. Se usaron bloques estéreo de 10 ms, 500 de calentamiento y 1 000 cronometrados por combinación con `System.nanoTime`. La tabla indica el rango entre los cinco perfiles DSP; Pure Hi-Fi omite la cadena.

| Frecuencia | Mediana (µs) | Percentil 95 (µs) |
| --- | ---: | ---: |
| 44,1 kHz | 28,77–92,28 | 42,00–493,85 |
| 48 kHz | 11,59–53,07 | 14,95–69,16 |
| 96 kHz | 22,40–100,06 | 29,36–148,70 |
| 192 kHz | 51,41–195,05 | 65,02–260,96 |

`ThreadMXBean` registró 0 bytes asignados por el hilo en otros 1 000 bloques por combinación con parámetros estables. La medición abarca `HiFiDspChain.process` en JVM, no Media3, cambios de perfil, el medidor, Android ni el tiempo hasta la salida audible.

La cadena procesa bloques de hasta 100 ms. Los dos búferes Float32, el búfer Double del EQ y la salida PCM16 reservan en conjunto 18 bytes por muestra intercalada, sin contar estados, cabeceras ni la cadena anterior durante la transición. En estéreo a 48 kHz son 172 800 bytes y a 192 kHz, 691 200 bytes. Es un cálculo de capacidad, no una medida de RAM del proceso ni de latencia. El cambio entre perfiles activos procesa dos cadenas durante 10 ms.

## Pruebas pendientes en Android

1. Comparar una instalación limpia y una actualización con MetroEQ configurado. Cambiar de altavoz a USB y regresar. Comprobar la selección tras reiniciar.
2. Reproducir una fuente PCM conocida y otra comprimida. Comparar frecuencia, canales y codificación con `adb shell dumpsys media.audio_flinger`. El formato del AudioTrack no certifica la salida física.
3. Alternar perfiles durante una señal continua a volumen seguro. Revisar saltos, reducción de ganancia, silencios, crossfade y límites de volumen. Repetir con Bluetooth y cable.
4. Con el medidor abierto y cerrado, registrar underruns, CPU, memoria y consumo en el mismo dispositivo. Medir latencia con un bucle físico. Para demostrar transparencia se necesita comparar la salida digital con las muestras de referencia.
5. Revisar TalkBack, texto ampliado y temas claro y oscuro. Probar edición con deslizadores, guardado de presets y confirmación de restauración.

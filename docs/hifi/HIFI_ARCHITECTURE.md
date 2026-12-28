# Elegant Hi-Fi Engine — Arquitectura

Motor de audio modular para Android que amplía la cadena de procesamiento existente de Elegant sin sustituir a Media3/ExoPlayer ni al analizador espectral `AudioSpectrumMeter`.

## Alcance

- Procesamiento interno en Float32 (`HiFiDspChain`), con entrada y salida PCM16 o PCM_FLOAT.
- Ecualizador paramétrico de hasta 10 bandas con filtros RBJ (`PK`, `LSC`, `HSC`, `LPQ`, `HPQ`), ganancia ±24 dB, Q 0,1–18 y frecuencia 20 Hz–20 kHz.
- Cadena DSP: normalización heredada (si corresponde) → EQ paramétrica y graves/preamp → compresor opcional → escena espacial opcional → limitador → salida. La detección de silencio instantáneo y los procesadores de Media3 permanecen al final de la cadena.
- Seis perfiles: `PURE_HIFI`, `SPEAKER_PRO`, `DEEP_BASS`, `STUDIO_PRO`, `SPATIAL_SOUND` y `BALANCED`.
- Perfil activo independiente por dispositivo de salida (`type=...:name=...`), con presets guardados y restauración de valores por defecto.
- Estado honesto de fuente, salida y Bit-Perfect; sin indicadores de calidad ficticios.

## Estructura de archivos

| Archivo | Responsabilidad |
| --- | --- |
| `shared/src/commonMain/kotlin/com/metrolist/shared/hifi/HiFiModels.kt` | Modelos serializables de perfiles, bandas, parámetros, presets, configuración y codec JSON |
| `shared/src/commonMain/kotlin/com/metrolist/shared/hifi/HiFiDspChain.kt` | Cadena DSP Float32 en tiempo real con buffers preasignados |
| `shared/src/commonMain/kotlin/com/metrolist/shared/hifi/HiFiEngine.kt` | Estado activo, selección por dispositivo, edición, presets, reset y snapshot atómico para audio |
| `shared/src/commonMain/kotlin/com/metrolist/shared/hifi/HiFiStatus.kt` | Clasificación de fuente, rutas, evaluación de Bit-Perfect y estado observable de UI |
| `androidApp/src/main/kotlin/com/metrolist/android/playback/HiFiAudioProcessor.kt` | Procesador Media3 (PCM16/PCM_FLOAT) con buffers reutilizables |
| `androidApp/src/main/kotlin/com/metrolist/android/playback/HiFiCapabilityDetector.kt` | Construcción del estado honesto a partir de `PlaybackResource`, `AudioTrackConfig` y ruta de salida |
| `shared/src/commonMain/kotlin/com/metrolist/shared/ui/hifi/HiFiSettingsScreen.kt` | Página de Ajustes «Elegant Hi-Fi Engine» |

Los archivos modificados de integración son `SilenceSkippingSupport.kt`, `ExoPlaybackPlayer.kt`, `EqualizerAudioProcessor.kt`, `NormalizationAudioProcessor.kt`, `AudioOffloadEligibility.kt`, `AudioOutputDiagnostics.kt`, `AudioOutputRecovery.kt`, `Settings.kt`, `PreferenceKeys.kt` y el registro de páginas de Ajustes.

## Flujo de procesamiento Android

```
Decoder Media3 → NormalizationAudioProcessor (salvo Pure Hi-Fi)
  → HiFiAudioProcessor (Float32 interno: ParametricEqualizer sin limitador → compresor → espacial → limitador)
  → EqualizerAudioProcessor (bypass si Hi-Fi activo; alimenta AudioSpectrumMeter con PCM posterior)
  → SilenceDetectorAudioProcessor → DefaultAudioSink / AudioTrack
```

- `HiFiAudioProcessor` procesa hasta 100 ms por llamada y deja el resto en el búfer de Media3. Reserva los búferes al iniciar el flujo. Los biquads calculan en Double sobre PCM de trabajo Float32.
- El estado de parámetros se publica como snapshot inmutable (`HiFiDspSnapshot`) desde `HiFiEngine`; el hilo de audio solo lee referencias volátiles.
- El observador prepara la cadena siguiente fuera de `queueInput`. Al cambiar entre perfiles DSP se mezclan ambas salidas durante 10 ms. Al entrar en bypass la copia es inmediata para conservar los bytes. La continuidad audible y las reconfiguraciones de offload requieren pruebas físicas.
- El limitador es de latencia cero con retención de pico y liberación suave (sin lookahead que recorte colas entre pistas).

## Perfiles y persistencia

- `Settings` guarda `hiFiEngineEnabled`, `hiFiActiveProfile` y `hifiConfigJson` (overrides por perfil, presets y perfil por dispositivo). `hiFiInitialSetup` marca solo la cohorte inicial para distinguir una instalación nueva de una existente sin escribir preferencias de audio durante la migración.
- Un almacén vacío antes de las migraciones parte con `BALANCED` activo. Si ya hay preferencias y no hay elección Hi-Fi, se mantiene la cadena anterior. Los dispositivos con el mismo tipo y nombre comparten selección. Los ajustes de cada perfil son comunes a las salidas que lo eligen.
- `PURE_HIFI` no admite edición y fuerza bypass de la cadena Hi-Fi, del EQ heredado y de la normalización. El EQ heredado se conserva deshabilitado lógicamente, sin borrar su configuración, para restaurar el comportamiento al desactivar el motor.
- El EQ paramétrico no tiene limitador propio dentro de `HiFiDspChain` (`limiterEnabled = false` en su constructor interno); el limitador configurable de la cadena Hi-Fi es el único responsable del control de picos.

## Clasificación de calidad y Bit-Perfect

La evaluación separa fuente, procesamiento y salida:

- **Fuente**: códec/MIME + frecuencia + profundidad cuando se conocen. WAV u Ogg por sí solos no identifican la codificación. `hiRes` describe la fuente sin pérdida por encima de 48 kHz o 16 bits, nunca la salida.
- **Salida**: ruta (`AudioDeviceInfo`), frecuencia, codificación, canales y offload reportados por Media3.
- **Estados Bit-Perfect**:
  - `CONFIRMED`: reservado para evidencia externa de transparencia. El adaptador actual no lo emite: el offload y la coincidencia de frecuencias no demuestran que el DAC reciba los mismos bits.
  - `DSP_ACTIVE`: perfil Hi-Fi con DSP, EQ heredado activo, normalización, omisión de silencio instantánea, cambio de velocidad/tono, crossfade en curso o volumen/fade distinto de la unidad.
  - `UNAVAILABLE`: Bluetooth, fuente con pérdida o discrepancia de frecuencia de salida.
  - `NOT_VERIFIABLE`: caso típico del mezclador compartido de Android o cuando la API no expone una ruta directa comprobable.
- El offload se desactiva cuando `HiFiEngine` procesa DSP activo. En `PURE_HIFI`, si las demás condiciones lo permiten, puede volver a habilitarse para aspirar a ruta directa.

## Integración con el ecualizador existente

- Cuando el motor Hi-Fi está habilitado, `EqualizerAudioProcessor` recibe una configuración identidad y omite el procesamiento del EQ heredado; su configuración persistida no se modifica.
- `AudioSpectrumMeter` se sigue alimentando desde `EqualizerAudioProcessor`, por lo que recibe el PCM posterior al motor Hi-Fi. El visualizador de la página Hi-Fi consume `AudioSpectrumMeter` sin crear un segundo analizador.
- El analizador y el medidor de reducción de ganancia permanecen activos solo mientras la pantalla Hi-Fi los solicita; el medidor de reducción combina reducción del EQ heredado y del procesador Hi-Fi.

## Coste y límites

- Procesamiento por muestra en Double/Float con coeficientes cacheados; sin asignaciones en el camino caliente normal.
- Sin NDK, Oboe, FFmpeg adicional ni dependencias nuevas.
- La salida final del sink Android sigue siendo PCM16 en la configuración actual (`setEnableFloatOutput(false)`), por lo que el beneficio Float32 es interno; no se afirma salida Float32 al hardware.

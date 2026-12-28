# Elegant Hi-Fi Engine — Matriz de compatibilidad

## Formatos y códecs

| Formato / códec | Clasificación | Procesamiento Hi-Fi | Bit-Perfect |
| --- | --- | --- | --- |
| FLAC / ALAC / PCM identificado, incluido WAV con PCM confirmado | Sin pérdida; Hi-Res de fuente si > 48 kHz o > 16 bits | Depende del decodificador; la cadena interna trabaja Float32 | `NOT_VERIFIABLE` si coinciden las frecuencias |
| FLAC/ALAC 44,1–48 kHz 16 bits | Sin pérdida, no Hi-Res | Igual | Igual |
| AAC / MP3 / Opus / Vorbis | Con pérdida | Igual | `UNAVAILABLE` (fuente con pérdida) |
| Códec no identificado | Desconocido | Igual | `NOT_VERIFIABLE` o `UNAVAILABLE` por formato |

Nota: la disponibilidad real de frecuencia/profundidad depende de lo que Media3 reporte en `PlaybackResource` y del `AudioTrackConfig` de salida; la app no inventa esos datos.

## Salidas

| Ruta | DSP Hi-Fi | Bit-Perfect |
| --- | --- | --- |
| Altavoz integrado | En PCM compatible | `NOT_VERIFIABLE` |
| Auriculares con cable / USB | En PCM compatible | `NOT_VERIFIABLE` incluso con offload |
| Bluetooth A2DP / LE / SCO / audífono | Sí | `UNAVAILABLE` |
| HDMI / línea / dock | En PCM compatible | `NOT_VERIFIABLE` |
| Salida no identificada | Sí | `NOT_VERIFIABLE` |

## Estados de procesamiento

| Condición | Estado Bit-Perfect | Motivo |
| --- | --- | --- |
| Perfil Hi-Fi con parámetros activos | `DSP_ACTIVE` | `DSP_PROFILE_ACTIVE` |
| Motor Hi-Fi apagado con EQ heredado activo | `DSP_ACTIVE` | `LEGACY_DSP_ACTIVE` |
| Normalización activa | `DSP_ACTIVE` | `NORMALIZATION_ACTIVE` |
| Omisión de silencio instantánea activa | `DSP_ACTIVE` | `SILENCE_SKIP_ACTIVE` |
| Velocidad o tono distintos de 1 | `DSP_ACTIVE` | `SPEED_PITCH_ACTIVE` |
| Crossfade en curso | `DSP_ACTIVE` | `CROSSFADE_ACTIVE` |
| Volumen/fade distinto de unidad | `DSP_ACTIVE` | `VOLUME_SCALING` |
| Ruta con evidencia externa de transparencia (solo prueba del modelo) | `CONFIRMED` | `CONFIRMED_HARDWARE_PATH` |
| Perfil `PURE_HIFI` sin ruta directa verificable | `NOT_VERIFIABLE` | `HARDWARE_PATH_UNVERIFIED` |

## Compatibilidad por plataforma

| Plataforma | Soporte |
| --- | --- |
| Android (API 24+) | Motor DSP, procesador Media3, detección de ruta y página de Ajustes habilitada |
| Desktop | Código compartido; la página no se expone y el `AudioRenderer` de escritorio no cambia |
| iOS | Sin integración en el tap de audio ni página visible; compilación no comprobada |

## Verificación pendiente en hardware

- Pruebas auditivas y de latencia en altavoz, cable, USB y Bluetooth.
- Confirmación de offload y formatos Hi-Res reales por decodificador/dispositivo.
- Comportamiento de AudioTrack y AudioFlinger en fabricantes concretos.

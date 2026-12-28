# Elegant Hi-Fi Engine — Plan de implementación

Ejecutado por fases sobre la rama `feat/elegant-hifi-engine` (worktree separado de `origin/main`).

| Fase | Contenido | Estado |
| --- | --- | --- |
| 0 | Auditoría de cadena Media3, EQ, normalización, offload, ajustes y visualizador | Completada |
| 1 | Modelos, perfiles, persistencia, migración, motor y clasificación de formato | Implementada |
| 2 | Núcleo DSP Float32 (EQ paramétrica, graves, compresor, espacial, limitador) y sanitización | Implementada |
| 3 | Procesador Android Hi-Fi, bypass del EQ heredado, supresión de normalización en Pure Hi-Fi y offload condicionado | Implementada |
| 4 | Detección de dispositivo/ruta/formato y estados honestos de Bit-Perfect | Implementada; verificación de hardware pendiente |
| 5 | Selección independiente por dispositivo, presets, reset y cambio en caliente | Implementada |
| 6 | Página «Elegant Hi-Fi Engine» en Ajustes, EQ interactivo, medidor espectral reutilizado, avanzado y accesibilidad | Revisión visual pendiente |
| 7 | Pruebas unitarias, regresión de módulos y documentación de resultados | [Informe](HIFI_TEST_REPORT.md) |
| 8 | Documentación, changelog, compilación APK debug y entrega | [Informe](HIFI_TEST_REPORT.md) |

## Decisiones clave

- Reutilizar `ParametricEqualizer` (filtros RBJ) sin su limitador interno y el analizador `AudioSpectrumMeter` existente.
- Usar `SettingsMainSwitch`, `SettingsItemGroup` y `SettingsConfirmDialog` de Metrolist para activación, perfiles, filtros y confirmación. Los gráficos leen los niveles al dibujar para evitar recomponer el resto de los ajustes en cada muestra.
- Mantener un único procesador Hi-Fi en la cadena Media3 (`HiFiAudioProcessor`) en lugar de motores paralelos.
- No usar C++/NDK/Oboe ni dependencias nuevas.
- No reclamar Bit-Perfect sin evidencia positiva; usar `NOT_VERIFIABLE` como estado honesto por defecto en el mezclador Android.
- No publicar, hacer commit ni push sin autorización explícita.

## Limitaciones conocidas

- Sin dispositivo/emulador Android conectado: no se verifican latencia real, consumo de CPU, salida audible, rutas USB/Bluetooth, offload real ni capturas visuales.
- El sink Android continúa con salida PCM16 (`setEnableFloatOutput(false)`); Float32 es interno.
- Las pruebas instrumentadas y de audio físico quedan pendientes para validación manual.

# Elegant Hi-Fi Engine — Changelog de implementación

## Añadido

- Motor Hi-Fi compartido (`HiFiEngine`, `HiFiDspChain`) con perfiles `PURE_HIFI`, `SPEAKER_PRO`, `DEEP_BASS`, `STUDIO_PRO`, `SPATIAL_SOUND` y `BALANCED`.
- Ecualizador paramétrico de 10 bandas con bandas editables (frecuencia, ganancia, Q, tipo, activación), preajuste automático de headroom, graves, compresor opcional, escena espacial mono-segura, limitador configurable y presets.
- Persistencia por perfil y por dispositivo de salida, reset por perfil y restauración global.
- Clasificación honesta de fuente y evaluación de Bit-Perfect con estados `CONFIRMED`, `NOT_VERIFIABLE`, `UNAVAILABLE` y `DSP_ACTIVE`.
- Procesador `HiFiAudioProcessor` para Media3 (PCM16/PCM_FLOAT) con buffers reutilizables y sin asignaciones en el bucle normal.
- Página «Elegant Hi-Fi Engine» en Ajustes Android con estado, perfiles, visualizador espectral reutilizado, EQ interactivo, ajustes avanzados, presets y reset.
- Pruebas unitarias compartidas de DSP, estado, clasificación y motor, y pruebas Android del procesador Hi-Fi.

## Cambiado

- `ExoPlaybackPlayer` supervisa preferencias Hi-Fi, publica estado de salida/fuente/Bit-Perfect y condiciona offload al DSP activo.
- `EqualizerAudioProcessor` omite el EQ heredado cuando el motor Hi-Fi está activo y comparte el medidor de reducción de ganancia.
- `NormalizationAudioProcessor` se suprime en `Pure Hi-Fi`.
- `ParametricEqualizer` permite desactivar su limitador interno para que la cadena Hi-Fi controle el limitador.
- `AudioOutputSignal`/`AudioOutputRecoveryState` conservan tipo, nombre y clave del dispositivo enrutado.
- `AudioOffloadEligibility` incorpora `hiFiDspActive`.
- `Settings` incorpora claves Hi-Fi y migración para conservar la cadena sonora previa en instalaciones existentes.
- Registro de Ajustes añade `SettingsPageId.HIFI`, entrada en Reproducción y página en Android.
- Recursos de texto nuevos en `values/strings.xml` (inglés base), sin tocar catálogos de otros idiomas.

## Documentación

- `docs/hifi/HIFI_ARCHITECTURE.md`
- `docs/hifi/HIFI_IMPLEMENTATION_PLAN.md`
- `docs/hifi/HIFI_TEST_REPORT.md`
- `docs/hifi/HIFI_COMPATIBILITY.md`
- `docs/hifi/HIFI_CHANGELOG.md`

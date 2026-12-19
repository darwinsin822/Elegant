# Constitución — Elegant Linux Mint Cinnamon

1. **Cero Regresiones:** Ningún cambio debe degradar o eliminar funcionalidad de `:androidApp`, `:shared` ni `:desktopApp`.
2. **Identidad Elegant:** Paleta *Negro Obsidiana* (`#090A0D`) y *Dorado Champán* (`#E8C882`), nombre `Elegant` e ícono oficial en ventana, `.desktop`, `.deb` y `AppImage`.
3. **Reutilización KMP:** Reutilizar **InnerTubeX** y el módulo `shared/.../ui/player/rechord/` sin duplicar lógica.
4. **Adaptación real a Linux:** Reportar `PipeWire / PulseAudio / ALSA` y motor de audio de escritorio en `AudioPipelineInfo` sin alterar los valores por defecto de Android.
5. **Presupuesto de RAM seguro:** En este host (7.7 GiB total) ejecutar Gradle siempre con `--no-daemon --max-workers=1`.
6. **Empaquetado dual:** Entregar paquete `.deb` instalable y `AppImage` portable con integración completa para Linux Mint Cinnamon (`.desktop`, ícono, `StartupWMClass`, MPRIS).

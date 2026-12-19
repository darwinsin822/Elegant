#!/usr/bin/env bash
# Empaquetado dual de Elegant para Linux Mint Cinnamon (.deb + AppImage)
set -euo pipefail

root_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$root_dir"

echo "=== [1/2] Compilando Elegant (.deb) para Linux Mint Cinnamon ==="
./gradlew :desktopApp:packageDeb -Pmetrolist.debug=false --no-daemon --max-workers=1

deb_file="$(find desktopApp/build/compose/binaries/main/deb -maxdepth 1 -name '*.deb' | head -n 1)"
if [[ -n "$deb_file" ]]; then
    echo "✅ Paquete .deb generado: $deb_file"
else
    echo "⚠️ No se encontró archivo .deb en desktopApp/build/compose/binaries/main/deb"
fi

echo "=== [2/2] Compilando Elegant (AppImage portable) ==="
./gradlew :desktopApp:createReleaseDistributable -Pmetrolist.debug=false --no-daemon --max-workers=1

mkdir -p dist/Elegant.AppDir/usr/bin dist/Elegant.AppDir/usr/share/icons/hicolor/512x512/apps
cp -r desktopApp/build/compose/binaries/main-release/app/Elegant/* dist/Elegant.AppDir/
cp packaging/linux/elegant.desktop dist/Elegant.AppDir/elegant.desktop
cp assets/elegant-logo.png dist/Elegant.AppDir/elegant.png
cp assets/elegant-logo.png dist/Elegant.AppDir/usr/share/icons/hicolor/512x512/apps/elegant.png

cat > dist/Elegant.AppDir/AppRun <<'EOF'
#!/usr/bin/env bash
HERE="$(dirname "$(readlink -f "${0}")")"
exec "$HERE/bin/Elegant" "$@"
EOF
chmod +x dist/Elegant.AppDir/AppRun

if [[ -x "$root_dir/tools/appimagetool.AppImage" ]]; then
    env -u SOURCE_DATE_EPOCH "$root_dir/tools/appimagetool.AppImage" \
        --appimage-extract-and-run dist/Elegant.AppDir dist/Elegant-x86_64.AppImage
    chmod +x dist/Elegant-x86_64.AppImage
    echo "✅ AppImage generado: dist/Elegant-x86_64.AppImage"
else
    echo "ℹ️ appimagetool no está en tools/appimagetool.AppImage; AppDir listo en dist/Elegant.AppDir"
fi

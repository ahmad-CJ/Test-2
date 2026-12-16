# CAD Viewer (Android)

Opens **DWG and DXF** drawings directly on the phone. Kotlin + Jetpack Compose UI; DWG decoding by
[LibreDWG](https://github.com/LibreDWG/libredwg) (GPL-3.0) compiled into the app through the NDK.
DWG files are read natively and handed to the renderer internally; nothing is uploaded and no manual conversion is needed.

## Build the APK (no local setup)
1. Create a GitHub repository and push this folder (keep `.github/workflows/build.yml`).
2. Open the **Actions** tab. The *Build APK* workflow starts on push (or run it manually).
3. When it finishes, download the **cad-viewer-debug-apk** artifact, unzip it, install `app-debug.apk`.

If the build fails, copy the red error lines from the Actions log. The most likely points are the
LibreDWG cross-compile (step "Build LibreDWG for Android") and the NDK/CMake step.

## Features (v0.1)
DWG + DXF open, open-with from file managers, pan/pinch zoom, fit, layers with counts, snap-to-vertex
distance measuring (distance, Δx, Δy, angle), block/INSERT expansion, bulge arcs, text, dark/light theme.

## Roadmap
Layouts/paper space, hatches and solids, SHX fonts, calibration of scale, area/polyline measure,
markups and export, PDF export, spatial index for very large drawings, release signing.

## License
LibreDWG is GPL-3.0, so this app must be distributed under GPL-3.0 (source available) if you share the APK.

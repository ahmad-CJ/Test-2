# CAD Viewer (Android)

Opens **DWG and DXF** drawings directly on the phone. Kotlin + Jetpack Compose UI; DWG decoding by
[LibreDWG](https://github.com/LibreDWG/libredwg) (GPL-3.0) compiled into the app through the NDK.
DWG files are read natively and handed to the renderer internally; nothing is uploaded and no manual conversion is needed.

## Build the APK (no local setup)
**Important:** if GitHub added `.github/workflows/cmake-multi-platform.yml`, delete it. Only `build.yml` should remain.

1. Create a GitHub repository and push this folder (keep `.github/workflows/build.yml`).
2. Open the **Actions** tab. The *Build APK* workflow starts on push (or run it manually).
3. When it finishes, download the **cad-viewer-debug-apk** artifact, unzip it, install `app-debug.apk`.

If the build fails, copy the red error lines from the Actions log. The most likely points are the
LibreDWG cross-compile (step "Build LibreDWG for Android") and the NDK/CMake step.

## Features (v0.1)
DWG + DXF open, open-with from file managers, pan/pinch zoom, fit, layers with counts, snap-to-vertex
measuring (distance, polyline length, area and perimeter), vector PDF export, share and print, built-in sample drawings, block/INSERT expansion, bulge arcs, text, dark/light theme.

## Roadmap
Layouts/paper space, hatches and solids, SHX fonts, scale calibration,
drawing/editing tools, DXF export, spatial index for very large drawings, release signing.

## License
LibreDWG is GPL-3.0, so this app must be distributed under GPL-3.0 (source available) if you share the APK.

## Ads (test mode)
The app shows a Google **test** banner (Next-Gen SDK). Before publishing: replace the IDs in `Ads.kt` and the manifest, add UMP consent for EEA/UK, and resolve the GPL vs. proprietary SDK question below. Set `Ads.ENABLED = false` to turn ads off.

## Licensing note
LibreDWG is GPL-3.0. Private use is fine. Distributing an APK that combines it with Google's closed-source ads SDK is legally risky. For a commercial release replace LibreDWG with a commercially licensed engine (e.g. ODA Drawings SDK).

## Google Play
See `store/RELEASE_CHECKLIST.md`, `store/listing_en.md`, `store/listing_ar.md`, `store/data_safety_and_forms.md`. Publish `docs/` with GitHub Pages (Settings > Pages > Deploy from branch > /docs) for the privacy policy URL.

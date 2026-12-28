# Changelog

## 1.0.0 — 2026-12-28
- Initial MIT-licensed release of `tilting-sheet` for Kotlin Android (Jetpack Compose and Views/Fragments).
- Cooperative background scaling, dynamic rounded-corner clipping, backdrop color reveal, optional 3D `rotationX` tilt, vertical shift, downward drag haptic detent, and recursive multi-level nested sheet stacking.
- Six brand-neutral presets: `RecessedSheet`, `PerspectiveTilt`, `SubtleCard`, `DeepStack`, `DimFallback`, and `Custom` (plus the `TiltSheetPresets.custom(...)` builder).
- Added `animationDelayMs` support for both Jetpack Compose (`tween(delayMillis = ...)`) and View/Fragment (`setStartDelay(...)`) animations.
- Full input validation in `TiltSheetConfig` and Maven POM + JitPack publishing metadata.

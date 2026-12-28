# `tilting-sheet` (Kotlin / Android)

A beginner-friendly, MIT-licensed Android library that recedes and tilts your screen backwards whenever a modal bottom sheet opens — complete with dynamic rounded corners, interactive swipe-to-dismiss gestures, haptic detent feedback, configurable animation delay, and automatic **nested sheet stacking**.

Supports **both**:
- **Jetpack Compose** (`com.tiltingsheet.compose.*`)
- **Classic Views / Fragments** (`com.tiltingsheet.view.*`)

> **Ready-to-copy example files** are included in [`./examples/`](./examples/):
> - [`BasicMainActivity.kt`](./examples/BasicMainActivity.kt) — Complete minimal app in one file
> - [`AllPresetsExample.kt`](./examples/AllPresetsExample.kt) — Every preset (`RecessedSheet`, `PerspectiveTilt`, `SubtleCard`, `DeepStack`, `DimFallback`, `Custom`) side by side
> - [`NestedSheetsExample.kt`](./examples/NestedSheetsExample.kt) — Sheet inside a sheet, scrolling, and per-sheet preset override
> - [`FragmentViewExample.kt`](./examples/FragmentViewExample.kt) — XML / Fragment setup (no Compose required)

---

## Where Everything Goes (2-Minute Mental Model)

You only touch **3 files** in a standard Android Compose project:

```text
YourAndroidApp/
├── settings.gradle.kts          ← 1. Tell Gradle where to find the library
└── app/
    ├── build.gradle.kts         ← 2. Add the dependency line
    └── src/main/java/.../
        ├── MainActivity.kt      ← 3. Wrap your app ONCE in TiltSheetHost { ... }
        └── HomeScreen.kt        ←    Put TiltSheet(...) right next to any button/card
```

- **Wrap `TiltSheetHost` only ONCE** at the root of your app (usually in `MainActivity.kt` inside `setContent { ... }`).
- **Do NOT wrap every screen** in its own `TiltSheetHost` — otherwise nested sheets and full-screen scaling won't coordinate properly.
- **Put `TiltSheet` anywhere inside `TiltSheetHost`** (even inside a scrolling `LazyColumn` card!). It automatically portals itself above your transformed screen so nothing ever gets clipped.

---

## Step 1: Install the Package

Android/Kotlin libraries are installed through **Gradle** (instead of `npm install`). Pick whichever option fits your project:

### Option A: JitPack (Best for GitHub — works like npm for Android)

1. This repository includes `jitpack.yml` and is tagged at `v1.0.0` (replace with any newer release tag).
2. Open your **root** `settings.gradle.kts` and add JitPack:

```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io") // ← add this line
    }
}
```

3. Open **`app/build.gradle.kts`** (the module file, NOT the root one) and add:

```kotlin
dependencies {
    implementation("com.github.kaustabhws:tilting-sheet-kotlin:1.0.0")
}
```

4. Click **Sync Now** in Android Studio.

### Option B: Maven Local (Quickest local testing, no internet needed)

From the `kotlin/` folder:

```bash
./gradlew :tilting-sheet:publishToMavenLocal
```

Then in your project's **`settings.gradle.kts`**:

```kotlin
dependencyResolutionManagement {
    repositories {
        mavenLocal() // ← add this line
        google()
        mavenCentral()
    }
}
```

And in **`app/build.gradle.kts`**:

```kotlin
dependencies {
    implementation("com.tiltingsheet:tilting-sheet:1.0.0")
}
```

### Option C: Drop-in `.aar` file

Copy `tilting-sheet-1.0.0.aar` into `app/libs/`, then in **`app/build.gradle.kts`**:

```kotlin
dependencies {
    implementation(files("libs/tilting-sheet-1.0.0.aar"))
}
```

*(If your project doesn't already have them, also include Compose BOM `2024.10.01+` for Compose APIs, or `com.google.android.material:material:1.12.0+` + `androidx.fragment:fragment-ktx:1.8.5+` for View/Fragment APIs.)*

### Option D: Local Gradle Module

Copy the `tilting-sheet/` folder next to `app/`, add `include(":tilting-sheet")` to `settings.gradle.kts`, and add `implementation(project(":tilting-sheet"))` to `app/build.gradle.kts`.

**Requirements:** `minSdk 24+`, `compileSdk 35`, Java 17, Kotlin `2.0+`.

---

## Step 2: Copy-Paste Minimal App (`MainActivity.kt`)

Replace your `MainActivity.kt` (keep your own `package ...` line at the top):

```kotlin
package com.example.myapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tiltingsheet.TiltSheetPresets
import com.tiltingsheet.compose.TiltSheet
import com.tiltingsheet.compose.TiltSheetHost
import com.tiltingsheet.compose.rememberTiltSheetState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Wrap your ENTIRE app ONCE here:
            TiltSheetHost(config = TiltSheetPresets.PerspectiveTilt) {
                HomeScreen()
            }
        }
    }
}

@Composable
fun HomeScreen() {
    val detailsSheet = rememberTiltSheetState()

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("My Home Screen", fontSize = 24.sp)
        Spacer(Modifier.height(16.dp))
        Button(onClick = { detailsSheet.show() }) {
            Text("Open Details Sheet")
        }
    }

    TiltSheet(
        state = detailsSheet,
        sheetBackgroundColor = Color(0xFF18181E),
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text("Details Sheet", color = Color.White, fontSize = 22.sp)
            Spacer(Modifier.height(8.dp))
            Text("Swipe down, tap outside, tap X, or press Back.", color = Color(0xFFB0B0BC))
            Spacer(Modifier.height(20.dp))
            Button(onClick = { detailsSheet.hide() }, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
        }
    }
}
```

---

## Step 3: Pick or Customize a Preset (All 6 Examples)

Pass any preset into `TiltSheetHost(config = ...)` (for the whole app) **or** into an individual `TiltSheet(config = ...)` (to override just one sheet).

### 1. `RecessedSheet` — Crisp flat shrink, no 3D tilt
Best for clean, modern detail drawers where you want rounded corners and scale without perspective tilt (`0.92` scale, `32dp` corners, `0°` tilt, `350ms`).

```kotlin
TiltSheetHost(config = TiltSheetPresets.RecessedSheet) {
    MyApp()
}
```

### 2. `PerspectiveTilt` — 3D backward tilt
Best for venue details, offers, and hero modals where the screen visibly tilts backward (`0.90` scale, `32dp` corners, `6.5°` tilt, `16dp` shift, `360ms`).

```kotlin
TiltSheetHost(config = TiltSheetPresets.PerspectiveTilt) {
    MyApp()
}
```

### 3. `SubtleCard` — Gentle lift
Best for lightweight filters, sort menus, and quick option pickers (`0.95` scale, `24dp` corners, `2.5°` tilt, `8dp` shift, `300ms`).

```kotlin
TiltSheetHost(config = TiltSheetPresets.SubtleCard) {
    MyApp()
}
```

### 4. `DeepStack` — Dramatic depth recession
Best for full-height stacked flows and multi-step booking sheets (`0.88` scale, `36dp` corners, `9.0°` tilt, `22dp` shift, `400ms`).

```kotlin
TiltSheetHost(config = TiltSheetPresets.DeepStack) {
    MyApp()
}
```

### 5. `DimFallback` — No movement (Accessibility / reduced motion)
Best when you want to disable scaling/tilting and show a dim scrim instead (plus API 31+ window blur in View/Fragment mode).

```kotlin
TiltSheetHost(config = TiltSheetPresets.DimFallback) {
    MyApp()
}
```

### 6. `Custom` — Control everything (scale, radius, tilt, delay, haptics, height)
Use `TiltSheetPresets.custom(...)` to customize any value:

```kotlin
val myCustomConfig = TiltSheetPresets.custom(
    targetScale = 0.86f,             // Shrink background to 86%
    restingCornerRadiusDp = 0f,      // Corner radius when no sheet is open
    openCornerRadiusDp = 38f,        // Corner radius when recessed
    tiltAngleDegrees = 10f,          // 3D backward tilt around X axis
    pivotYFraction = 0.88f,          // Anchor tilt (0 = top, 0.5 = center, 1 = bottom)
    cameraDistanceMultiplier = 15f,  // Perspective strength
    translateYDp = 18f,              // Vertical framing shift
    backdropColorArgb = 0xFF0A0A0D,  // Color revealed behind recessed screen
    scrimMaxAlpha = 0.45f,           // Dark overlay opacity
    animationDurationMs = 420L,      // Open/close animation duration
    animationDelayMs = 60L,          // Start delay before animation begins
    nestedStackScaleStep = 0.94f,    // Extra shrink per nested sheet stacked above
    hapticThreshold = -0.45f,        // Drag offset [-1, 0] for haptic tick
    enableHaptics = true,
    sheetCornerRadiusDp = 30f,       // Sliding sheet top corner radius
    minHeightFraction = 0.45f,
    maxHeightFraction = 0.85f,
)

TiltSheetHost(config = myCustomConfig) {
    MyApp()
}
```

**Shortcut — tweak an existing preset without retyping every field:**

```kotlin
val delayedPerspective = TiltSheetPresets.custom(
    base = TiltSheetPresets.PerspectiveTilt,
    animationDelayMs = 100L,
    tiltAngleDegrees = 8f,
)
```

---

## Common Patterns

### Switching Presets Live (e.g., Settings Screen)
Hold the config in `remember { mutableStateOf(...) }` and pass it to `TiltSheetHost`:

```kotlin
var activeConfig by remember { mutableStateOf(TiltSheetPresets.RecessedSheet) }

TiltSheetHost(config = activeConfig) {
    // Update activeConfig anywhere — the transition updates immediately!
    Button(onClick = { activeConfig = TiltSheetPresets.DeepStack }) {
        Text("Use Deep Stack")
    }
}
```

### Nested Sheets (Opening Sheet 2 from Inside Sheet 1)
Declare the second `TiltSheet` inside the first. Both the first sheet and the background screen recede automatically:

```kotlin
TiltSheet(state = offersSheet) {
    Button(onClick = { termsSheet.show() }) { Text("View T&C") }

    TiltSheet(state = termsSheet, config = TiltSheetPresets.SubtleCard) {
        Text("Terms & Conditions", color = Color.White)
    }
}
```

### Boolean State API (`visible` + `onDismissRequest`)
Prefer `Boolean` state over `rememberTiltSheetState()`? That works too:

```kotlin
var showOffers by remember { mutableStateOf(false) }

Button(onClick = { showOffers = true }) { Text("Offers") }

TiltSheet(visible = showOffers, onDismissRequest = { showOffers = false }) {
    Text("Your offers here", color = Color.White)
}
```

### Classic Android Views / Fragments (No Compose)
See [`examples/FragmentViewExample.kt`](./examples/FragmentViewExample.kt) — implement `TiltableHost`, attach `TiltSheetAnimator`, and show any Fragment inside `TiltSheetContainerFragment` or subclass `TiltBottomSheetDialogFragment`.

---

## Full `TiltSheetConfig` Reference

| Property | Type | Default | Range / Notes |
|---|---|---|---|
| `targetScale` | `Float` | `0.92f` | `0.5f..1.0f` |
| `restingCornerRadiusDp` | `Float` | `0f` | `>= 0f` |
| `openCornerRadiusDp` | `Float` | `32f` | `>= 0f` |
| `tiltAngleDegrees` | `Float` | `0f` | Positive tilts top edge away |
| `nestedStackScaleStep` | `Float` | `0.95f` | `0.5f..1.0f` |
| `pivotYFraction` | `Float` | `0.5f` | `0f..1f` |
| `cameraDistanceMultiplier` | `Float` | `14f` | `> 0f` |
| `translateYDp` | `Float` | `0f` | Vertical shift when open |
| `backdropColorArgb` | `Long` | `0xFF2C2C2E` | ARGB hex |
| `scrimMaxAlpha` | `Float` | `0.34f` | `0f..1f` |
| `animationDurationMs` | `Long` | `350L` | `>= 0L` |
| `animationDelayMs` | `Long` | `0L` | `>= 0L` |
| `hapticThreshold` | `Float` | `-0.5f` | `-1f..0f` |
| `enableHaptics` | `Boolean` | `true` | Fires once crossing downward |
| `enableFallbackBlur` | `Boolean` | `true` | API 31+ blur in View fallback mode |
| `fallbackDimAmount` | `Float` | `0.8f` | `0f..1f` |
| `fallbackBlurRadiusPx` | `Int` | `30` | `>= 0` |
| `useFallbackOnly` | `Boolean` | `false` | Dim-only fallback |
| `sheetCornerRadiusDp` | `Float` | `28f` | `>= 0f` |
| `minHeightFraction` | `Float` | `0.45f` | `0.1f..1f` |
| `maxHeightFraction` | `Float` | `0.85f` | `minHeightFraction..1f` |

---

## Beginner Checklist & Troubleshooting

- **`No TiltSheetController found`** → You placed a `TiltSheet` outside `TiltSheetHost { ... }`. Move `TiltSheetHost` to the top of your `MainActivity.setContent { ... }`.
- **Gradle sync fails with `Could not find ...`** → Make sure `maven("https://jitpack.io")` (or `mavenLocal()`) is in **`settings.gradle.kts`**, and `implementation(...)` is in **`app/build.gradle.kts`** (not the root `build.gradle.kts`).
- **Scrollable content inside a sheet** → Wrap sheet content in `Column(Modifier.verticalScroll(rememberScrollState()))` or `LazyColumn`. Pulling down when scrolled to the top automatically hands off to sheet dismissal.
- **No `background` color behind the shrunk screen?** → Set `backdropColorArgb` to match your dark/light theme (e.g., `0xFF141416` for dark, `0xFFE5E5EA` for light).

---

## License

[MIT License](./LICENSE) — free for personal and commercial use.

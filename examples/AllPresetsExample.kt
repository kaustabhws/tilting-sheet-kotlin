package com.example.myapp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tiltingsheet.TiltSheetPresets
import com.tiltingsheet.compose.TiltSheet
import com.tiltingsheet.compose.TiltSheetHost
import com.tiltingsheet.compose.rememberTiltSheetState

/**
 * Shows all 6 presets side by side:
 * 1. RecessedSheet    — crisp flat shrink + 32dp rounded corners (no 3D tilt)
 * 2. PerspectiveTilt  — 3D backward tilt anchored near the bottom
 * 3. SubtleCard       — gentle lift for lightweight filters / pickers
 * 4. DeepStack        — strong depth recession for dramatic flows
 * 5. DimFallback      — no scale/tilt, dim scrim only (reduced-motion friendly)
 * 6. Custom           — override any parameter, including animationDelayMs
 */
@Composable
fun AllPresetsExample() {
    // Store the active preset in Compose state so you can switch it live!
    var activeConfig by remember { mutableStateOf(TiltSheetPresets.RecessedSheet) }
    val sheet = rememberTiltSheetState()

    // Preset #6: Custom config (copy & tweak any values you want)
    val customConfig = remember {
        TiltSheetPresets.custom(
            targetScale = 0.86f,
            restingCornerRadiusDp = 0f,
            openCornerRadiusDp = 38f,
            tiltAngleDegrees = 10f,
            pivotYFraction = 0.88f,
            cameraDistanceMultiplier = 15f,
            translateYDp = 18f,
            backdropColorArgb = 0xFF0A0A0D,
            scrimMaxAlpha = 0.45f,
            animationDurationMs = 420L,
            animationDelayMs = 60L,
            hapticThreshold = -0.45f,
            enableHaptics = true,
            sheetCornerRadiusDp = 30f,
            minHeightFraction = 0.45f,
            maxHeightFraction = 0.85f,
        )
    }

    // You can also start from an existing preset and override just 1–2 fields:
    val delayedPerspective = remember {
        TiltSheetPresets.custom(
            base = TiltSheetPresets.PerspectiveTilt,
            animationDelayMs = 100L,
            tiltAngleDegrees = 8f,
        )
    }

    TiltSheetHost(config = activeConfig) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(onClick = { activeConfig = TiltSheetPresets.RecessedSheet; sheet.show() }, modifier = Modifier.fillMaxWidth()) {
                Text("1. RecessedSheet")
            }
            Button(onClick = { activeConfig = TiltSheetPresets.PerspectiveTilt; sheet.show() }, modifier = Modifier.fillMaxWidth()) {
                Text("2. PerspectiveTilt")
            }
            Button(onClick = { activeConfig = TiltSheetPresets.SubtleCard; sheet.show() }, modifier = Modifier.fillMaxWidth()) {
                Text("3. SubtleCard")
            }
            Button(onClick = { activeConfig = TiltSheetPresets.DeepStack; sheet.show() }, modifier = Modifier.fillMaxWidth()) {
                Text("4. DeepStack")
            }
            Button(onClick = { activeConfig = TiltSheetPresets.DimFallback; sheet.show() }, modifier = Modifier.fillMaxWidth()) {
                Text("5. DimFallback")
            }
            Button(onClick = { activeConfig = customConfig; sheet.show() }, modifier = Modifier.fillMaxWidth()) {
                Text("6. Custom (with 60ms delay)")
            }
            Button(onClick = { activeConfig = delayedPerspective; sheet.show() }, modifier = Modifier.fillMaxWidth()) {
                Text("Bonus: PerspectiveTilt + 100ms delay")
            }
        }

        TiltSheet(state = sheet) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("Tap outside or swipe down to close", color = Color.White)
            }
        }
    }
}

package com.example.myapp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tiltingsheet.TiltSheetPresets
import com.tiltingsheet.compose.TiltSheet
import com.tiltingsheet.compose.TiltSheetHost
import com.tiltingsheet.compose.rememberTiltSheetState

/**
 * Shows:
 * 1. Opening a second sheet from inside the first (both the first sheet AND home screen recede!)
 * 2. Scrollable content inside a sheet (pulling down at the top dismisses smoothly)
 * 3. Overriding the preset for a SINGLE sheet without changing the rest of the app
 */
@Composable
fun NestedSheetsExample() {
    val offersSheet = rememberTiltSheetState()
    val termsSheet = rememberTiltSheetState()

    TiltSheetHost(config = TiltSheetPresets.PerspectiveTilt) {
        Column(modifier = Modifier.padding(24.dp)) {
            Button(onClick = { offersSheet.show() }) {
                Text("View Offers")
            }
        }

        // Level 1 Sheet (uses TiltSheetHost's PerspectiveTilt)
        TiltSheet(state = offersSheet) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            ) {
                Text("Available Offers", color = Color.White, fontSize = 22.sp)
                Spacer(Modifier.height(12.dp))
                Text("Flat 20% off with code SAVE20", color = Color(0xFFB0B0BC))
                Spacer(Modifier.height(16.dp))
                Button(onClick = { termsSheet.show() }, modifier = Modifier.fillMaxWidth()) {
                    Text("View T&C (opens nested sheet)")
                }
            }

            // Level 2 Sheet (nested right inside Level 1 — overrides preset just for itself!)
            TiltSheet(
                state = termsSheet,
                config = TiltSheetPresets.SubtleCard,
                sheetBackgroundColor = Color(0xFF202028),
                minHeightFraction = 0.40f,
                maxHeightFraction = 0.65f,
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("Terms & Conditions", color = Color.White, fontSize = 20.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("Minimum order applies. Cannot be combined with other codes.", color = Color(0xFFB0B0BC))
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { termsSheet.hide() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Got it")
                    }
                }
            }
        }
    }
}

package com.example.myapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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

/**
 * Minimal copy-paste MainActivity showing the entire setup in one file.
 *
 * Where things go:
 * 1. Wrap your entire app ONCE inside TiltSheetHost { ... } at the root.
 * 2. Put TiltSheet(...) anywhere inside it — right next to the button that opens it.
 */
class BasicMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // STEP 1: Wrap your app root ONCE.
            TiltSheetHost(config = TiltSheetPresets.PerspectiveTilt) {
                HomeScreen()
            }
        }
    }
}

@Composable
private fun HomeScreen() {
    // STEP 2: Create a state holder for each sheet you want to open.
    val detailsSheet = rememberTiltSheetState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("My Home Screen", fontSize = 24.sp)
        Spacer(Modifier.height(16.dp))
        Button(onClick = { detailsSheet.show() }) {
            Text("Open Details Sheet")
        }
    }

    // STEP 3: Declare the sheet right here (TiltSheetHost automatically portals it to the top).
    TiltSheet(
        state = detailsSheet,
        sheetBackgroundColor = Color(0xFF18181E),
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text("Details Sheet", color = Color.White, fontSize = 22.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                "Swipe down, tap outside, tap X, or press Back to close.",
                color = Color(0xFFB0B0BC),
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { detailsSheet.hide() },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Close")
            }
        }
    }
}

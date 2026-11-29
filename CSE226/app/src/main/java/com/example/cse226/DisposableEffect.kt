package com.example.cse226

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign

@Composable
fun DisposableEffectExample() {
    var showScreen by remember { mutableStateOf(true) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(onClick = { showScreen = !showScreen }) {
            Text(if (showScreen) "Hide" else "Show")
        }
        if (showScreen) {
            MyScreen()
        }
    }
}

@Composable
fun MyScreen() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        Toast.makeText(context, "Screen Opened", Toast.LENGTH_SHORT).show()

        onDispose {
            Toast.makeText(context, "Screen Closed", Toast.LENGTH_SHORT).show()
        }
    }
    Text(
        text = "hello this screen is using disposableEffect",
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineSmall
    )
}

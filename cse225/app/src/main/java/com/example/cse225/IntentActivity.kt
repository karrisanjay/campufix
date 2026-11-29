package com.example.myfirstapplication

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlin.jvm.java

class IntentActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Intent to open SecondActivity
        val intent = Intent(this, SecondActivity::class.java).apply {
            putExtra("message", "Hello from Notification!")
        }

        // Create PendingIntent
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        setContent {
            MainScreen(pendingIntent)
        }
    }

    @Composable
    fun MainScreen(pendingIntent: PendingIntent) {
        val context = LocalContext.current

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()   // ✅ Adds padding for status bar
        ) {
            Button(
                onClick = {
                    try {
                        pendingIntent.send()  // Trigger PendingIntent
                    } catch (e: Exception) {
                        Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            ) {
                Text("Trigger Pending Intent")
            }
        }
    }
}
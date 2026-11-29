package com.example.cse226

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cse226.ui.theme.CSE226Theme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity2 : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CSE226Theme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ClassActivityScreen()
                    }
                }
            }
        }
    }
}
@Composable
fun ClassActivityScreen() {
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val dateFormatter = remember { SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()) }

    var currentTime by remember { mutableStateOf(timeFormatter.format(Date())) }
    var currentDate by remember { mutableStateOf(dateFormatter.format(Date())) }


    var isTimerRunning by remember { mutableStateOf(false) }
    var timerSeconds by remember { mutableLongStateOf(0L) }

       LaunchedEffect(Unit) {
        while (true) {
            val now = Date()
            currentTime = timeFormatter.format(now)
            currentDate = dateFormatter.format(now)
            delay(1000)
        }
    }

    // 2. Duration Effect: Increments the counter only when isTimerRunning is true
    LaunchedEffect(isTimerRunning) {
        if (isTimerRunning) {
            while (true) {
                delay(1000)
                timerSeconds++
            }
        }
    }

    // SideEffect: Log every recomposition (optional, kept from original)
//    SideEffect {
////        Log.v("Recomposition", "UI Updated. Timer Running: $isTimerRunning")
//    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Current Time Display
        Text(
            text = currentTime,
            fontSize = 64.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        // Day and Date Display
        Text(
            text = currentDate,
            fontSize = 20.sp,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(24.dp))

        // ELAPSED TIMER DISPLAY
        Text(
            text = "Duration: ${timerSeconds}s",
            fontSize = 32.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isTimerRunning) Color(0xFF388E3C) else Color.Red
        )

        Spacer(modifier = Modifier.height(48.dp))

        // Timer Control Buttons
        Row {
            Button(
                onClick = {
                    timerSeconds = 0 // Reset duration on start
                    isTimerRunning = true
                    val startTime = timeFormatter.format(Date())
                    Log.d("TimerLog", "Timer is started at \"$startTime\"")
                },
                enabled = !isTimerRunning
            ) {
                Text("Start Timer")
            }
            Spacer(modifier = Modifier.width(16.dp))
            Button(
                onClick = {
                    isTimerRunning = false
                    val stopTime = timeFormatter.format(Date())
                    Log.d("TimerLog", "Timer is stopped at $stopTime and ran for $timerSeconds seconds")
                },
                enabled = isTimerRunning
            ) {
                Text("Stop Timer")
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Timer Status with Indicator Dot
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(
                        color = if (isTimerRunning) Color.Green else Color.Red,
                        shape = CircleShape
                    )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isTimerRunning) "Timer is Running" else "Timer Stopped",
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ClassActivityScreenPreview() {
    ClassActivityScreen()
}
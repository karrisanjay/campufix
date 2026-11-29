package com.example.andrapp

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.TimePicker
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import java.util.*

class AlarmTimePicker: ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AlarmScreens()
        }
    }
}

@Composable
@Preview(showBackground = true)
fun AlarmScreens() {

    val context = LocalContext.current

    var hour by remember { mutableStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableStateOf(Calendar.getInstance().get(Calendar.MINUTE)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = "Alarm Manager with Time Picker",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Time Picker
        AndroidView(
            factory = { ctx ->
                TimePicker(ctx).apply {
                    setIs24HourView(true)

                    setOnTimeChangedListener { _, h, m ->
                        hour = h
                        minute = m
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(onClick = {

            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)

                // If time is in past → next day
                if (before(Calendar.getInstance())) {
                    add(Calendar.DATE, 1)
                }
            }
            if(checkExactAlarmPermission(context)){
                setAlarm(context, calendar.timeInMillis)
            }else{
                requestExactAlarmPermission(context)
            }



        }){
            Text("set alarm")
        }
    }
}



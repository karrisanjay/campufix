package com.example.myfirstapplication

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

// Channel IDs (BEST PRACTICE)
const val MESSAGE_CHANNEL = "message_channel"
const val UPDATE_CHANNEL = "update_channel"
const val SILENT_CHANNEL = "silent_channel"

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        createNotificationChannels()

        setContent {
            NotificationScreen()
        }
    }

    // Create Multiple Channels
    private fun createNotificationChannels() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val messageChannel = NotificationChannel(
                MESSAGE_CHANNEL,
                "Messages",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "For chat and important messages"
            }

            val updateChannel = NotificationChannel(
                UPDATE_CHANNEL,
                "App Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "For general updates"
            }

            val silentChannel = NotificationChannel(
                SILENT_CHANNEL,
                "Silent Notifications",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "For background info"
            }

            val manager = getSystemService(NotificationManager::class.java)

            manager.createNotificationChannel(messageChannel)
            manager.createNotificationChannel(updateChannel)
            manager.createNotificationChannel(silentChannel)
        }
    }
}

@Composable
@Preview(showBackground = true)
fun NotificationScreen() {

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {

        Button(onClick = {
            requestPermission(context)
            showMessageNotification(context)
        }) {
            Text("Message Notification (HIGH)")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(onClick = {
            showUpdateNotification(context)
        }) {
            Text("Update Notification (DEFAULT)")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(onClick = {
            showSilentNotification(context)
        }) {
            Text("Silent Notification (LOW)")
        }
    }
}

// Permission for Android 13+
fun requestPermission(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ActivityCompat.requestPermissions(
            context as ComponentActivity,
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            1
        )
    }
}


// Message Notification (HIGH)
fun showMessageNotification(context: Context) {

    val intent = Intent(context, MainActivity::class.java)

    val pendingIntent = PendingIntent.getActivity(
        context, 0, intent, PendingIntent.FLAG_IMMUTABLE
    )

    val builder = NotificationCompat.Builder(context, MESSAGE_CHANNEL)
        .setSmallIcon(android.R.drawable.ic_dialog_email)
        .setContentTitle("New Message 💬")
        .setContentText("You have a new message!")
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)

    NotificationManagerCompat.from(context).notify(1, builder.build())
}

// Update Notification (DEFAULT)
fun showUpdateNotification(context: Context) {

    val builder = NotificationCompat.Builder(context, UPDATE_CHANNEL)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("App Update Available")
        .setContentText("A new version is ready to install.")
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)

    val xyz=NotificationManagerCompat.from(context)
    xyz.notify(2, builder.build())
}

// Silent Notification (LOW)
fun showSilentNotification(context: Context) {

    val builder = NotificationCompat.Builder(context, SILENT_CHANNEL)
        .setSmallIcon(android.R.drawable.ic_dialog_alert)
        .setContentTitle("Background Sync")
        .setContentText("Data synced successfully.")
        .setPriority(NotificationCompat.PRIORITY_LOW)

    NotificationManagerCompat.from(context).notify(3, builder.build())
}



//Notification and Notification Channels
/*
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        createNotificationChannel()

        setContent {
            NotificationScreen()
        }
    }

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                "my_channel_id",
                "My Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Channel for demo notifications"
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}

@Composable
fun NotificationScreen() {

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {

        Button(
            onClick = {
                requestPermission(context)
                showNotification(context)
            }
        ) {
            Text("Show Notification")
        }
    }
}

fun requestPermission(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ActivityCompat.requestPermissions(
            context as ComponentActivity,
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            1
        )
    }
}

fun showNotification(context: Context) {

    val intent = Intent(context, MainActivity::class.java)

    val pendingIntent = PendingIntent.getActivity(
        context,
        0,
        intent,
        PendingIntent.FLAG_IMMUTABLE
    )

    val builder = NotificationCompat.Builder(context, "my_channel_id")
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("Hello from LPU 👋")
        .setContentText("This is your first notification!")
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)

    val manager = NotificationManagerCompat.from(context)
    manager.notify(1, builder.build())
}

*/
//Job Service Code below
/*
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JobSchedulerScreen()
        }
    }
}

@Composable
fun JobSchedulerScreen() {

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {

        Button(
            onClick = {
                scheduleJob(context)
            }
        ) {
            Text("Schedule Job")
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                cancelJob(context)
            }
        ) {
            Text("Cancel Job")
        }
    }
}

fun scheduleJob(context: Context) {

    val componentName = ComponentName(context, MyJobService::class.java)

    val jobInfo = JobInfo.Builder(1, componentName)
        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_NONE)
        //.setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
        .setRequiresCharging(false)
        .setMinimumLatency(5000) // 5 seconds delay
        .setPersisted(false)
        .build()

    val jobScheduler =
        context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler

    jobScheduler.schedule(jobInfo)

    Toast.makeText(context, "Job Scheduled!", Toast.LENGTH_SHORT).show()
}

fun cancelJob(context: Context) {

    val jobScheduler =
        context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler

    jobScheduler.cancel(1)

    Toast.makeText(context, "Job Cancelled!", Toast.LENGTH_SHORT).show()
}
 */
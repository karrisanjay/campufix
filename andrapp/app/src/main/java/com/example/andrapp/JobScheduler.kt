package com.example.andrapp

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.andrapp.ui.theme.AndrappTheme

class JobSchedulerActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AndrappTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    JobSchedulerScreen()
                }
            }
        }
    }
}

@Composable
fun JobSchedulerScreen() {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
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

    val jobInfo = JobInfo.Builder(123, componentName)
        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
        .setRequiresCharging(false)
        .setPersisted(false)
        // Note: For Android 7.0+ (API 24), minimum latency or periodic intervals apply.
        .setMinimumLatency(1000) 
        .build()

    val jobScheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
    
    val resultCode = jobScheduler.schedule(jobInfo)
    if (resultCode == JobScheduler.RESULT_SUCCESS) {
        Toast.makeText(context, "Job Scheduled Successfully!", Toast.LENGTH_SHORT).show()
    } else {
        Toast.makeText(context, "Job Scheduling Failed", Toast.LENGTH_SHORT).show()
    }
}

fun cancelJob(context: Context) {
    val jobScheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
    jobScheduler.cancel(123)
    Toast.makeText(context, "Job Cancelled!", Toast.LENGTH_SHORT).show()
}

@Preview(showBackground = true)
@Composable
fun JobSchedulerPreview() {
    AndrappTheme {
        JobSchedulerScreen()
    }
}

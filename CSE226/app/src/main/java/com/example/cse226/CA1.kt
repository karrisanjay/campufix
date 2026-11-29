package com.example.cse226

import android.os.Bundle
import android.widget.Toast // Added Import
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext // Added Import
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class Doctor(
    val id: Int,
    val name: String,
    val hospitalName: String,
    val appointmentBooked: Boolean = false,
    val appointmentTime: String = "-1"
)

class CA1 : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    DoctorListing()
                }
            }
        }
    }
}

@Composable
fun DoctorListing() {
    val doctorList = remember {
        mutableStateListOf(
            Doctor(1, "Dr. Alice Smith", "City Central Hospital"),
            Doctor(2, "Dr. Bob Johnson", "General Medical Center"),
            Doctor(3, "Dr. Charlie Davis", "Metro Health Clinic"),
            Doctor(4, "Dr. Diana Prince", "Sunrise Care"),
            Doctor(5, "Dr. Evan Wright", "Valley View Hospital")
        )
    }
    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 340.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(items = doctorList, key = { it.id }) { doctor ->
                DoctorCard(
                    doctor = doctor,
                    onUpdateRecord = { updatedDoctor ->
                        val index = doctorList.indexOfFirst { it.id == updatedDoctor.id }
                        if (index != -1) {
                            doctorList[index] = updatedDoctor
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun DoctorCard(doctor: Doctor, onUpdateRecord: (Doctor) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current // Get context for Toast

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = "User Face",
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = doctor.name, fontWeight = FontWeight.Bold)
                    Text(text = "ID: ${doctor.id}", style = MaterialTheme.typography.bodyMedium)
                }
                Button(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Collapse" else "Expand")
                }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    Divider(modifier = Modifier.padding(bottom = 8.dp))
                    Text(text = "Hospital: ${doctor.hospitalName}")
                    val statusText = if (doctor.appointmentBooked) {
                        "Booked for ${doctor.appointmentTime}"
                    } else {
                        "Not Booked"
                    }
                    Text(text = "Status: $statusText", color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { showDialog = true }) {
                        Text("Manage Appointment")
                    }
                }
            }
        }
    }
    if (showDialog) {
        var inputTime by remember {
            mutableStateOf(if (doctor.appointmentTime != "-1") doctor.appointmentTime else "")
        }
        var isBookedChecked by remember { mutableStateOf(doctor.appointmentBooked) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Book Appointment") },
            text = {
                Column {
                    OutlinedTextField(
                        value = inputTime,
                        onValueChange = { inputTime = it },
                        label = { Text("Time (e.g., 10:30 AM)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = isBookedChecked,
                            onCheckedChange = { isBookedChecked = it }
                        )
                        Text("Confirm appointment booking")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val finalTime = if (inputTime.isNotBlank()) inputTime else "-1"
                    onUpdateRecord(
                        doctor.copy(
                            appointmentTime = finalTime,
                            appointmentBooked = isBookedChecked
                        )
                    )

                    // Show Toast message based on status
                    val toastMessage = if (isBookedChecked) {
                        "Appointment Booked for $finalTime"
                    } else {
                        "Appointment Not Booked"
                    }
                    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()

                    showDialog = false
                }) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
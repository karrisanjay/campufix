package com.example.campusfix.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Role

@Composable
fun ProfileScreen(user: AppUser, onChangePassword: () -> Unit, onLogout: () -> Unit) {
    ScreenScaffold("Profile") { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(user.name, style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary)
                    Text("Login ID: ${user.regNo}")
                    Text(
                        "Role: " + when (user.role) {
                            Role.ADMIN -> "Admin / Warden"
                            Role.TECHNICIAN -> "Technician"
                            else -> "Student"
                        }
                    )
                    if (user.phone.isNotBlank()) Text("Phone: ${user.phone}")
                    if (user.blockName.isNotBlank()) Text("Hostel: ${user.blockName}, room ${user.roomNo}")
                }
            }
            OutlinedButton(onClick = onChangePassword, modifier = Modifier.fillMaxWidth()) {
                Text("Change password")
            }
            Button(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Log out") }
        }
    }
}
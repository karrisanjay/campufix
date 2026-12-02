package com.example.campusfix.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Role
import com.example.campusfix.data.repo.PrefsRepo
import kotlinx.coroutines.launch
import androidx.fragment.app.FragmentActivity

@Composable
fun ProfileScreen(
    user: AppUser,
    onChangePassword: () -> Unit,
    onLogout: () -> Unit,
    prefsRepo: PrefsRepo? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    ScreenScaffold("Profile") { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        user.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Login ID: ${user.regNo}")
                    if (user.role == Role.ADMIN) Text("Blocks managed: ${user.blockIds.size}")
                    Text(
                        "Role: " + when (user.role) {
                            Role.MASTER -> "Master"
                            Role.ADMIN -> "Admin / Warden"
                            Role.TECHNICIAN -> "Technician"
                            else -> "Student"
                        }
                    )
                    if (user.phone.isNotBlank()) Text("Phone: ${user.phone}")
                    if (user.blockName.isNotBlank()) Text("Hostel: ${user.blockName}, room ${user.roomNo}")
                }
            }
            if (prefsRepo != null && BiometricHelper.isAvailable(context)) {
                val bio by prefsRepo.biometricEnabled.collectAsStateWithLifecycle(initialValue = false)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Biometric lock", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Require fingerprint or screen lock when opening the app",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = bio,
                        onCheckedChange = { v ->
                            if (!v) {
                                scope.launch { prefsRepo.setBiometricEnabled(false) }
                            } else {
                                val activity = context as? FragmentActivity
                                if (activity != null) {
                                    BiometricHelper.prompt(
                                        activity,
                                        onSuccess = { scope.launch { prefsRepo.setBiometricEnabled(true) } },
                                        onError = { }
                                    )
                                }
                            }
                        }
                    )
                }
            }
            OutlinedButton(onClick = onChangePassword, modifier = Modifier.fillMaxWidth()) {
                Text("Change password")
            }
            Button(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Log out") }
        }
    }
}
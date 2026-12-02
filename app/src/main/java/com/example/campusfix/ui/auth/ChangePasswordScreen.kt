package com.example.campusfix.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.campusfix.ui.common.PasswordField
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ScaffoldDefaults

/** Used for the forced first-login change and from the Profile screens. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangePasswordScreen(
    vm: ChangePasswordViewModel,
    userName: String,
    forced: Boolean,
    onDone: () -> Unit,
    onLogout: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = if (forced) ScaffoldDefaults.contentWindowInsets else WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!forced && onBack != null) {
                TopAppBar(
                    title = { Text("Change password") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            if (forced) {
                Text(
                    "Set a new password",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(
                if (forced) "Hello $userName. Your account was created by the admin with a temporary " +
                        "password. Choose your own password to continue."
                else "Enter your current password and choose a new one.",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(24.dp))
            PasswordField(
                ui.current,
                vm::onCurrent,
                if (forced) "Current (temporary) password" else "Current password",
                enabled = !ui.isLoading
            )
            Spacer(Modifier.height(12.dp))
            PasswordField(ui.new, vm::onNew, "New password", enabled = !ui.isLoading)
            Spacer(Modifier.height(12.dp))
            PasswordField(
                ui.confirm,
                vm::onConfirm,
                "Confirm new password",
                imeAction = ImeAction.Done,
                enabled = !ui.isLoading,
                onDone = { vm.submit(onDone) }
            )

            if (ui.error != null) {
                Spacer(Modifier.height(12.dp))
                Text(ui.error!!, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { vm.submit(onDone) },
                enabled = !ui.isLoading,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (ui.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Save password")
                }
            }
            if (forced) {
                TextButton(onClick = onLogout, enabled = !ui.isLoading) { Text("Log out") }
            }
        }
    }
}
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.ui.common.AppTextField
import com.example.campusfix.ui.common.PasswordField

@Composable
fun LoginScreen(
    vm: LoginViewModel,
    onLoggedIn: (AppUser) -> Unit,
    onRegister: () -> Unit,
    onForgot: () -> Unit
) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    Scaffold { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Filled.Build,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text("LPU FixIt", style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary)
            Text("Log in with your registration number",
                style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(32.dp))

            AppTextField(
                value = ui.regNo,
                onValueChange = vm::onRegNoChange,
                label = "Registration number",
                keyboardType = KeyboardType.Ascii,
                enabled = !ui.isLoading
            )
            Spacer(Modifier.height(12.dp))
            PasswordField(
                value = ui.password,
                onValueChange = vm::onPasswordChange,
                label = "Password",
                imeAction = ImeAction.Done,
                enabled = !ui.isLoading,
                onDone = { vm.login(onLoggedIn) }
            )

            if (ui.error != null) {
                Spacer(Modifier.height(12.dp))
                Text(ui.error!!, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { vm.login(onLoggedIn) },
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
                    Text("Log in")
                }
            }
            TextButton(onClick = onForgot, enabled = !ui.isLoading) { Text("Forgot password?") }
            TextButton(onClick = onRegister, enabled = !ui.isLoading) { Text("New student? Register") }
        }
    }
}
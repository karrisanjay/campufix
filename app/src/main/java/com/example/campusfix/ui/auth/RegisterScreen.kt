package com.example.campusfix.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Residency
import com.example.campusfix.ui.common.AppTextField
import com.example.campusfix.ui.common.DropdownField
import com.example.campusfix.ui.common.PasswordField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    vm: RegisterViewModel,
    onRegistered: (AppUser) -> Unit,
    onBack: () -> Unit
) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Student registration") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppTextField(ui.regNo, vm::onRegNo, "Registration number",
                keyboardType = KeyboardType.Ascii, enabled = !ui.isLoading)
            AppTextField(ui.name, vm::onName, "Full name", enabled = !ui.isLoading)
            AppTextField(ui.phone, vm::onPhone, "Phone (optional)",
                keyboardType = KeyboardType.Phone, enabled = !ui.isLoading)

            Text("I am a", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = ui.residency == Residency.HOSTEL,
                    onClick = { vm.onResidency(Residency.HOSTEL) },
                    label = { Text("Hostel resident") }
                )
                FilterChip(
                    selected = ui.residency == Residency.DAY_SCHOLAR,
                    onClick = { vm.onResidency(Residency.DAY_SCHOLAR) },
                    label = { Text("Day scholar") }
                )
            }

            if (ui.residency == Residency.HOSTEL) {
                when {
                    ui.blocksLoading -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    ui.blocksError != null -> {
                        Text(ui.blocksError!!, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = vm::loadBlocks) { Text("Retry loading blocks") }
                    }
                    ui.blocks.isEmpty() -> Text(
                        "No hostel blocks have been added yet. Ask the admin to add them, " +
                                "or register as a day scholar for now.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    else -> {
                        DropdownField(
                            label = "Hostel block",
                            selectedText = ui.selectedBlock?.name.orEmpty(),
                            options = ui.blocks.map { it.name },
                            onSelected = { index -> vm.onBlock(ui.blocks[index]) },
                            enabled = !ui.isLoading
                        )
                        AppTextField(ui.roomNo, vm::onRoom, "Room number", enabled = !ui.isLoading)
                    }
                }
            }

            PasswordField(ui.password, vm::onPassword, "Password (min 6 characters)",
                enabled = !ui.isLoading)
            PasswordField(ui.confirm, vm::onConfirm, "Confirm password",
                imeAction = ImeAction.Done, enabled = !ui.isLoading,
                onDone = { vm.register(onRegistered) })

            if (ui.error != null) {
                Text(ui.error!!, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = { vm.register(onRegistered) },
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
                    Text("Create account")
                }
            }
        }
    }
}
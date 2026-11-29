package com.example.campusfix.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StubScaffold(
    title: String,
    user: AppUser,
    onLogout: () -> Unit,
    content: @Composable () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Log out")
                    }
                }
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier.padding(inner).fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Welcome, ${user.name}", style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary)
            Text("Registration no: ${user.regNo}")
            Text("Role: ${user.role}")
            if (user.blockName.isNotBlank()) Text("Block ${user.blockName}, room ${user.roomNo}")
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
fun StudentHomeScreen(user: AppUser, onLogout: () -> Unit) {
    StubScaffold("Student home", user, onLogout) {
        Text("Ticket creation arrives in Phase 5.")
    }
}

@Composable
fun TechnicianHomeScreen(user: AppUser, onLogout: () -> Unit) {
    StubScaffold("Technician home", user, onLogout) {
        Text("Task list arrives in Phase 9.")
    }
}

class AdminHomeViewModel(private val repo: MasterDataRepo) : ViewModel() {
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun seed() {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            _message.value = when (val r = repo.seedDefaults()) {
                is AppResult.Success -> r.data
                is AppResult.Error -> "Failed: ${r.message}"
            }
            _busy.value = false
        }
    }
}

@Composable
fun AdminHomeScreen(user: AppUser, vm: AdminHomeViewModel, onLogout: () -> Unit) {
    val message by vm.message.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    StubScaffold("Admin home", user, onLogout) {
        Text("Dashboard arrives in Phase 11.")
        Spacer(Modifier.height(8.dp))
        Button(onClick = vm::seed, enabled = !busy) { Text("Seed default categories & SLA") }
        if (busy) CircularProgressIndicator()
        if (message != null) Text(message!!)
    }
}
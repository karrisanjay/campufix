package com.example.cse226

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// Renamed the original ChatActivity to ChatViewModel since it holds state
class ChatViewModel : ViewModel() {
    private val _onlineStatus = MutableStateFlow(false)
    val onlineStatus = _onlineStatus.asStateFlow()

    val newMessageEvent = MutableSharedFlow<String>()

    val messageFlow: Flow<String> = flow {
        newMessageEvent.collect {
            emit("Hi")
            delay(2000)
            emit("How are you")
            delay(2000)
            emit("I am fine")
            delay(2000)
            emit("Thank you")
        }
    }

    // Created markerFlow to satisfy the call in the composable
    fun markerFlow(): Flow<String> = flow {
        emit("Marking started...")
        delay(1500)
        emit("Checking papers...")
        delay(1500)
        emit("Marks: 95/100")
    }

    fun toggleOnline() {
        _onlineStatus.value = !_onlineStatus.value
    }

    fun triggerMessage() {
        viewModelScope.launch {
            newMessageEvent.emit("Triggering chat...")
        }
    }
}

// Created the actual ComponentActivity to display the composable
class ChatActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FlowActivity()
                }
            }
        }
    }
}

@Composable
fun FlowActivity(viewModel: ChatViewModel = viewModel()) {
    // Fixed mutableStateOf typo and missing imports
    var result by remember { mutableStateOf("waiting for marks...") }
    var currentMessage by remember { mutableStateOf("No message yet") }
    
    val isOnline by viewModel.onlineStatus.collectAsState()

    // Fixed LaunchEffect to LaunchedEffect and properly collected markerFlow
    LaunchedEffect(Unit) {
        viewModel.markerFlow().collect { mark ->
            result = mark
        }
    }

    // Collecting the chat message flow
    LaunchedEffect(Unit) {
        viewModel.messageFlow.collect { msg ->
            currentMessage = msg
        }
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = "Online Status: ${if (isOnline) "Online" else "Offline"}",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { viewModel.toggleOnline() }) {
            Text("Toggle Status")
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Chat Messages: $currentMessage",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { viewModel.triggerMessage() }) {
            Text("Start Chat Flow")
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Marker Flow Result:",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = result,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

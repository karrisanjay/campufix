package com.example.myfirstapplication

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Create DataStore instance
val Context.dataStore by preferencesDataStore(name = "user_prefs")

class dataStore : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DataStoreScreen()
        }
    }
}


// UI + LOGIC

@Composable
@Preview(showBackground = true)
fun DataStoreScreen() {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var savedName by remember { mutableStateOf("") }

    // Key definition
    val NAME_KEY = stringPreferencesKey("user_name")

    // Read data from DataStore
    LaunchedEffect(Unit) {
        context.dataStore.data
            .map { preferences ->
                preferences[NAME_KEY] ?: "No Name Saved"
            }
            .collect {
                savedName = it
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            text = "Saved Name: $savedName",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Enter Name") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                scope.launch {
                    context.dataStore.edit { preferences ->
                        preferences[NAME_KEY] = name
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Name")
        }
    }
}
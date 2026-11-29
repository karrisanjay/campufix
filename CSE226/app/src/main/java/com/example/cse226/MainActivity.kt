package com.example.cse226

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.cse226.ui.theme.CSE226Theme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CSE226Theme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LaunchEffectExample()
                        Spacer(modifier = Modifier.height(32.dp))
//                        DisposableEffectExample()
                    }
                }
            }
        }
    }
}

@Composable
fun LaunchEffectExample() {
    var isLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(3000)
        isLoaded = true
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isLoaded) {
            Text(text = "LaunchedEffect: Loaded")
        } else {
            Text(text = "LaunchedEffect: Loading...")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    CSE226Theme {
        Column {
            LaunchEffectExample()
            DisposableEffectExample()
        }
    }
}

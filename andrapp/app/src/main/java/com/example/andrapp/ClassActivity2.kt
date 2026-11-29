package com.example.andrapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.andrapp.ui.theme.AndrappTheme

class ClassActivity2 : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AndrappTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ClassTask2()
                }
            }
        }
    }
}

data class Achievement(
    val imageUrl: String,
    val name: String,
    val progress: Int,
    val rating: Float
)

@Composable
fun ClassTask2() {
    val items = listOf("Android", "Machine learning", "Web Development")
    var expanded by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf(items[0]) }

    val webDevTopics = listOf(
        Achievement("https://api.icon/html5", "Responsive Web Design", 100, 4.8f),
        Achievement("https://api.icon/react", "React Hooks & Context", 65, 4.9f),
        Achievement("https://api.icon/node", "Backend with Node.js", 30, 4.5f)
    )

    val machineLearningTopics = listOf(
        Achievement("https://api.icon/python", "Data Preprocessing", 90, 4.7f),
        Achievement("https://api.icon/tf", "Neural Networks with TensorFlow", 45, 5.0f),
        Achievement("https://api.icon/nlp", "Natural Language Processing", 15, 4.2f)
    )

    val androidDevTopics = listOf(
        Achievement("https://api.icon/kotlin", "Kotlin Coroutines", 80, 4.9f),
        Achievement("https://api.icon/compose", "Jetpack Compose UI", 55, 4.8f),
        Achievement("https://api.icon/room", "Local Persistence with Room", 40, 4.6f)
    )

    val currentList = when (selectedItem) {
        "Web Development" -> webDevTopics
        "Machine learning" -> machineLearningTopics
        "Android" -> androidDevTopics
        else -> emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .statusBarsPadding()
    ) {
        Text(text = "Select Category", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(10.dp))
        Box {
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = { expanded = true }
            ) {
                Text(selectedItem)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                items.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item) },
                        onClick = {
                            selectedItem = item
                            expanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.height(230.dp)
        ) {
            items(currentList) { course ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Placeholder for the Image
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Logo", fontSize = 10.sp)
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = course.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Progress Bar with Text Overlay
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                // Actual Progress Fill
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(course.progress / 100f)
                                        .fillMaxHeight()
                                        .background(if (course.progress > 70) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary)
                                )
                                Text(
                                    text = "${course.progress}% Completed",
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(start = 8.dp),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Rating Stars
                        Row {
                            repeat(5) { index ->
                                val isFilled = index < course.rating.toInt()
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = if (isFilled) Color(0xFFFFB300) else Color.LightGray,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }


    }
}

@Preview(showBackground = true)
@Composable
fun ClassTask2Preview() {
    AndrappTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ClassTask2()
        }
    }
}

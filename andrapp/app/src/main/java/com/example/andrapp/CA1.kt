package com.example.andrapp

import android.os.Bundle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.tooling.preview.Preview

// 1. Data Model
class CA1 : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CourseDashboard()
        }
    }
}
data class Courses(
    val name: String,
    val instructor: String,
    var progress: Float
)

@Composable
@Preview(showBackground = true)
fun CourseDashboard() {
    val context = LocalContext.current

    val initialCourses = remember{mutableStateListOf(
        Courses("Android Dev", "Dr. Smith", 0.75f),
        Courses("Web Dev", "Prof. Johnson", 0.60f),
        Courses("Data Structures", "Prof. Kumar", 0.40f),
        Courses("Machine Learning", "Dr. Ray", 0.90f),
        Courses("Database Systems", "Prof. Singh", 0.20f)
    )}

    var courseList by remember { mutableStateOf(initialCourses) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(text = "Course Dashboard", style = MaterialTheme.typography.headlineMedium)

        Spacer(modifier = Modifier.height(16.dp))


        LazyColumn(modifier = Modifier.weight(1f)) {
            items(courseList) { course ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = course.name, style = MaterialTheme.typography.titleLarge)
                        Text(text = "Instructor: ${course.instructor}", style = MaterialTheme.typography.bodyMedium)

                        Spacer(modifier = Modifier.height(8.dp))

                        // 5. Progress Bar
                        LinearProgressIndicator(
                            progress = { course.progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "${(course.progress * 100).toInt()}% Completed",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Button(
                            onClick = {
                                Toast.makeText(context, "Course: ${course.name}", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.align(androidx.compose.ui.Alignment.Start)
                        ) {
                            Text("View Details")
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                courseList.forEach { item ->
                    item.progress = 0.0f
                }
                val temp = courseList.toList()
                courseList.clear()
                courseList.addAll(temp)
            },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        ) {
            Text("Reset Progress")
        }
    }
}


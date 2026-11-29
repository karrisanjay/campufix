package com.example.cse226

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Student(
    val id: Int,
    val name: String,
    val semester: String,
    val cgpa: String,
    val branch: String
)

@Composable
fun StudentDashboardPerformanceOptimized(students: List<Student>) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Student Dashboard",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(items = students, key = { it.id }) { student ->
                StudentCardResponsive(student)
            }
        }
    }
}

@Composable
fun StudentCardResponsive(student: Student) {
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp > 600

    Card(
        modifier = Modifier
            .fillMaxWidth(if (isWideScreen) 0.8f else 1f)
            .padding(horizontal = if (isWideScreen) 32.dp else 0.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        StudentDetailDesignWithAnimation(student)
    }
}

@Composable
fun StudentDetailDesignWithAnimation(student: Student) {
    var expanded by remember { mutableStateOf(false) }

    // Get the current font scale to handle accessibility settings
    val fontScale = LocalDensity.current.fontScale
    val isHighFontScale = fontScale > 1.35f

    Column(
        modifier = Modifier
            .padding(16.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
    ) {
         BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isNarrow = maxWidth < 350.dp // Threshold for moving button below

            if (isNarrow || isHighFontScale) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    StudentHeaderInfo(student)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (expanded) "Show Less" else "View More Details")
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        StudentHeaderInfo(student)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Button(onClick = { expanded = !expanded }) {
                        Text(if (expanded) "Show Less" else "View More")
                    }
                }
            }
        }

        if (expanded) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 0.5.dp, color = Color.LightGray)
            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailRow(label = "Current Semester", value = student.semester)
                DetailRow(label = "CGPA", value = student.cgpa)
                DetailRow(label = "Student ID", value = "#${student.id}")
            }
        }
    }
}

@Composable
fun StudentHeaderInfo(student: Student) {
    Row(verticalAlignment = Alignment.CenterVertically) {

        Icon(
            imageVector = Icons.Default.AccountCircle,
            contentDescription = "Profile Picture",
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column {
            Text(
                text = student.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                softWrap = true
            )
            Text(
                text = "Branch: ${student.branch}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailRow(label: String, value: String) {
     FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Text(
            text = "$label: ",
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            modifier = Modifier.padding(end = 4.dp)
        )
        Text(
            text = value,
            fontSize = 14.sp
        )
    }
}

@Composable
fun MainDashboardScreen() {
    val studentList = remember {
        listOf(
            Student(1, "Karri Sanjay", "B.Tech 4th Year", "9.2", "CSE"),
            Student(2, "Rahul Verma", "B.Tech 3rd Year", "8.5", "ECE"),
            Student(3, "Ananya Priya", "B.Tech 4th Year", "9.8", "IT"),
            Student(4, "David Smith", "B.Tech 2nd Year", "7.9", "MECH")
        )
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        StudentDashboardPerformanceOptimized(studentList)
    }
}

@Composable
@Preview(showBackground = true)
fun StudentDashboardPreviewNormal() {
    MainDashboardScreen()
}

//@Composable
//@Preview(showBackground = true, fontScale = 1.5f, name = "High Font Scale")
//fun StudentDashboardPreviewLargeFont() {
//    MainDashboardScreen()
//}
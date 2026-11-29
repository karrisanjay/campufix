package com.example.semester7

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

class CA3 : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val viewModel: WorkoutViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                WorkoutScreen(
                    uiState = uiState,
                    onStart = viewModel::startWorkout,
                    onPause = viewModel::pauseWorkout,
                    onResume = viewModel::resumeWorkout,
                    onComplete = viewModel::completeWorkout,
                    onLogRep = viewModel::logRepetition,
                    onNextExercise = viewModel::nextExercise
                )
            }
        }
    }
}

@Composable
fun WorkoutScreen(
    uiState: WorkoutUiState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onComplete: () -> Unit,
    onLogRep: () -> Unit,
    onNextExercise: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(50.dp))
        Text(text = "Status: ${uiState.statusLabel}", style = MaterialTheme.typography.titleLarge)
        Text(
            text = "Exercise: ${uiState.currentExercise}",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "Completed Reps: ${uiState.completedRepetitions}",
            style = MaterialTheme.typography.bodyLarge
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onLogRep, enabled = uiState.canLogRep) {
                Text("+1 Rep")
            }
            OutlinedButton(onClick = onNextExercise, enabled = uiState.canNextExercise) {
                Text("Next Exercise")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onStart, enabled = uiState.canStart) {
                Text("Start")
            }
            Button(onClick = onPause, enabled = uiState.canPause) {
                Text("Pause")
            }
            Button(onClick = onResume, enabled = uiState.canResume) {
                Text("Resume")
            }
            Button(onClick = onComplete, enabled = uiState.canComplete) {
                Text("Complete")
            }

        }
    }

}

//@Preview(showBackground = true)
//@Composable
//fun previewscreen(){
//    val viewModel: WorkoutViewModel = viewModel()
//    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
//
//    WorkoutScreen(
//        uiState = uiState,
//        onStart = viewModel::startWorkout,
//        onPause = viewModel::pauseWorkout,
//        onResume = viewModel::resumeWorkout,
//        onComplete = viewModel::completeWorkout,
//        onLogRep = viewModel::logRepetition,
//        onNextExercise = viewModel::nextExercise
//    )
//}

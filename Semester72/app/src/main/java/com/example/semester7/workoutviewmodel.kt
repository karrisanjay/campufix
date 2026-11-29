package com.example.semester7

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class WorkoutStatus(val label: String) {
    NOT_STARTED("Not Started"),
    IN_PROGRESS("In Progress"),
    PAUSED("Paused"),
    COMPLETED("Completed")
}

private val defaultExercises = listOf("Push-ups", "Pull-ups", "Squats")

// Business / domain state
data class WorkoutSession(
    val exercises: List<String> = defaultExercises,
    val exerciseIndex: Int = 0,
    val completedRepetitions: Int = 0,
    val status: WorkoutStatus = WorkoutStatus.NOT_STARTED
) {
    val currentExercise: String
        get() = exercises[exerciseIndex]
}

// UI state (drives display & button availability)
data class WorkoutUiState(
    val currentExercise: String = defaultExercises.first(),
    val completedRepetitions: Int = 0,
    val statusLabel: String = WorkoutStatus.NOT_STARTED.label,
    val canLogRep: Boolean = false,
    val canNextExercise: Boolean = false,
    val canStart: Boolean = true,
    val canPause: Boolean = false,
    val canResume: Boolean = false,
    val canComplete: Boolean = false
)

class WorkoutViewModel : ViewModel() {
    private var session = WorkoutSession()

    private val _uiState = MutableStateFlow(session.toUiState())
    val uiState: StateFlow<WorkoutUiState> = _uiState.asStateFlow()

    fun startWorkout() {
        if (session.status == WorkoutStatus.NOT_STARTED || session.status == WorkoutStatus.COMPLETED) {
            session = session.copy(
                exerciseIndex = 0,
                completedRepetitions = 0,
                status = WorkoutStatus.IN_PROGRESS
            )
            emitState()
        }
    }

    fun pauseWorkout() {
        if (session.status == WorkoutStatus.IN_PROGRESS) {
            session = session.copy(status = WorkoutStatus.PAUSED)
            emitState()
        }
    }

    fun resumeWorkout() {
        if (session.status == WorkoutStatus.PAUSED) {
            session = session.copy(status = WorkoutStatus.IN_PROGRESS)
            emitState()
        }
    }

    fun completeWorkout() {
        if (session.status == WorkoutStatus.IN_PROGRESS || session.status == WorkoutStatus.PAUSED) {
            session = session.copy(status = WorkoutStatus.COMPLETED)
            emitState()
        }
    }

    fun logRepetition() {
        if (session.status == WorkoutStatus.IN_PROGRESS) {
            session = session.copy(completedRepetitions = session.completedRepetitions + 1)
            emitState()
        }
    }

    fun nextExercise() {
        if (session.status == WorkoutStatus.IN_PROGRESS || session.status == WorkoutStatus.PAUSED) {
            val nextIndex = (session.exerciseIndex + 1) % session.exercises.size
            session = session.copy(exerciseIndex = nextIndex)
            emitState()
        }
    }

    private fun emitState() {
        _uiState.update { session.toUiState() }
    }

    private fun WorkoutSession.toUiState() = WorkoutUiState(
        currentExercise = currentExercise,
        completedRepetitions = completedRepetitions,
        statusLabel = status.label,
        canLogRep = status == WorkoutStatus.IN_PROGRESS,
        canNextExercise = status == WorkoutStatus.IN_PROGRESS || status == WorkoutStatus.PAUSED,
        canStart = status == WorkoutStatus.NOT_STARTED || status == WorkoutStatus.COMPLETED,
        canPause = status == WorkoutStatus.IN_PROGRESS,
        canResume = status == WorkoutStatus.PAUSED,
        canComplete = status == WorkoutStatus.IN_PROGRESS || status == WorkoutStatus.PAUSED
    )
}
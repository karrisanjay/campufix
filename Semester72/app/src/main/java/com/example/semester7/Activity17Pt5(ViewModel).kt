package com.example.semester7

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudentViewModel(
    private val dao: StudentDao
) : ViewModel() {

    val students = dao.getAllStudents().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    fun addStudent(name: String, age: Int) {

        viewModelScope.launch {

            dao.insertStudent(
                Student(
                    name = name,
                    age = age
                )
            )
        }
    }

    fun deleteStudent(student: Student) {

        viewModelScope.launch {
            dao.deleteStudent(student)
        }
    }
}
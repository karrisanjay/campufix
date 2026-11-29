package com.example.semester7

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EmployeeViewModel(private val dao: EmployeeDao) : ViewModel() {

    val employees = dao.getAllEmployees().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    fun addEmployee(name: String, department: String, salary: String) {
        viewModelScope.launch {
            dao.insertEmployee(
                Employee(
                    name = name,
                    department = department,
                    salary = salary
                )
            )
        }
    }

    fun updateEmployee(employee: Employee) {
        viewModelScope.launch {
            dao.updateEmployee(employee)
        }
    }

    fun deleteEmployee(employee: Employee) {
        viewModelScope.launch {
            dao.deleteEmployee(employee)
        }
    }
}

package com.example.semester7

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview

class ClassActivity : ComponentActivity() {

    private val viewModel: EmployeeViewModel by viewModels {
        val dao = EmployeeDatabase.getDatabase(applicationContext).employeeDao()
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return EmployeeViewModel(dao) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                EmployeeManagerScreen(viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeManagerScreen(viewModel: EmployeeViewModel) {
    var name by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var salary by remember { mutableStateOf("") }

    var editingEmployee by remember { mutableStateOf<Employee?>(null) }

    val employees by viewModel.employees.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text(
                text = "Employee Manager",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("User Name") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = "User Icon") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = department,
                onValueChange = { department = it },
                label = { Text("Department") },
                leadingIcon = { Text("💼", style = MaterialTheme.typography.titleLarge) },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = salary,
                onValueChange = { salary = it },
                label = { Text("Salary") },
                leadingIcon = {
                    Text("₹", style = MaterialTheme.typography.titleLarge)
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(
                    onClick = {
                        if (name.isNotBlank() && department.isNotBlank() && salary.isNotBlank()) {
                            if (editingEmployee == null) {
                                viewModel.addEmployee(name.trim(), department.trim(), salary.trim())
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("employee details saved")
                                }
                            } else {
                                val updatedEmployee = editingEmployee!!.copy(
                                    name = name.trim(),
                                    department = department.trim(),
                                    salary = salary.trim()
                                )
                                viewModel.updateEmployee(updatedEmployee)
                                editingEmployee = null
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("details have be updated")
                                }
                            }
                            name = ""
                            department = ""
                            salary = ""
                        }
                    }
                ) {
                    Text(if (editingEmployee == null) "Add Employee" else "Save Details")
                }

                Button(
                    onClick = {
                        name = ""
                        department = ""
                        salary = ""
                        editingEmployee = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("Clear")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(employees, key = { it.id }) { employee ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Name: ${employee.name}", style = MaterialTheme.typography.titleMedium)
                                Text("Dept: ${employee.department}", style = MaterialTheme.typography.bodyMedium)
                                Text("Salary: ${employee.salary}", style = MaterialTheme.typography.bodyMedium)
                            }

                            Row {
                                IconButton(
                                    onClick = {
                                        name = employee.name
                                        department = employee.department
                                        salary = employee.salary
                                        editingEmployee = employee
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.deleteEmployee(employee)
                                        if (editingEmployee?.id == employee.id) {
                                            editingEmployee = null
                                            name = ""
                                            department = ""
                                            salary = ""
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
@Preview(showBackground=true)
fun previewfunction(){
    val mockDao = object : EmployeeDao {
        override fun getAllEmployees() = kotlinx.coroutines.flow.flowOf(emptyList<Employee>())
        override suspend fun insertEmployee(employee: Employee) {}
        override suspend fun updateEmployee(employee: Employee) {}
        override suspend fun deleteEmployee(employee: Employee) {}
    }
    EmployeeManagerScreen(
        viewModel = EmployeeViewModel(mockDao)
    )
}



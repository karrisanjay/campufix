package com.example.campusfix.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.repo.AuthRepo
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.RegNoMapper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val regNo: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

class LoginViewModel(private val authRepo: AuthRepo) : ViewModel() {

    private val _ui = MutableStateFlow(LoginUiState())
    val ui: StateFlow<LoginUiState> = _ui.asStateFlow()

    fun onRegNoChange(value: String) = _ui.update { it.copy(regNo = value, error = null) }
    fun onPasswordChange(value: String) = _ui.update { it.copy(password = value, error = null) }

    fun login(onSuccess: (AppUser) -> Unit) {
        val s = _ui.value
        if (s.isLoading) return
        if (!RegNoMapper.isValid(s.regNo)) {
            _ui.update { it.copy(error = "Enter a valid registration number (letters and digits only).") }
            return
        }
        if (s.password.length < 6) {
            _ui.update { it.copy(error = "Password must be at least 6 characters.") }
            return
        }
        _ui.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = authRepo.login(s.regNo, s.password)) {
                is AppResult.Success -> {
                    _ui.update { it.copy(isLoading = false) }
                    onSuccess(result.data)
                }
                is AppResult.Error -> _ui.update { it.copy(isLoading = false, error = result.message) }
            }
        }
    }
}
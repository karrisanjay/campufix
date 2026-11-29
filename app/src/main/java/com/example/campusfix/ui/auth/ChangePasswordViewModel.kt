package com.example.campusfix.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.repo.AuthRepo
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChangePasswordUiState(
    val current: String = "",
    val new: String = "",
    val confirm: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

class ChangePasswordViewModel(private val authRepo: AuthRepo) : ViewModel() {

    private val _ui = MutableStateFlow(ChangePasswordUiState())
    val ui: StateFlow<ChangePasswordUiState> = _ui.asStateFlow()

    fun onCurrent(v: String) = _ui.update { it.copy(current = v, error = null) }
    fun onNew(v: String) = _ui.update { it.copy(new = v, error = null) }
    fun onConfirm(v: String) = _ui.update { it.copy(confirm = v, error = null) }

    fun submit(onSuccess: () -> Unit) {
        val s = _ui.value
        if (s.isLoading) return
        val problem: String? = when {
            s.current.isEmpty() -> "Enter your current password."
            s.new.length < 6 -> "New password must be at least 6 characters."
            s.new == s.current -> "New password must be different from the current one."
            s.new != s.confirm -> "New passwords do not match."
            else -> null
        }
        if (problem != null) {
            _ui.update { it.copy(error = problem) }
            return
        }
        _ui.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val r = authRepo.changePassword(s.current, s.new)) {
                is AppResult.Success -> {
                    _ui.update { it.copy(isLoading = false) }
                    onSuccess()
                }
                is AppResult.Error -> _ui.update { it.copy(isLoading = false, error = r.message) }
            }
        }
    }
}
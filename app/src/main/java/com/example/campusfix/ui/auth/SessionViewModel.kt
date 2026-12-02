package com.example.campusfix.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.repo.AuthRepo
import com.example.campusfix.data.repo.PrefsRepo
import com.example.campusfix.util.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

sealed interface SessionState {
    object Loading : SessionState
    object LoggedOut : SessionState
    data class Error(val message: String) : SessionState
    data class NeedsPasswordChange(val user: AppUser) : SessionState
    data class Disabled(val user: AppUser) : SessionState
    data class Ready(val user: AppUser) : SessionState
}

/** App-wide login state. The navigation graph reacts to [state]. */
class SessionViewModel(
    private val authRepo: AuthRepo,
    private val prefs: PrefsRepo
) : ViewModel() {

    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    /** null until the stored value has been read. */
    val onboardingDone: StateFlow<Boolean?> = prefs.onboardingDone
        .map { it as Boolean? }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** True right after a password login/registration, so the biometric lock does not ask again immediately. */
    var freshLogin by mutableStateOf(false)
        private set

    fun requireUnlockAgain() {
        freshLogin = false
    }

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = SessionState.Loading
            val uid = authRepo.currentUid
            if (uid == null) {
                _state.value = SessionState.LoggedOut
                return@launch
            }
            when (val result = authRepo.loadProfile(uid)) {
                is AppResult.Success -> _state.value = evaluate(result.data)
                is AppResult.Error -> _state.value = SessionState.Error(result.message)
            }
        }
    }
    /** Reloads the profile silently (no splash). Emits only if something really changed. */
    fun reloadProfileQuietly() {
        val uid = authRepo.currentUid ?: return
        if (_state.value !is SessionState.Ready) return
        viewModelScope.launch {
            val r = authRepo.loadProfile(uid)
            if (r is AppResult.Success) _state.value = evaluate(r.data)
        }
    }

    fun onLoggedIn(user: AppUser) {
        freshLogin = true
        _state.value = evaluate(user)
    }

    fun logout() {
        freshLogin = false
        authRepo.logout()
        _state.value = SessionState.LoggedOut
    }

    fun finishOnboarding() {
        viewModelScope.launch { prefs.setOnboardingDone() }
    }

    private fun evaluate(user: AppUser): SessionState = when {
        !user.isActive -> SessionState.Disabled(user)
        user.mustChangePassword -> SessionState.NeedsPasswordChange(user)
        else -> SessionState.Ready(user)
    }
}
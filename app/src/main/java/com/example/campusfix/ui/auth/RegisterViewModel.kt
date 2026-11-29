package com.example.campusfix.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Block
import com.example.campusfix.data.model.Residency
import com.example.campusfix.data.repo.AuthRepo
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.data.repo.RegisterForm
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.RegNoMapper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val regNo: String = "",
    val name: String = "",
    val phone: String = "",
    val password: String = "",
    val confirm: String = "",
    val residency: String = Residency.HOSTEL,
    val blocks: List<Block> = emptyList(),
    val blocksLoading: Boolean = true,
    val blocksError: String? = null,
    val selectedBlock: Block? = null,
    val roomNo: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

class RegisterViewModel(
    private val authRepo: AuthRepo,
    private val masterRepo: MasterDataRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(RegisterUiState())
    val ui: StateFlow<RegisterUiState> = _ui.asStateFlow()

    init {
        loadBlocks()
    }

    fun loadBlocks() {
        _ui.update { it.copy(blocksLoading = true, blocksError = null) }
        viewModelScope.launch {
            when (val r = masterRepo.getBlocks(hostelOnly = true)) {
                is AppResult.Success ->
                    _ui.update { it.copy(blocks = r.data, blocksLoading = false) }
                is AppResult.Error ->
                    _ui.update { it.copy(blocksLoading = false, blocksError = r.message) }
            }
        }
    }

    fun onRegNo(v: String) = _ui.update { it.copy(regNo = v, error = null) }
    fun onName(v: String) = _ui.update { it.copy(name = v, error = null) }
    fun onPhone(v: String) = _ui.update { it.copy(phone = v, error = null) }
    fun onPassword(v: String) = _ui.update { it.copy(password = v, error = null) }
    fun onConfirm(v: String) = _ui.update { it.copy(confirm = v, error = null) }
    fun onResidency(v: String) = _ui.update { it.copy(residency = v, error = null) }
    fun onBlock(b: Block) = _ui.update { it.copy(selectedBlock = b, error = null) }
    fun onRoom(v: String) = _ui.update { it.copy(roomNo = v, error = null) }

    fun register(onSuccess: (AppUser) -> Unit) {
        val s = _ui.value
        if (s.isLoading) return

        val problem: String? = when {
            !RegNoMapper.isValid(s.regNo) ->
                "Enter a valid registration number (letters and digits only, 4–20 characters)."
            s.name.trim().length < 2 -> "Enter your full name."
            s.password.length < 6 -> "Password must be at least 6 characters."
            s.password != s.confirm -> "Passwords do not match."
            s.residency == Residency.HOSTEL && s.selectedBlock == null -> "Select your hostel block."
            s.residency == Residency.HOSTEL && s.roomNo.isBlank() -> "Enter your room number."
            else -> null
        }
        if (problem != null) {
            _ui.update { it.copy(error = problem) }
            return
        }

        val hostel = s.residency == Residency.HOSTEL
        val form = RegisterForm(
            regNo = s.regNo,
            name = s.name,
            phone = s.phone,
            password = s.password,
            residencyType = s.residency,
            blockId = if (hostel) s.selectedBlock?.id.orEmpty() else "",
            blockName = if (hostel) s.selectedBlock?.name.orEmpty() else "",
            roomNo = if (hostel) s.roomNo else ""
        )
        _ui.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val r = authRepo.registerStudent(form)) {
                is AppResult.Success -> {
                    _ui.update { it.copy(isLoading = false) }
                    onSuccess(r.data)
                }
                is AppResult.Error -> _ui.update { it.copy(isLoading = false, error = r.message) }
            }
        }
    }
}
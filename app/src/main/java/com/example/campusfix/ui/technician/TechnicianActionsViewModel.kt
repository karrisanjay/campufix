package com.example.campusfix.ui.technician

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.repo.TechnicianRepo
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.ImageCompressor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class TechActionsUiState(
    val busy: Boolean = false,
    val message: String? = null,
    val failedAttempts: Int = 0,
    val lockedUntil: Long = 0L
)

class TechnicianActionsViewModel(
    private val appContext: Context,
    private val tech: AppUser,
    private val repo: TechnicianRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(TechActionsUiState())
    val ui: StateFlow<TechActionsUiState> = _ui.asStateFlow()

    private var pendingFile: File? = null
    private var pendingUri: Uri? = null
    private var pendingKind: String = "after"

    fun consumeMessage() = _ui.update { it.copy(message = null) }

    private fun toast(text: String) = _ui.update { it.copy(message = text) }

    private fun perform(okMessage: String, onOk: () -> Unit = {}, call: suspend () -> AppResult<Unit>) {
        if (_ui.value.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = call()) {
                is AppResult.Success -> {
                    _ui.update { it.copy(busy = false, message = okMessage) }
                    onOk()
                }
                is AppResult.Error -> _ui.update { it.copy(busy = false, message = r.message) }
            }
        }
    }

    fun start(t: Ticket) = perform("Work started.") { repo.start(t, tech) }

    fun hold(t: Ticket, reason: String, onOk: () -> Unit) =
        perform("Ticket put on hold.", onOk) { repo.hold(t, tech, reason) }

    fun addUpdate(t: Ticket, note: String, onOk: () -> Unit) =
        perform("Update added.", onOk) { repo.addUpdate(t, tech, note) }

    fun finishWithoutCode(t: Ticket, note: String, onOk: () -> Unit) =
        perform("Marked as finished. The office will confirm.", onOk) { repo.finishWithoutCode(t, tech, note) }

    /** 3 wrong codes lock the screen for 5 minutes (client-side slow-down). */
    fun closeWithCode(t: Ticket, pin: String, onOk: () -> Unit) {
        val s = _ui.value
        val now = System.currentTimeMillis()
        if (now < s.lockedUntil) {
            val minutes = ((s.lockedUntil - now) / 60_000L) + 1
            toast("Too many wrong codes. Try again in $minutes minute(s).")
            return
        }
        if (pin.length != 6 || !pin.all { it.isDigit() }) {
            toast("The code has 6 digits.")
            return
        }
        if (s.busy) return
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = repo.closeWithCode(t, tech, pin)) {
                is AppResult.Success -> {
                    _ui.update { it.copy(busy = false, failedAttempts = 0, message = "Ticket closed. Well done!") }
                    onOk()
                }
                is AppResult.Error -> {
                    val attempts = _ui.value.failedAttempts + 1
                    if (attempts >= MAX_ATTEMPTS) {
                        _ui.update {
                            it.copy(
                                busy = false, failedAttempts = 0,
                                lockedUntil = System.currentTimeMillis() + LOCK_MS,
                                message = "Wrong code 3 times. Locked for 5 minutes."
                            )
                        }
                    } else {
                        _ui.update {
                            it.copy(
                                busy = false, failedAttempts = attempts,
                                message = r.message + " (${MAX_ATTEMPTS - attempts} tries left)"
                            )
                        }
                    }
                }
            }
        }
    }

    // ----------------------------------------------------------------- photos

    fun prepareCameraUri(kind: String): Uri {
        val dir = File(appContext.cacheDir, "camera").apply { mkdirs() }
        val file = File.createTempFile("work_", ".jpg", dir)
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
        pendingFile = file
        pendingUri = uri
        pendingKind = kind
        return uri
    }

    fun onCameraResult(t: Ticket, success: Boolean) {
        val file = pendingFile
        val uri = pendingUri
        pendingFile = null
        pendingUri = null
        if (!success || file == null || uri == null) {
            file?.delete()
            return
        }
        uploadPhotos(t, listOf(uri), pendingKind) { file.delete() }
    }

    fun uploadPhotos(t: Ticket, uris: List<Uri>, kind: String, onDone: () -> Unit = {}) {
        if (uris.isEmpty()) {
            onDone()
            return
        }
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            var ok = 0
            var failed = 0
            for (uri in uris.take(MAX_PHOTOS_PER_ACTION)) {
                val bytes = withContext(Dispatchers.IO) { ImageCompressor.compress(appContext, uri) }
                if (bytes == null) {
                    failed++
                    continue
                }
                if (repo.addPhoto(t, tech, bytes, kind) is AppResult.Success) ok++ else failed++
            }
            _ui.update {
                it.copy(
                    busy = false,
                    message = if (failed == 0) "$ok photo(s) added." else "$ok added, $failed failed."
                )
            }
            onDone()
        }
    }

    private companion object {
        const val MAX_ATTEMPTS = 3
        const val LOCK_MS = 5 * 60 * 1000L
        const val MAX_PHOTOS_PER_ACTION = 3
    }
}
package com.example.campusfix.ui.student

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.domain.RoomAccess
import com.example.campusfix.domain.RoomOwnership
import com.example.campusfix.util.AppResult
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class QrScanUiState(
    val busy: Boolean = false,
    val blockedTitle: String? = null,
    val blockedReason: String? = null
)

class QrScannerViewModel(
    private val user: AppUser,
    private val master: MasterDataRepo
) : ViewModel() {

    private val _ui = MutableStateFlow(QrScanUiState())
    val ui: StateFlow<QrScanUiState> = _ui.asStateFlow()

    fun dismissDialog() = _ui.update { it.copy(blockedTitle = null, blockedReason = null) }

    fun scan(activityContext: Context, onAllowed: (blockId: String, roomId: String) -> Unit) {
        if (_ui.value.busy) return
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()
        val scanner = GmsBarcodeScanning.getClient(activityContext, options)

        _ui.update { it.copy(busy = true, blockedTitle = null, blockedReason = null) }
        viewModelScope.launch {
            try {
                val barcode = scanner.startScan().await()
                val raw = barcode.rawValue.orEmpty()
                verifyPayload(raw, onAllowed)
            } catch (e: Exception) {
                // User cancelled or Play Services scanner unavailable
                val msg = e.message.orEmpty()
                if (!msg.contains("cancel", ignoreCase = true)) {
                    _ui.update {
                        it.copy(
                            busy = false,
                            blockedTitle = "Scanner unavailable",
                            blockedReason = "Could not open the QR scanner (${msg.ifBlank { "check Google Play Services" }})."
                        )
                    }
                } else {
                    _ui.update { it.copy(busy = false) }
                }
            }
        }
    }

    private suspend fun verifyPayload(raw: String, onAllowed: (String, String) -> Unit) {
        val loc = RoomOwnership.parseQr(raw)
        if (loc == null) {
            _ui.update {
                it.copy(
                    busy = false,
                    blockedTitle = "Unrecognised QR code",
                    blockedReason = "This QR code is not a valid LPU FixIt location code."
                )
            }
            return
        }
        val block = (master.getBlock(loc.blockId) as? AppResult.Success)?.data
        val room = (master.getRoom(loc.blockId, loc.roomId) as? AppResult.Success)?.data
        if (block == null || !block.isActive || room == null) {
            _ui.update {
                it.copy(
                    busy = false,
                    blockedTitle = "Location not found",
                    blockedReason = "This room or block is no longer active. Please report the issue manually."
                )
            }
            return
        }
        when (val access = RoomOwnership.canReport(user, block.id, room.roomNo, room.isCommonArea)) {
            is RoomAccess.Allowed -> {
                _ui.update { it.copy(busy = false) }
                onAllowed(block.id, room.id)
            }
            is RoomAccess.Denied -> {
                _ui.update {
                    it.copy(
                        busy = false,
                        blockedTitle = "Cannot report another student's room",
                        blockedReason = "Scanned ${block.name}, room ${room.roomNo}.\n\n${access.reason}"
                    )
                }
            }
        }
    }
}
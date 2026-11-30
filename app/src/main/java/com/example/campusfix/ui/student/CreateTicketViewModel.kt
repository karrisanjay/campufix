package com.example.campusfix.ui.student

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusfix.data.ai.TriageResult
import com.example.campusfix.data.ai.TriageService
import com.example.campusfix.data.model.AppUser
import com.example.campusfix.data.model.Block
import com.example.campusfix.data.model.Category
import com.example.campusfix.data.model.Room
import com.example.campusfix.data.model.SlaSettings
import com.example.campusfix.data.model.Ticket
import com.example.campusfix.data.repo.CreatedTicket
import com.example.campusfix.data.repo.MasterDataRepo
import com.example.campusfix.data.repo.TicketDraft
import com.example.campusfix.data.repo.TicketRepo
import com.example.campusfix.ui.common.floorLabel
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.ImageCompressor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** A compressed photo waiting to be uploaded. Plain class on purpose (ByteArray equality). */
class PhotoItem(val id: Long, val bytes: ByteArray)

data class CreateTicketUiState(
    val step: Int = 0,
    val categories: List<Category> = emptyList(),
    val blocks: List<Block> = emptyList(),
    val loadingMaster: Boolean = true,
    val masterError: String? = null,
    val categoryId: String? = null,
    val subCategoryId: String? = null,
    val blockId: String? = null,
    val floor: Int? = null,
    val rooms: List<Room> = emptyList(),
    val roomsLoading: Boolean = false,
    val roomId: String? = null,
    val manualRoom: Boolean = false,
    val roomText: String = "",
    val description: String = "",
    val photos: List<PhotoItem> = emptyList(),
    val photoBusy: Boolean = false,
    val submitting: Boolean = false,
    val error: String? = null,
    val created: CreatedTicket? = null,
    // Phase 7
    val triage: TriageResult? = null,
    val triaging: Boolean = false,
    val duplicates: List<Ticket> = emptyList(),
    val duplicatesDismissed: Boolean = false,
    val meTooBusy: Boolean = false,
    val meTooDone: Ticket? = null
) {
    val roomsOnFloor: List<Room>
        get() = if (floor == null) emptyList() else rooms.filter { it.floor == floor }

    val isManualRoom: Boolean
        get() = floor != null && !roomsLoading && (manualRoom || roomsOnFloor.isEmpty())

    /** On the review step Submit waits for triage and for the duplicate question. */
    val canProceed: Boolean
        get() = step != TOTAL_STEPS - 1 ||
                (!triaging && triage != null && (duplicates.isEmpty() || duplicatesDismissed))
}

const val TOTAL_STEPS = 4

fun floorOptions(block: Block?, rooms: List<Room>): List<Int> = when {
    rooms.isNotEmpty() -> rooms.map { it.floor }.distinct().sorted()
    block != null -> (0..block.floors).toList()
    else -> emptyList()
}

class CreateTicketViewModel(
    private val appContext: Context,
    private val user: AppUser,
    private val master: MasterDataRepo,
    private val tickets: TicketRepo,
    private val triageService: TriageService
) : ViewModel() {

    private val _ui = MutableStateFlow(CreateTicketUiState())
    val ui: StateFlow<CreateTicketUiState> = _ui.asStateFlow()

    val uid: String get() = user.uid

    private val roomCache = mutableMapOf<String, List<Room>>()
    private var pendingCameraFile: File? = null
    private var pendingCameraUri: Uri? = null
    private var nextPhotoId = 0L
    private var analysisJob: Job? = null

    init {
        loadMaster()
    }

    // ------------------------------------------------------------ master data

    fun loadMaster() {
        _ui.update { it.copy(loadingMaster = true, masterError = null) }
        viewModelScope.launch {
            val c = master.getCategories()
            val b = master.getBlocks()
            val categories = (c as? AppResult.Success)?.data
            val blocks = (b as? AppResult.Success)?.data
            if (categories == null || blocks == null) {
                val msg = (c as? AppResult.Error)?.message
                    ?: (b as? AppResult.Error)?.message
                    ?: "Could not load the form data."
                _ui.update { it.copy(loadingMaster = false, masterError = msg) }
                return@launch
            }
            _ui.update { it.copy(categories = categories, blocks = blocks, loadingMaster = false) }
            if (blocks.any { it.id == user.blockId }) selectBlock(user.blockId, prefillHomeRoom = true)
        }
    }

    // ---------------------------------------------------------------- inputs

    fun selectCategory(id: String) =
        _ui.update { it.copy(categoryId = id, subCategoryId = null, error = null) }

    fun selectSub(id: String) = _ui.update { it.copy(subCategoryId = id, error = null) }

    fun selectBlock(blockId: String, prefillHomeRoom: Boolean = false) {
        val cached = roomCache[blockId]
        _ui.update {
            it.copy(
                blockId = blockId, floor = null, roomId = null, manualRoom = false, roomText = "",
                rooms = cached.orEmpty(), roomsLoading = cached == null, error = null
            )
        }
        if (cached != null) {
            if (prefillHomeRoom) applyHomeRoom()
            return
        }
        viewModelScope.launch {
            val rooms = (master.getRooms(blockId) as? AppResult.Success)?.data.orEmpty()
            roomCache[blockId] = rooms
            _ui.update { s -> if (s.blockId == blockId) s.copy(rooms = rooms, roomsLoading = false) else s }
            if (prefillHomeRoom) applyHomeRoom()
        }
    }

    private fun applyHomeRoom() {
        val s = _ui.value
        if (s.blockId != user.blockId) return
        val match = s.rooms.firstOrNull {
            !it.isCommonArea && it.roomNo.equals(user.roomNo, ignoreCase = true)
        } ?: return
        _ui.update { it.copy(floor = match.floor, roomId = match.id, manualRoom = false) }
    }

    fun selectFloor(floor: Int) =
        _ui.update { it.copy(floor = floor, roomId = null, manualRoom = false, roomText = "", error = null) }

    fun selectRoom(roomId: String) = _ui.update { it.copy(roomId = roomId, manualRoom = false, error = null) }

    fun enableManualRoom() = _ui.update { it.copy(manualRoom = true, roomId = null, error = null) }

    fun onRoomText(v: String) = _ui.update { it.copy(roomText = v.take(40), error = null) }

    fun onDescription(v: String) = _ui.update { it.copy(description = v.take(500), error = null) }

    fun reportError(message: String) = _ui.update { it.copy(error = message) }

    // ----------------------------------------------------------------- photos

    fun prepareCameraUri(): Uri {
        val dir = File(appContext.cacheDir, "camera").apply { mkdirs() }
        val file = File.createTempFile("photo_", ".jpg", dir)
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
        pendingCameraFile = file
        pendingCameraUri = uri
        return uri
    }

    fun onCameraResult(success: Boolean) {
        val file = pendingCameraFile
        val uri = pendingCameraUri
        pendingCameraFile = null
        pendingCameraUri = null
        if (!success || file == null || uri == null) {
            file?.delete()
            return
        }
        addPhotos(listOf(uri)) { file.delete() }
    }

    fun addPhotos(uris: List<Uri>, onDone: () -> Unit = {}) {
        if (uris.isEmpty()) {
            onDone()
            return
        }
        val room = TicketRepo.MAX_PHOTOS - _ui.value.photos.size
        if (room <= 0) {
            _ui.update { it.copy(error = "You can add up to ${TicketRepo.MAX_PHOTOS} photos.") }
            onDone()
            return
        }
        _ui.update { it.copy(photoBusy = true, error = null) }
        viewModelScope.launch {
            val added = mutableListOf<PhotoItem>()
            var failed = 0
            for (uri in uris.take(room)) {
                val bytes = withContext(Dispatchers.IO) { ImageCompressor.compress(appContext, uri) }
                if (bytes != null) added += PhotoItem(nextPhotoId++, bytes) else failed++
            }
            _ui.update {
                it.copy(
                    photoBusy = false,
                    photos = it.photos + added,
                    error = if (failed > 0) "$failed photo(s) could not be read." else it.error
                )
            }
            onDone()
        }
    }

    fun removePhoto(id: Long) = _ui.update { it.copy(photos = it.photos.filterNot { p -> p.id == id }) }

    // ------------------------------------------------------------- navigation

    fun next() {
        val s = _ui.value
        val problem: String? = when (s.step) {
            0 -> when {
                s.categoryId == null -> "Choose a category."
                s.subCategoryId == null -> "Choose the sub-category that matches your problem."
                else -> null
            }
            1 -> when {
                s.blockId == null -> "Choose the block or building."
                s.floor == null -> "Choose the floor."
                s.isManualRoom && s.roomText.trim().isEmpty() -> "Type the room or area."
                !s.isManualRoom && s.roomId == null -> "Choose the room or area."
                else -> null
            }
            2 -> if (s.description.trim().length < 10) "Describe the problem in at least 10 characters." else null
            else -> null
        }
        if (problem != null) {
            _ui.update { it.copy(error = problem) }
            return
        }
        val newStep = (s.step + 1).coerceAtMost(TOTAL_STEPS - 1)
        _ui.update { it.copy(step = newStep, error = null) }
        if (newStep == TOTAL_STEPS - 1) analyze()
    }

    fun back() {
        analysisJob?.cancel()
        _ui.update { it.copy(step = (it.step - 1).coerceAtLeast(0), error = null, triaging = false) }
    }

    // ------------------------------------------------------- Phase 7: triage

    private fun locationText(s: CreateTicketUiState): String {
        val block = s.blocks.firstOrNull { it.id == s.blockId }?.name.orEmpty()
        val room = if (s.isManualRoom) s.roomText.trim()
        else s.rooms.firstOrNull { it.id == s.roomId }?.roomNo.orEmpty()
        return "$block, ${s.floor?.let { floorLabel(it) }.orEmpty()}, $room"
    }

    private fun analyze() {
        val s = _ui.value
        analysisJob?.cancel()
        _ui.update { it.copy(triaging = true, triage = null, duplicates = emptyList(), duplicatesDismissed = false) }
        analysisJob = viewModelScope.launch {
            val result = triageService.triage(
                categories = s.categories,
                description = s.description,
                location = locationText(s),
                photo = s.photos.firstOrNull()?.bytes
            )
            _ui.update { it.copy(triage = result, triaging = false) }
            refreshDuplicates()
        }
    }

    private suspend fun refreshDuplicates() {
        val s = _ui.value
        val blockId = s.blockId ?: return
        val floor = s.floor ?: return
        val ids = setOfNotNull(s.categoryId, s.triage?.categoryId)
        val list = (tickets.findSimilarOpen(blockId, floor, ids) as? AppResult.Success)?.data.orEmpty()
        _ui.update { it.copy(duplicates = list, duplicatesDismissed = false) }
    }

    fun applySuggestedCategory() {
        val t = _ui.value.triage ?: return
        _ui.update { it.copy(categoryId = t.categoryId, subCategoryId = t.subCategoryId) }
        viewModelScope.launch { refreshDuplicates() }
    }

    fun dismissDuplicates() = _ui.update { it.copy(duplicatesDismissed = true) }

    fun addMeToo(ticketId: String) {
        val target = _ui.value.duplicates.firstOrNull { it.id == ticketId } ?: return
        if (_ui.value.meTooBusy) return
        _ui.update { it.copy(meTooBusy = true, error = null) }
        viewModelScope.launch {
            when (val r = tickets.addMeToo(ticketId, user.uid)) {
                is AppResult.Success -> _ui.update { it.copy(meTooBusy = false, meTooDone = target) }
                is AppResult.Error -> _ui.update { it.copy(meTooBusy = false, error = r.message) }
            }
        }
    }

    // ----------------------------------------------------------------- submit

    fun submit() {
        val s = _ui.value
        if (s.submitting) return
        val triage = s.triage
        val cat = s.categories.firstOrNull { it.id == s.categoryId }
        val sub = cat?.subCategories?.firstOrNull { it.id == s.subCategoryId }
        val block = s.blocks.firstOrNull { it.id == s.blockId }
        val floor = s.floor
        val room = s.rooms.firstOrNull { it.id == s.roomId }
        val manual = s.isManualRoom
        val roomNo = if (manual) s.roomText.trim() else room?.roomNo.orEmpty()

        if (triage == null) {
            _ui.update { it.copy(error = "Please wait for the smart check to finish.") }
            return
        }
        if (cat == null || sub == null || block == null || floor == null || roomNo.isEmpty()) {
            _ui.update { it.copy(error = "Something is missing. Go back and check each step.") }
            return
        }
        if (s.description.trim().length < 10) {
            _ui.update { it.copy(error = "Describe the problem in at least 10 characters.") }
            return
        }

        _ui.update { it.copy(submitting = true, error = null) }
        viewModelScope.launch {
            val since = System.currentTimeMillis() - 24L * 60 * 60 * 1000
            val recent = (tickets.countTicketsSince(user.uid, since) as? AppResult.Success)?.data ?: 0
            if (recent >= TicketRepo.MAX_PER_DAY) {
                _ui.update {
                    it.copy(
                        submitting = false,
                        error = "You have reached the limit of ${TicketRepo.MAX_PER_DAY} tickets in 24 hours. " +
                                "For something urgent please contact the hostel office."
                    )
                }
                return@launch
            }

            val sla = (master.getSla() as? AppResult.Success)?.data ?: SlaSettings()
            val aiCat = s.categories.firstOrNull { it.id == triage.categoryId }
            val aiSub = aiCat?.subCategories?.firstOrNull { it.id == triage.subCategoryId }
            val draft = TicketDraft(
                categoryId = cat.id,
                categoryName = cat.name,
                subCategoryId = sub.id,
                subCategoryName = sub.name,
                blockId = block.id,
                blockName = block.name,
                floor = floor,
                roomNo = roomNo,
                isCommonArea = !manual && room?.isCommonArea == true,
                description = s.description.trim(),
                photos = s.photos.map { it.bytes },
                priority = triage.priority,
                aiCategory = "${aiCat?.name.orEmpty()} › ${aiSub?.name.orEmpty()}",
                aiPriority = triage.priority,
                aiConfidence = triage.confidence,
                aiReason = triage.reason,
                isEmergency = triage.isEmergency
            )
            // sla is only used inside TicketRepo, passed through as before
            when (val r = tickets.createTicket(draft, user, sla)) {
                is AppResult.Success -> _ui.update { it.copy(submitting = false, created = r.data) }
                is AppResult.Error -> _ui.update { it.copy(submitting = false, error = r.message) }
            }
        }
    }
}
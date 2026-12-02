package com.example.campusfix.data.repo

import android.content.Context
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.io.File

data class SavedTicketDraft(
    val categoryId: String?,
    val subCategoryId: String?,
    val blockId: String?,
    val floor: Int?,
    val roomId: String?,
    val roomText: String,
    val description: String,
    val photos: List<ByteArray>
)

/** One draft per user. JSON in DataStore, JPEGs in filesDir (not cacheDir, which Android may clear). */
class DraftRepo(private val context: Context, private val prefs: PrefsRepo) {

    private fun photoDir(uid: String) = File(context.filesDir, "draft_$uid").apply { mkdirs() }

    suspend fun save(uid: String, draft: SavedTicketDraft) {
        val dir = photoDir(uid)
        dir.listFiles()?.forEach { it.delete() }
        draft.photos.forEachIndexed { idx, bytes -> File(dir, "p_$idx.jpg").writeBytes(bytes) }
        val json = JSONObject().apply {
            put("categoryId", draft.categoryId ?: JSONObject.NULL)
            put("subCategoryId", draft.subCategoryId ?: JSONObject.NULL)
            put("blockId", draft.blockId ?: JSONObject.NULL)
            put("floor", draft.floor ?: JSONObject.NULL)
            put("roomId", draft.roomId ?: JSONObject.NULL)
            put("roomText", draft.roomText)
            put("description", draft.description)
            put("photoCount", draft.photos.size)
        }.toString()
        prefs.saveDraftJson(uid, json)
    }

    suspend fun load(uid: String): SavedTicketDraft? {
        val raw = prefs.draftJson(uid).first() ?: return null
        return runCatching {
            val o = JSONObject(raw)
            val count = o.optInt("photoCount", 0)
            val photos = (0 until count).mapNotNull { i ->
                File(photoDir(uid), "p_$i.jpg").takeIf { it.exists() }?.readBytes()
            }
            SavedTicketDraft(
                categoryId = o.optString("categoryId").takeIf { it.isNotBlank() && it != "null" },
                subCategoryId = o.optString("subCategoryId").takeIf { it.isNotBlank() && it != "null" },
                blockId = o.optString("blockId").takeIf { it.isNotBlank() && it != "null" },
                floor = if (o.isNull("floor")) null else o.optInt("floor"),
                roomId = o.optString("roomId").takeIf { it.isNotBlank() && it != "null" },
                roomText = o.optString("roomText"),
                description = o.optString("description"),
                photos = photos
            )
        }.getOrNull()
    }

    suspend fun clear(uid: String) {
        photoDir(uid).listFiles()?.forEach { it.delete() }
        prefs.saveDraftJson(uid, null)
    }
}
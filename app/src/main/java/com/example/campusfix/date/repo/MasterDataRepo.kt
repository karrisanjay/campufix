package com.example.campusfix.data.repo

import com.example.campusfix.data.model.Block
import com.example.campusfix.data.model.Category
import com.example.campusfix.data.model.Paths
import com.example.campusfix.data.model.Room
import com.example.campusfix.data.model.SlaSettings
import com.example.campusfix.data.model.SubCategory
import com.example.campusfix.data.seed.SeedData
import com.example.campusfix.util.AppResult
import com.example.campusfix.util.safeCall
import com.example.campusfix.util.slugify
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/** Blocks, rooms, categories and SLA settings. Writes are admin-only (enforced by the rules). */
class MasterDataRepo(
    private val db: FirebaseFirestore,
    private val audit: AuditRepo
) {

    // ------------------------------------------------------------------ blocks

    /** Active blocks only (registration and ticket forms). */
    suspend fun getBlocks(hostelOnly: Boolean = false): AppResult<List<Block>> = safeCall {
        val snap = db.collection(Paths.BLOCKS).whereEqualTo("isActive", true).get().await()
        snap.toObjects(Block::class.java)
            .filter { !hostelOnly || it.type.startsWith("hostel") }
            .sortedBy { it.name }
    }


    /** Every block including inactive ones (admin screens). */
    suspend fun getAllBlocks(): AppResult<List<Block>> = safeCall {
        db.collection(Paths.BLOCKS).get().await()
            .toObjects(Block::class.java)
            .sortedBy { it.name.lowercase() }
    }

    suspend fun getBlock(id: String): AppResult<Block> = safeCall {
        db.collection(Paths.BLOCKS).document(id).get().await()
            .toObject(Block::class.java)
            ?: throw IllegalStateException("Block not found.")
    }

    private suspend fun requireUniqueBlockName(name: String, exceptId: String?) {
        val all = db.collection(Paths.BLOCKS).get().await().toObjects(Block::class.java)
        if (all.any { it.id != exceptId && it.name.equals(name, ignoreCase = true) }) {
            throw IllegalArgumentException("A block named \"$name\" already exists.")
        }
    }

    suspend fun createBlock(name: String, type: String, floors: Int): AppResult<String> = safeCall {
        val clean = name.trim()
        requireUniqueBlockName(clean, null)
        val ref = db.collection(Paths.BLOCKS).document()
        ref.set(
            mapOf("name" to clean, "type" to type, "floors" to floors, "isActive" to true)
        ).await()
        audit.log("block.create", "blocks/${ref.id}", after = clean)
        ref.id
    }

    /** Note: renaming does not rewrite names already copied into old tickets and user profiles. */
    suspend fun updateBlock(id: String, name: String, type: String, floors: Int): AppResult<Unit> = safeCall {
        val clean = name.trim()
        requireUniqueBlockName(clean, id)
        db.collection(Paths.BLOCKS).document(id)
            .update(mapOf("name" to clean, "type" to type, "floors" to floors)).await()
        audit.log("block.update", "blocks/$id", after = clean)
    }

    suspend fun setBlockActive(id: String, active: Boolean): AppResult<Unit> = safeCall {
        db.collection(Paths.BLOCKS).document(id).update("isActive", active).await()
        audit.log(if (active) "block.activate" else "block.deactivate", "blocks/$id")
    }

    // ------------------------------------------------------------------- rooms

    suspend fun getRooms(blockId: String): AppResult<List<Room>> = safeCall {
        db.collection(Paths.BLOCKS).document(blockId).collection(Paths.ROOMS).get().await()
            .toObjects(Room::class.java)
            .sortedWith(
                compareBy<Room>({ it.floor }, { it.isCommonArea }, { it.roomNo.length }, { it.roomNo })
            )
    }


    /** Fetches one room by document ID (used to verify isCommonArea and roomNo from Firestore). */
    suspend fun getRoom(blockId: String, roomId: String): AppResult<Room?> = safeCall {
        db.collection(Paths.BLOCKS).document(blockId)
            .collection(Paths.ROOMS).document(roomId)
            .get().await().toObject(Room::class.java)
    }
    /** Creates rooms prefix+from ... prefix+to on one floor. Re-running overwrites, never duplicates. */
    suspend fun addRoomRange(
        blockId: String, floor: Int, from: Int, to: Int, prefix: String
    ): AppResult<Int> = safeCall {
        require(floor in 0..60) { "Floor must be between 0 and 60." }
        require(from in 0..99999 && to in 0..99999) { "Room numbers must be between 0 and 99999." }
        require(from <= to) { "\"From\" must not be greater than \"To\"." }
        require(to - from < 500) { "Add at most 500 rooms at a time." }

        val roomsRef = db.collection(Paths.BLOCKS).document(blockId).collection(Paths.ROOMS)
        val numbers = (from..to).map { prefix.trim() + it }
        numbers.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { no ->
                batch.set(
                    roomsRef.document(slugify(no)),
                    mapOf("roomNo" to no, "floor" to floor, "isCommonArea" to false)
                )
            }
            batch.commit().await()
        }
        audit.log("rooms.add", "blocks/$blockId/rooms", after = "floor $floor: ${numbers.first()}..${numbers.last()}")
        numbers.size
    }

    suspend fun addCommonArea(blockId: String, name: String, floor: Int): AppResult<Unit> = safeCall {
        val clean = name.trim()
        require(clean.length >= 2) { "Enter a name for the common area." }
        require(floor in 0..60) { "Floor must be between 0 and 60." }
        db.collection(Paths.BLOCKS).document(blockId).collection(Paths.ROOMS)
            .document(slugify("${clean}_f$floor"))
            .set(mapOf("roomNo" to clean, "floor" to floor, "isCommonArea" to true)).await()
        audit.log("area.add", "blocks/$blockId/rooms", after = "$clean (floor $floor)")
    }

    suspend fun deleteRoom(blockId: String, roomId: String): AppResult<Unit> = safeCall {
        db.collection(Paths.BLOCKS).document(blockId).collection(Paths.ROOMS).document(roomId).delete().await()
        audit.log("room.delete", "blocks/$blockId/rooms/$roomId")
    }

    // -------------------------------------------------------------- categories

    /** Active categories only (ticket form). */
    suspend fun getCategories(): AppResult<List<Category>> = safeCall {
        db.collection(Paths.CATEGORIES).get().await()
            .toObjects(Category::class.java)
            .filter { it.isActive }
            .sortedBy { it.order }
    }

    suspend fun getAllCategories(): AppResult<List<Category>> = safeCall {
        db.collection(Paths.CATEGORIES).get().await()
            .toObjects(Category::class.java)
            .sortedWith(compareBy<Category>({ it.order }, { it.name }))
    }

    suspend fun getCategory(id: String): AppResult<Category> = safeCall {
        db.collection(Paths.CATEGORIES).document(id).get().await()
            .toObject(Category::class.java)
            ?: throw IllegalStateException("Category not found.")
    }

    suspend fun createCategory(name: String, icon: String): AppResult<String> = safeCall {
        val clean = name.trim()
        val id = slugify(clean)
        require(id.isNotEmpty()) { "Enter a valid category name." }
        val ref = db.collection(Paths.CATEGORIES).document(id)
        if (ref.get().await().exists()) {
            throw IllegalArgumentException("Category \"$clean\" already exists.")
        }
        val maxOrder = db.collection(Paths.CATEGORIES).get().await()
            .toObjects(Category::class.java).maxOfOrNull { it.order } ?: -1
        ref.set(
            mapOf(
                "name" to clean,
                "icon" to icon,
                "order" to maxOrder + 1,
                "isActive" to true,
                // every category starts with one sub-category so the ticket form always works
                "subCategories" to listOf(mapOf("id" to "other", "name" to "Other"))
            )
        ).await()
        audit.log("category.create", "categories/$id", after = clean)
        id
    }

    suspend fun updateCategory(id: String, name: String, icon: String): AppResult<Unit> = safeCall {
        require(name.trim().length >= 2) { "Enter a category name." }
        db.collection(Paths.CATEGORIES).document(id)
            .update(mapOf("name" to name.trim(), "icon" to icon)).await()
        audit.log("category.update", "categories/$id", after = name.trim())
    }

    suspend fun setCategoryActive(id: String, active: Boolean): AppResult<Unit> = safeCall {
        db.collection(Paths.CATEGORIES).document(id).update("isActive", active).await()
        audit.log(if (active) "category.activate" else "category.deactivate", "categories/$id")
    }

    suspend fun saveSubCategories(categoryId: String, subs: List<SubCategory>): AppResult<Unit> = safeCall {
        db.collection(Paths.CATEGORIES).document(categoryId)
            .update("subCategories", subs.map { mapOf("id" to it.id, "name" to it.name) }).await()
        audit.log("category.subs", "categories/$categoryId", after = subs.joinToString { it.name })
    }

    // --------------------------------------------------------------------- SLA

    suspend fun getSla(): AppResult<SlaSettings> = safeCall {
        db.collection(Paths.SETTINGS).document(Paths.SLA_DOC).get().await()
            .toObject(SlaSettings::class.java) ?: SlaSettings()
    }

    suspend fun saveSla(s: SlaSettings): AppResult<Unit> = safeCall {
        db.collection(Paths.SETTINGS).document(Paths.SLA_DOC).set(
            mapOf("critical" to s.critical, "high" to s.high, "medium" to s.medium, "low" to s.low)
        ).await()
        audit.log("sla.update", "settings/sla", after = "${s.critical}/${s.high}/${s.medium}/${s.low}")
    }

    // -------------------------------------------------------------------- seed

    /** Creates default categories, SLA settings and the ticket counter if missing. */
    suspend fun seedDefaults(): AppResult<String> = safeCall {
        val existing = db.collection(Paths.CATEGORIES).limit(1).get().await()
        if (!existing.isEmpty) {
            return@safeCall "Categories already exist. Nothing was changed."
        }
        val counterRef = db.collection(Paths.COUNTERS).document(Paths.TICKET_COUNTER_DOC)
        val counterExists = counterRef.get().await().exists()

        val batch = db.batch()
        SeedData.categories.forEachIndexed { index, c ->
            batch.set(db.collection(Paths.CATEGORIES).document(c.id), SeedData.categoryMap(c, index))
        }
        batch.set(db.collection(Paths.SETTINGS).document(Paths.SLA_DOC), SeedData.slaDefaults)
        if (!counterExists) batch.set(counterRef, mapOf("ticketSeq" to 0))
        batch.commit().await()
        audit.log("seed.defaults", "categories")
        "Loaded ${SeedData.categories.size} default categories, SLA settings and ticket counter."
    }
}
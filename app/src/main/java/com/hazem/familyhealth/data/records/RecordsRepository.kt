package com.hazem.familyhealth.data.records

import androidx.room.withTransaction
import com.hazem.familyhealth.data.db.AppDatabase
import com.hazem.familyhealth.data.db.Converters
import com.hazem.familyhealth.data.files.AttachmentStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.util.UUID

class RecordsRepository(
    private val db: AppDatabase,
    private val files: AttachmentStorage,
) {
    private val categoryDao = db.categoryDao()
    private val recordDao = db.recordDao()
    private val seedLock = Mutex()
    private val converters = Converters()

    // ---------------- categories ----------------

    val categories: Flow<List<Category>> = categoryDao.observeAll()
    val allFields: Flow<List<CategoryField>> = categoryDao.observeAllFields()
    val counts: Flow<Map<Long, Int>> = categoryDao.observeCounts().map { list -> list.associate { it.categoryId to it.count } }

    fun category(id: Long): Flow<Category?> = categoryDao.observe(id)
    fun fields(categoryId: Long): Flow<List<CategoryField>> = categoryDao.observeFields(categoryId)
    suspend fun getCategory(id: Long) = categoryDao.get(id)
    suspend fun getFields(categoryId: Long) = categoryDao.getFields(categoryId)
    suspend fun builtIn(key: String) = categoryDao.getBuiltIn(key)

    /** Creates the five built-in categories and their fields the first time (idempotent). */
    suspend fun ensureDefaults() = seedLock.withLock {
        db.withTransaction {
            DefaultCategories.fields.entries.forEachIndexed { index, (key, specs) ->
                if (categoryDao.getBuiltIn(key) == null) {
                    val id = categoryDao.insert(
                        Category(builtInKey = key, iconKey = DefaultCategories.icons.getValue(key), sortOrder = index),
                    )
                    categoryDao.insertFields(specs.toFields(id, builtIn = true))
                }
            }
        }
    }

    /**
     * Adds any built-in field that an existing built-in category is missing, keeping every field the
     * user already has (and its order) untouched. Runs on every start; a no-op once nothing is missing.
     */
    suspend fun ensureBuiltInFields() = seedLock.withLock {
        db.withTransaction {
            DefaultCategories.fields.forEach { (key, specs) ->
                val category = categoryDao.getBuiltIn(key) ?: return@forEach
                val current = categoryDao.getFields(category.id)
                val have = current.map { it.key }.toSet()
                val missing = specs.filter { it.key !in have }
                if (missing.isNotEmpty()) {
                    val start = (current.maxOfOrNull { it.sortOrder } ?: -1) + 1
                    categoryDao.insertFields(missing.toFields(category.id, builtIn = true, startOrder = start))
                }
            }
        }
    }

    suspend fun addCategory(name: String, iconKey: String, color: Long): Long = db.withTransaction {
        val id = categoryDao.insert(Category(name = name.trim(), iconKey = iconKey, color = color, sortOrder = categoryDao.nextSortOrder()))
        categoryDao.insertFields(DefaultCategories.customDefaults.toFields(id, builtIn = false))
        id
    }

    suspend fun updateCategory(category: Category) = categoryDao.update(category)

    suspend fun reorderCategories(ordered: List<Category>) =
        categoryDao.updateAll(ordered.mapIndexed { i, c -> c.copy(sortOrder = i) })

    /** Deletes a custom category, moving its records to [moveTo] or deleting them with their files. */
    suspend fun deleteCategory(category: Category, moveTo: Long?) {
        require(!category.isBuiltIn) { "Built-in categories can't be deleted" }
        val doomedFiles = if (moveTo == null) recordDao.attachmentFilesForCategory(category.id) else emptyList()
        db.withTransaction {
            if (moveTo != null) recordDao.moveCategory(category.id, moveTo) else recordDao.deleteForCategory(category.id)
            categoryDao.delete(category)
        }
        files.deleteAll(doomedFiles)
    }

    // ---------------- fields ----------------

    suspend fun addField(categoryId: Long, label: String, type: FieldType, contactNameKey: String? = null) {
        val existing = categoryDao.getFields(categoryId)
        categoryDao.insertField(
            CategoryField(
                categoryId = categoryId,
                key = "c_" + UUID.randomUUID().toString().take(8),
                type = type,
                label = label.trim(),
                sortOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1,
                contactNameKey = contactNameKey,
            ),
        )
    }

    suspend fun updateField(field: CategoryField) = categoryDao.updateField(field)

    /** Built-in fields are hidden (data kept); custom fields are removed from the form. */
    suspend fun removeField(field: CategoryField) {
        if (field.isBuiltIn) categoryDao.updateField(field.copy(isHidden = true)) else categoryDao.deleteField(field)
    }

    suspend fun reorderFields(ordered: List<CategoryField>) =
        categoryDao.updateFields(ordered.mapIndexed { i, f -> f.copy(sortOrder = i) })

    // ---------------- records ----------------

    fun all(): Flow<List<RecordRow>> = recordDao.observeAll()

    /** Number of records per family member. */
    val memberCounts: Flow<Map<Long, Int>> = recordDao.observeMemberCounts().map { l -> l.associate { it.memberId to it.count } }
    fun recent(limit: Int = 60): Flow<List<RecordRow>> = recordDao.observeRecent(limit)
    fun forMember(memberId: Long): Flow<List<RecordRow>> = recordDao.observeForMember(memberId)
    fun forCategory(categoryId: Long): Flow<List<RecordRow>> = recordDao.observeForCategory(categoryId)
    fun linkedTo(recordId: Long): Flow<List<RecordRow>> = recordDao.observeLinkedTo(recordId)

    fun withTag(tag: String): Flow<List<RecordRow>> =
        recordDao.observeWithTagLike(JSONObject.quote(tag)).map { rows -> rows.filter { tag in it.tags } }

    val allTags: Flow<List<String>> = recordDao.observeAllTags().map { rows ->
        rows.flatMap { json -> runCatching { converters.toStringList(json) }.getOrDefault(emptyList()) }
            .distinct()
            .sorted()
    }

    fun record(id: Long): Flow<MedicalRecord?> = recordDao.observe(id)
    suspend fun getRecord(id: Long) = recordDao.get(id)
    fun attachments(recordId: Long): Flow<List<Attachment>> = recordDao.observeAttachments(recordId)
    suspend fun getAttachments(recordId: Long) = recordDao.getAttachments(recordId)
    suspend fun getAttachment(id: Long) = recordDao.getAttachment(id)

    suspend fun recordsOf(memberId: Long, categoryId: Long) = recordDao.getForMemberAndCategory(memberId, categoryId)

    suspend fun saveRecord(record: MedicalRecord, added: List<Attachment>, removed: List<Attachment>): Long {
        val now = System.currentTimeMillis()
        val isNew = record.id == 0L
        val toSave = if (isNew) record.copy(createdAt = now, updatedAt = now) else record.copy(updatedAt = now)
        val id = recordDao.replaceAll(toSave, isNew, added, removed)
        files.deleteAll(removed.map { it.fileName })
        return id
    }

    suspend fun deleteRecord(record: MedicalRecord) {
        val attachments = recordDao.getAttachments(record.id)
        db.withTransaction {
            recordDao.clearLinksTo(record.id)
            recordDao.delete(record)
        }
        files.deleteAll(attachments.map { it.fileName })
    }

    /** File names of every attachment of a member (deleted together with the member). */
    suspend fun memberFiles(memberId: Long): List<String> = recordDao.attachmentFilesForMember(memberId)

    private fun List<FieldSpec>.toFields(categoryId: Long, builtIn: Boolean, startOrder: Int = 0) = mapIndexed { i, spec ->
        CategoryField(
            categoryId = categoryId,
            key = spec.key,
            type = spec.type,
            isBuiltIn = builtIn,
            sortOrder = startOrder + i,
            options = spec.options,
            contactNameKey = spec.contactNameKey,
        )
    }
}


package com.hazem.familyhealth.data.records

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Row used by every records list: the record plus counts needed for the card. */
data class RecordRow(
    val id: Long,
    val memberId: Long,
    val categoryId: Long,
    val dateEpochDay: Long,
    val fieldValues: Map<String, String>,
    val tags: List<String>,
    val linkedRecordId: Long?,
    val attachmentCount: Int,
)

data class CategoryCount(val categoryId: Long, val count: Int)

private const val ROW_SELECT = """
    SELECT r.id, r.memberId, r.categoryId, r.dateEpochDay, r.fieldValues, r.tags, r.linkedRecordId,
           (SELECT COUNT(*) FROM attachments a WHERE a.recordId = r.id) AS attachmentCount
    FROM records r
"""
private const val ROW_ORDER = " ORDER BY r.dateEpochDay DESC, r.id DESC"

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<Category>>

    @Query("SELECT * FROM categories ORDER BY sortOrder, id")
    suspend fun getAll(): List<Category>

    @Query("SELECT * FROM categories WHERE id = :id")
    fun observe(id: Long): Flow<Category?>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun get(id: Long): Category?

    @Query("SELECT * FROM categories WHERE builtInKey = :key LIMIT 1")
    suspend fun getBuiltIn(key: String): Category?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM categories")
    suspend fun nextSortOrder(): Int

    @Insert suspend fun insert(category: Category): Long
    @Update suspend fun update(category: Category)
    @Update suspend fun updateAll(categories: List<Category>)
    @Delete suspend fun delete(category: Category)

    @Query("SELECT * FROM category_fields WHERE categoryId = :categoryId ORDER BY sortOrder, id")
    fun observeFields(categoryId: Long): Flow<List<CategoryField>>

    @Query("SELECT * FROM category_fields WHERE categoryId = :categoryId ORDER BY sortOrder, id")
    suspend fun getFields(categoryId: Long): List<CategoryField>

    @Query("SELECT * FROM category_fields ORDER BY categoryId, sortOrder, id")
    fun observeAllFields(): Flow<List<CategoryField>>

    @Insert suspend fun insertFields(fields: List<CategoryField>)
    @Insert suspend fun insertField(field: CategoryField): Long
    @Update suspend fun updateField(field: CategoryField)
    @Update suspend fun updateFields(fields: List<CategoryField>)
    @Delete suspend fun deleteField(field: CategoryField)

    @Query("SELECT categoryId, COUNT(*) AS count FROM records GROUP BY categoryId")
    fun observeCounts(): Flow<List<CategoryCount>>
}

@Dao
interface RecordDao {
    @Query(ROW_SELECT + ROW_ORDER)
    fun observeAll(): Flow<List<RecordRow>>

    @Query(ROW_SELECT + ROW_ORDER + " LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<RecordRow>>

    @Query(ROW_SELECT + " WHERE r.memberId = :memberId" + ROW_ORDER)
    fun observeForMember(memberId: Long): Flow<List<RecordRow>>

    @Query(ROW_SELECT + " WHERE r.categoryId = :categoryId" + ROW_ORDER)
    fun observeForCategory(categoryId: Long): Flow<List<RecordRow>>

    @Query(ROW_SELECT + " WHERE r.tags LIKE '%' || :quotedTag || '%'" + ROW_ORDER)
    fun observeWithTagLike(quotedTag: String): Flow<List<RecordRow>>

    @Query(ROW_SELECT + " WHERE r.memberId = :memberId AND r.categoryId = :categoryId" + ROW_ORDER)
    suspend fun getForMemberAndCategory(memberId: Long, categoryId: Long): List<RecordRow>

    @Query(ROW_SELECT + " WHERE r.linkedRecordId = :recordId" + ROW_ORDER)
    fun observeLinkedTo(recordId: Long): Flow<List<RecordRow>>

    @Query("SELECT * FROM records WHERE id = :id")
    fun observe(id: Long): Flow<MedicalRecord?>

    @Query("SELECT * FROM records WHERE id = :id")
    suspend fun get(id: Long): MedicalRecord?

    @Query("SELECT memberId, COUNT(*) AS count FROM records GROUP BY memberId")
    fun observeMemberCounts(): Flow<List<com.hazem.familyhealth.data.family.MemberCount>>

    @Query("SELECT tags FROM records")
    fun observeAllTags(): Flow<List<String>>

    @Insert suspend fun insert(record: MedicalRecord): Long
    @Update suspend fun update(record: MedicalRecord)
    @Delete suspend fun delete(record: MedicalRecord)

    @Query("DELETE FROM records WHERE categoryId = :categoryId")
    suspend fun deleteForCategory(categoryId: Long)

    @Query("UPDATE records SET categoryId = :toCategoryId WHERE categoryId = :fromCategoryId")
    suspend fun moveCategory(fromCategoryId: Long, toCategoryId: Long)

    @Query("UPDATE records SET linkedRecordId = NULL WHERE linkedRecordId = :recordId")
    suspend fun clearLinksTo(recordId: Long)

    // ---- attachments ----
    @Query("SELECT * FROM attachments WHERE recordId = :recordId ORDER BY sortOrder, id")
    fun observeAttachments(recordId: Long): Flow<List<Attachment>>

    @Query("SELECT * FROM attachments WHERE recordId = :recordId ORDER BY sortOrder, id")
    suspend fun getAttachments(recordId: Long): List<Attachment>

    @Query("SELECT * FROM attachments WHERE id = :id")
    suspend fun getAttachment(id: Long): Attachment?

    @Query("SELECT a.fileName FROM attachments a JOIN records r ON a.recordId = r.id WHERE r.memberId = :memberId")
    suspend fun attachmentFilesForMember(memberId: Long): List<String>

    @Query("SELECT a.fileName FROM attachments a JOIN records r ON a.recordId = r.id WHERE r.categoryId = :categoryId")
    suspend fun attachmentFilesForCategory(categoryId: Long): List<String>

    @Insert suspend fun insertAttachments(attachments: List<Attachment>)
    @Delete suspend fun deleteAttachments(attachments: List<Attachment>)

    @Transaction
    suspend fun replaceAll(record: MedicalRecord, isNew: Boolean, added: List<Attachment>, removed: List<Attachment>): Long {
        val id = if (isNew) insert(record) else { update(record); record.id }
        if (removed.isNotEmpty()) deleteAttachments(removed)
        if (added.isNotEmpty()) insertAttachments(added.map { it.copy(recordId = id) })
        return id
    }
}

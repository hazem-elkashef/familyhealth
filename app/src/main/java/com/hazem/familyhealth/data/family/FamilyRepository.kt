package com.hazem.familyhealth.data.family

import com.hazem.familyhealth.data.files.AttachmentStorage
import com.hazem.familyhealth.data.files.PhotoStorage
import com.hazem.familyhealth.data.records.RecordsRepository
import kotlinx.coroutines.flow.Flow

class FamilyRepository(
    private val dao: FamilyMemberDao,
    private val fieldDao: ProfileFieldDao,
    private val photos: PhotoStorage,
    private val records: RecordsRepository,
    private val attachments: AttachmentStorage,
) {
    val members: Flow<List<FamilyMember>> = dao.observeAll()

    fun member(id: Long): Flow<FamilyMember?> = dao.observe(id)

    // ---- the user's own profile fields ----
    val profileFields: Flow<List<ProfileField>> = fieldDao.observeAll()

    suspend fun addProfileField(label: String, type: ProfileFieldType) {
        val next = (fieldDao.getAll().maxOfOrNull { it.sortOrder } ?: -1) + 1
        fieldDao.insert(ProfileField(key = "p_" + java.util.UUID.randomUUID().toString().take(8), label = label.trim(), type = type, sortOrder = next))
    }

    suspend fun renameProfileField(field: ProfileField, label: String) = fieldDao.update(field.copy(label = label.trim()))

    /** Removes the field from profiles (values already saved stay in the database, hidden). */
    suspend fun deleteProfileField(field: ProfileField) = fieldDao.delete(field)

    suspend fun reorderProfileFields(ordered: List<ProfileField>) =
        fieldDao.updateAll(ordered.mapIndexed { i, f -> f.copy(sortOrder = i) })

    suspend fun get(id: Long): FamilyMember? = dao.get(id)

    /**
     * Inserts (id == 0) or updates a member. If the photo changed, the previous
     * photo file is removed once the database write has succeeded.
     */
    suspend fun save(member: FamilyMember, previousPhoto: String?): Long {
        val now = System.currentTimeMillis()
        val id = if (member.id == 0L) {
            dao.insert(member.copy(sortOrder = dao.nextSortOrder(), createdAt = now, updatedAt = now))
        } else {
            dao.update(member.copy(updatedAt = now))
            member.id
        }
        if (previousPhoto != null && previousPhoto != member.photoFileName) photos.delete(previousPhoto)
        return id
    }

    /**
     * Deletes the member, their photo, and all their records and attachment files.
     * Records and attachment rows go with the member through ON DELETE CASCADE.
     */
    suspend fun delete(member: FamilyMember) {
        val files = records.memberFiles(member.id)
        dao.delete(member)
        photos.delete(member.photoFileName)
        attachments.deleteAll(files)
    }

    /** Saves a new display order. */
    suspend fun reorder(ordered: List<FamilyMember>) {
        dao.updateAll(ordered.mapIndexed { index, m -> m.copy(sortOrder = index) })
    }
}

package com.hazem.familyhealth.data.family

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FamilyMemberDao {

    @Query("SELECT * FROM family_members ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<FamilyMember>>

    @Query("SELECT * FROM family_members WHERE id = :id")
    fun observe(id: Long): Flow<FamilyMember?>

    @Query("SELECT * FROM family_members WHERE id = :id")
    suspend fun get(id: Long): FamilyMember?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM family_members")
    suspend fun nextSortOrder(): Int

    @Insert
    suspend fun insert(member: FamilyMember): Long

    @Update
    suspend fun update(member: FamilyMember)

    @Update
    suspend fun updateAll(members: List<FamilyMember>)

    @Delete
    suspend fun delete(member: FamilyMember)
}

@Dao
interface ProfileFieldDao {
    @Query("SELECT * FROM profile_fields ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<ProfileField>>

    @Query("SELECT * FROM profile_fields ORDER BY sortOrder, id")
    suspend fun getAll(): List<ProfileField>

    @Insert suspend fun insert(field: ProfileField): Long
    @Update suspend fun update(field: ProfileField)
    @Update suspend fun updateAll(fields: List<ProfileField>)
    @Delete suspend fun delete(field: ProfileField)
}

data class MemberCount(val memberId: Long, val count: Int)

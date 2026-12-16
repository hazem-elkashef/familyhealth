package com.hazem.familyhealth.data.family

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * One family member and their personal medical profile.
 * Medical records (phase 3) will reference [id] with ON DELETE CASCADE.
 */
@Entity(tableName = "family_members")
data class FamilyMember(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** [Relation.key] */
    val relation: String,
    /** Free text, used only when relation is [Relation.OTHER]. */
    val customRelation: String? = null,
    /** Birth date as LocalDate.toEpochDay(); the age is always computed from it. */
    val birthDateEpochDay: Long,
    /** [BloodType.key] */
    val bloodType: String = BloodType.UNKNOWN.key,
    val allergies: List<String> = emptyList(),
    val chronicConditions: List<String> = emptyList(),
    /** File name inside the app's private photos folder, or null. */
    val photoFileName: String? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    /** Values of the user's own profile fields: [ProfileField.key] -> value (dates as epoch days). */
    @ColumnInfo(defaultValue = "{}")
    val extraValues: Map<String, String> = emptyMap(),
)

enum class ProfileFieldType { TEXT, MULTILINE, NUMBER, DATE, PHONE }

/** A field the user added to every member's profile (e.g. "Insurance number", "Weight"). */
@Entity(tableName = "profile_fields")
data class ProfileField(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val key: String,
    val label: String,
    val type: ProfileFieldType,
    val sortOrder: Int = 0,
)

// Derived values live outside the entity so Room never treats them as columns.
val FamilyMember.birthDate: LocalDate get() = LocalDate.ofEpochDay(birthDateEpochDay)
val FamilyMember.relationType: Relation get() = Relation.fromKey(relation)
val FamilyMember.bloodTypeValue: BloodType get() = BloodType.fromKey(bloodType)
val FamilyMember.firstName: String get() = name.trim().substringBefore(' ')

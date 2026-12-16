package com.hazem.familyhealth.data.records

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.hazem.familyhealth.data.family.FamilyMember

/**
 * A medical category (the 5 built-ins plus any the user creates).
 * Built-ins have a [builtInKey] and get their name from string resources; they can't be deleted.
 */
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val builtInKey: String? = null,
    /** User-chosen name (custom categories only). */
    val name: String? = null,
    /** Key from the icon library (CategoryIcons). */
    val iconKey: String,
    /** ARGB colour for custom categories; null = theme colour of the built-in. */
    val color: Long? = null,
    val sortOrder: Int = 0,
)

val Category.isBuiltIn: Boolean get() = builtInKey != null

enum class FieldType { TEXT, MULTILINE, NUMBER, PHONE, WHATSAPP, DATE, CHOICE, ATTACHMENTS }

/**
 * One input in a category's form. The record date is not a field: it's always first and can't be removed.
 * Built-in fields are hidden rather than deleted, so their data is never lost.
 */
@Entity(
    tableName = "category_fields",
    foreignKeys = [ForeignKey(entity = Category::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("categoryId")],
)
data class CategoryField(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    /** Stable key used in MedicalRecord.values. */
    val key: String,
    val type: FieldType,
    /** Built-in fields: label comes from resources by key; custom fields use this. */
    val label: String? = null,
    val isBuiltIn: Boolean = false,
    val isHidden: Boolean = false,
    val sortOrder: Int = 0,
    /** CHOICE options as "key" list (built-ins resolve labels from resources). */
    val options: List<String> = emptyList(),
    /** PHONE/WHATSAPP: key of the field holding the contact's name (for the directory). */
    val contactNameKey: String? = null,
)

@Entity(
    tableName = "records",
    foreignKeys = [
        ForeignKey(entity = FamilyMember::class, parentColumns = ["id"], childColumns = ["memberId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Category::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.RESTRICT),
    ],
    indices = [Index("memberId"), Index("categoryId"), Index("dateEpochDay"), Index("linkedRecordId")],
)
data class MedicalRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val categoryId: Long,
    val dateEpochDay: Long,
    /** field key -> value (dates as epoch-day strings). */
    val fieldValues: Map<String, String> = emptyMap(),
    val tags: List<String> = emptyList(),
    /** Pharmacy "prescription from a visit" → the visit record. */
    val linkedRecordId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "attachments",
    foreignKeys = [ForeignKey(entity = MedicalRecord::class, parentColumns = ["id"], childColumns = ["recordId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("recordId")],
)
data class Attachment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recordId: Long,
    /** Which attachment field it belongs to. */
    val fieldKey: String,
    /** File inside the app's private attachments folder. */
    val fileName: String,
    val mimeType: String,
    val displayName: String,
    val sizeBytes: Long,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

val Attachment.isImage: Boolean get() = mimeType.startsWith("image/")
val Attachment.isPdf: Boolean get() = mimeType == "application/pdf"

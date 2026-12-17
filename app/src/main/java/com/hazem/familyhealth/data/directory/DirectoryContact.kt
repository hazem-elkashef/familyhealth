package com.hazem.familyhealth.data.directory

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

enum class ContactType(val key: String) {
    DOCTOR("doctor"), PHARMACY("pharmacy"), LAB("lab"), RADIOLOGY("radiology"), HOSPITAL("hospital"), OTHER("other");

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: OTHER
    }
}

/** A contact the user added to the directory by hand (not from a record). */
@Entity(tableName = "directory_contacts")
data class DirectoryContact(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** [ContactType.key] */
    val type: String,
    val specialty: String? = null,
    val phones: List<String> = emptyList(),
    val whatsapps: List<String> = emptyList(),
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface DirectoryDao {
    @Query("SELECT * FROM directory_contacts ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<DirectoryContact>>

    @Query("SELECT * FROM directory_contacts WHERE id = :id")
    suspend fun get(id: Long): DirectoryContact?

    @Insert suspend fun insert(contact: DirectoryContact): Long
    @Update suspend fun update(contact: DirectoryContact)
    @Delete suspend fun delete(contact: DirectoryContact)
}

object Phones {
    /** A phone field can hold several numbers, one per line. */
    fun split(value: String?): List<String> = value.orEmpty().split('\n').map { it.trim() }.filter { it.isNotEmpty() }

    /** Comparable form of a phone number: digits only, Egyptian local and international forms unified. */
    fun key(number: String): String {
        var d = number.filter { it.isDigit() }
        if (d.startsWith("00")) d = d.drop(2)
        if (d.startsWith("20") && d.length == 12) d = "0" + d.drop(2)
        return d
    }

    /**
     * صيغة واحدة نظيفة للرقم قبل الحفظ: أرقام فقط، و+20 أو 0020 أو 20 الدولية تتحول إلى صيغة محلية تبدأ بـ0.
     * لا تُضاف أي مسافات ولا شرطات، ولا يُقصّ أي رقم.
     */
    fun normalize(number: String): String {
        var d = number.trim().filter { it.isDigit() }
        if (d.startsWith("00")) d = d.drop(2)
        if (d.length == 12 && d.startsWith("20")) d = "0" + d.drop(2)
        return d
    }

    /** عرض الرقم كما هو مخزَّن — بلا أي تنسيق أو تجميع. */
    fun display(number: String): String = number.trim()

    /** Egyptian mobile numbers (010/011/012/015) are usually on WhatsApp too. */
    fun looksLikeMobile(number: String): Boolean {
        val k = key(number)
        return k.length == 11 && k.startsWith("01") && k[2] in "0125"
    }
}

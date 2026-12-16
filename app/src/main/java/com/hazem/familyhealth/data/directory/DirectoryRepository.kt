package com.hazem.familyhealth.data.directory

import com.hazem.familyhealth.data.records.Category
import com.hazem.familyhealth.data.records.CategoryField
import com.hazem.familyhealth.data.records.DefaultCategories
import com.hazem.familyhealth.data.records.FieldKeys
import com.hazem.familyhealth.data.records.FieldType
import com.hazem.familyhealth.data.records.RecordRow
import com.hazem.familyhealth.data.records.RecordsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

/** One card in the medical directory. */
data class DirectoryEntry(
    /** Stable id for lists: "m<id>" for manual contacts, "a<phone>" for collected ones. */
    val key: String,
    /** Set when the card is (or includes) a contact the user added by hand. */
    val manual: DirectoryContact?,
    val name: String,
    val type: ContactType,
    val specialty: String?,
    val phones: List<String>,
    val whatsapps: List<String>,
    val memberIds: List<Long>,
    val recordIds: List<Long>,
    val lastDateEpochDay: Long?,
    /** Latest record that mentioned this contact: (categoryId, memberId). */
    val lastSource: Pair<Long, Long>?,
    val notes: String?,
)

/**
 * Builds the directory: every phone / WhatsApp number typed into any record, plus
 * contacts added by hand. Numbers of the same person or place are merged into one card
 * when they share a number, or have the same name and type.
 * It is recomputed automatically whenever records or contacts change.
 */
class DirectoryRepository(
    private val dao: DirectoryDao,
    private val records: RecordsRepository,
) {
    val entries: Flow<List<DirectoryEntry>> = combine(
        records.all(),
        records.categories,
        records.allFields,
        dao.observeAll(),
    ) { rows, categories, fields, manual ->
        build(rows, categories.associateBy { it.id }, fields.groupBy { it.categoryId }, manual)
    }.flowOn(Dispatchers.Default)

    suspend fun get(id: Long) = dao.get(id)
    suspend fun save(contact: DirectoryContact): Long =
        if (contact.id == 0L) dao.insert(contact) else { dao.update(contact); contact.id }
    suspend fun delete(contact: DirectoryContact) = dao.delete(contact)

    /** A number as it was found in one record. */
    private data class Sighting(
        val name: String,
        val type: ContactType,
        val specialty: String?,
        val number: String,
        val isWhatsApp: Boolean,
        val row: RecordRow,
    )

    private fun build(
        rows: List<RecordRow>,
        categories: Map<Long, Category>,
        fields: Map<Long, List<CategoryField>>,
        manual: List<DirectoryContact>,
    ): List<DirectoryEntry> {
        val sightings = rows.flatMap { row -> sightingsOf(row, categories[row.categoryId], fields[row.categoryId].orEmpty()) }

        // ---- group with a small union-find: same number, or same name + type ----
        val parent = IntArray(sightings.size + manual.size) { it }
        fun find(i: Int): Int { var x = i; while (parent[x] != x) { parent[x] = parent[parent[x]]; x = parent[x] }; return x }
        fun union(a: Int, b: Int) { val ra = find(a); val rb = find(b); if (ra != rb) parent[maxOf(ra, rb)] = minOf(ra, rb) }

        val byPhone = HashMap<String, Int>()
        val byName = HashMap<String, Int>()
        fun link(index: Int, numbers: List<String>, name: String, type: ContactType) {
            numbers.map(Phones::key).filter { it.length >= 5 }.forEach { k -> byPhone[k]?.let { union(it, index) } ?: byPhone.put(k, index) }
            val nk = normalizeName(name)
            if (nk.isNotEmpty()) { val key = "${type.key}|$nk"; byName[key]?.let { union(it, index) } ?: byName.put(key, index) }
        }
        // Manual contacts first, so they become the root (their name wins)
        manual.forEachIndexed { i, c -> link(i, c.phones + c.whatsapps, c.name, ContactType.fromKey(c.type)) }
        sightings.forEachIndexed { i, s -> link(manual.size + i, listOf(s.number), s.name, s.type) }

        val groups = (0 until parent.size).groupBy { find(it) }
        return groups.values.map { members ->
            val contacts = members.filter { it < manual.size }.map { manual[it] }
            val seen = members.filter { it >= manual.size }.map { sightings[it - manual.size] }.sortedByDescending { it.row.dateEpochDay }
            val main = contacts.firstOrNull()
            val latest = seen.firstOrNull()

            val whatsapps = (main?.whatsapps.orEmpty() + seen.filter { it.isWhatsApp }.map { it.number }).distinctBy(Phones::key)
            val phones = (main?.phones.orEmpty() + seen.filter { !it.isWhatsApp }.map { it.number }).distinctBy(Phones::key)
            DirectoryEntry(
                key = main?.let { "m${it.id}" } ?: "a${Phones.key((phones + whatsapps).firstOrNull().orEmpty())}${latest?.row?.id}",
                manual = main,
                name = main?.name ?: latest?.name.orEmpty(),
                type = main?.let { ContactType.fromKey(it.type) } ?: latest?.type ?: ContactType.OTHER,
                specialty = main?.specialty?.takeIf { it.isNotBlank() } ?: seen.firstNotNullOfOrNull { it.specialty },
                phones = phones,
                whatsapps = whatsapps,
                memberIds = seen.map { it.row.memberId }.distinct(),
                recordIds = seen.map { it.row.id }.distinct(),
                lastDateEpochDay = latest?.row?.dateEpochDay,
                lastSource = latest?.let { it.row.categoryId to it.row.memberId },
                notes = main?.notes,
            )
        }.filter { it.phones.isNotEmpty() || it.whatsapps.isNotEmpty() || it.manual != null }
            .sortedWith(compareByDescending<DirectoryEntry> { it.lastDateEpochDay ?: Long.MIN_VALUE }.thenBy { it.name })
    }

    private fun sightingsOf(row: RecordRow, category: Category?, fields: List<CategoryField>): List<Sighting> {
        val type = typeOf(category)
        return fields.filter { it.type == FieldType.PHONE || it.type == FieldType.WHATSAPP }.flatMap { f ->
            Phones.split(row.fieldValues[f.key]).filter { n -> n.any(Char::isDigit) }.map { f to it }
        }.mapNotNull { (f, number) ->
            val name = f.contactNameKey?.let { row.fieldValues[it]?.trim() }?.takeIf { it.isNotEmpty() }
                ?: return@mapNotNull Sighting("", type, null, number, f.type == FieldType.WHATSAPP, row)
            val specialty = row.fieldValues[FieldKeys.SPECIALTY]?.trim()?.takeIf { it.isNotEmpty() }
                ?: row.fieldValues[FieldKeys.VISIT_TYPE]?.trim()?.takeIf { it.isNotEmpty() && category?.builtInKey == DefaultCategories.VISIT }
            Sighting(name, type, specialty, number, f.type == FieldType.WHATSAPP, row)
        }
    }

    private fun typeOf(category: Category?): ContactType = when (category?.builtInKey) {
        DefaultCategories.VISIT -> ContactType.DOCTOR
        DefaultCategories.PHARMACY -> ContactType.PHARMACY
        DefaultCategories.LABS -> ContactType.LAB
        DefaultCategories.RADIOLOGY -> ContactType.RADIOLOGY
        DefaultCategories.SURGERY -> ContactType.HOSPITAL
        else -> ContactType.OTHER
    }

    /** "د. أحمد خليل" and "دكتور  أحمد خليل" become the same key. */
    private fun normalizeName(name: String): String = name.lowercase()
        .replace(Regex("^(د\\.|د |دكتور|دكتورة|dr\\.?|doctor)\\s*"), "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ة', 'ه').replace('ى', 'ي')
        .replace(Regex("\\s+"), " ")
        .trim()
}

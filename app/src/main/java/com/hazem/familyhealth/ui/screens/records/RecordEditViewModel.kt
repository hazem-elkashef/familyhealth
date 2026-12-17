package com.hazem.familyhealth.ui.screens.records

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.data.family.FamilyRepository
import com.hazem.familyhealth.data.files.AttachmentStorage
import com.hazem.familyhealth.data.records.Attachment
import com.hazem.familyhealth.data.records.Category
import com.hazem.familyhealth.data.records.CategoryField
import com.hazem.familyhealth.data.records.DefaultCategories
import com.hazem.familyhealth.data.records.FieldKeys
import com.hazem.familyhealth.data.records.FieldType
import com.hazem.familyhealth.data.directory.Phones
import com.hazem.familyhealth.data.records.MedicalRecord
import com.hazem.familyhealth.data.records.RecordRow
import com.hazem.familyhealth.data.records.RecordsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** An attachment shown in the form: either already saved, or just imported. */
data class FormAttachment(
    val uid: String,
    val fieldKey: String,
    val fileName: String,
    val mimeType: String,
    val displayName: String,
    val sizeBytes: Long,
    val existing: Attachment? = null,
)

class RecordEditViewModel(
    private val records: RecordsRepository,
    private val family: FamilyRepository,
    private val storage: AttachmentStorage,
    private val recordId: Long,
    initialMemberId: Long,
    initialCategoryId: Long,
) : ViewModel() {

    val isEditing = recordId != 0L

    var loading by mutableStateOf(true)
        private set
    var saving by mutableStateOf(false)
        private set
    var importing by mutableIntStateOf(0)
        private set
    var importError by mutableStateOf(false)

    /** رسالة تحقق واحدة تظهر فوق زر الحفظ، وتُمسح أول ما المستخدم يصلح الحقل. */
    var formError by mutableStateOf<String?>(null)

    var category by mutableStateOf<Category?>(null)
        private set
    var fields by mutableStateOf<List<CategoryField>>(emptyList())
        private set
    var member by mutableStateOf<FamilyMember?>(null)
        private set

    var date by mutableStateOf(LocalDate.now())
    val values = mutableStateMapOf<String, String>()
    val tags = mutableStateListOf<String>()
    var linkedRecordId by mutableStateOf<Long?>(null)
    val attachments = mutableStateListOf<FormAttachment>()

    /** Visits of this member, offered when a pharmacy record comes from a visit's prescription. */
    var visitOptions by mutableStateOf<List<RecordRow>>(emptyList())
        private set

    val allTags = records.allTags.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var original: MedicalRecord? = null
    private val removedExisting = mutableListOf<Attachment>()
    private var saved = false

    val isPharmacy get() = category?.builtInKey == DefaultCategories.PHARMACY

    init {
        viewModelScope.launch {
            var memberId = initialMemberId
            var categoryId = initialCategoryId
            if (isEditing) {
                records.getRecord(recordId)?.let { r ->
                    original = r
                    memberId = r.memberId
                    categoryId = r.categoryId
                    date = LocalDate.ofEpochDay(r.dateEpochDay)
                    values.putAll(r.fieldValues)
                    tags.addAll(r.tags)
                    linkedRecordId = r.linkedRecordId
                    records.getAttachments(r.id).forEach { a ->
                        attachments += FormAttachment(
                            uid = "db-${a.id}", fieldKey = a.fieldKey, fileName = a.fileName,
                            mimeType = a.mimeType, displayName = a.displayName, sizeBytes = a.sizeBytes, existing = a,
                        )
                    }
                }
            }
            category = records.getCategory(categoryId)
            fields = records.getFields(categoryId).filter { !it.isHidden }
            member = family.get(memberId)
            if (category?.builtInKey == DefaultCategories.PHARMACY) {
                records.builtIn(DefaultCategories.VISIT)?.let { visit ->
                    visitOptions = records.recordsOf(memberId, visit.id)
                }
                if (!isEditing) values[FieldKeys.RX_SOURCE] = FieldKeys.RX_FROM_VISIT
            }
            loading = false
        }
    }

    fun newCameraUri(): Uri = storage.newCameraUri()

    fun import(fieldKey: String, uris: List<Uri>) {
        if (uris.isEmpty()) return
        importError = false
        uris.forEach { uri ->
            importing++
            viewModelScope.launch {
                runCatching { storage.import(uri) }
                    .onSuccess { f ->
                        attachments += FormAttachment(
                            uid = UUID.randomUUID().toString(), fieldKey = fieldKey, fileName = f.fileName,
                            mimeType = f.mimeType, displayName = f.displayName, sizeBytes = f.sizeBytes,
                        )
                    }
                    .onFailure { importError = true }
                importing--
            }
        }
    }

    /** Called after the user confirmed the delete. */
    fun removeAttachment(item: FormAttachment) {
        attachments.remove(item)
        if (item.existing != null) removedExisting += item.existing else storage.delete(item.fileName)
    }

    fun addTag(text: String) {
        val tag = text.trim().removePrefix("#").trim()
        if (tag.isNotEmpty() && tags.none { it.equals(tag, ignoreCase = true) }) tags += tag
    }

    /**
     * «مكان الكشف»: الاسم والرقم لازم يروحوا مع بعض.
     * - اسم دكتور من غير رقم (أو العكس) خطأ.
     * - اسم مستشفى من غير رقم (أو العكس) خطأ.
     * - ولازم مكان واحد كامل على الأقل: دكتور باسمه ورقمه، أو مستشفى باسمها ورقمها.
     * بيرجع مفتاح رسالة (مش نص جاهز) عشان الشاشة تترجمه.
     */
    private fun validateVisitPlace(): String? {
        val cat = category ?: return null
        if (cat.builtInKey != DefaultCategories.VISIT) return null
        fun v(k: String) = values[k]?.trim().orEmpty()
        val docName = v(FieldKeys.DOCTOR_NAME); val docPhone = Phones.split(v(FieldKeys.DOCTOR_PHONE)).joinToString("")
        val hosName = v(FieldKeys.HOSPITAL); val hosPhone = Phones.split(v(FieldKeys.HOSPITAL_PHONE)).joinToString("")
        if (docName.isNotEmpty() && docPhone.isEmpty()) return "visit_need_doctor_phone"
        if (docPhone.isNotEmpty() && docName.isEmpty()) return "visit_need_doctor_name"
        if (hosName.isNotEmpty() && hosPhone.isEmpty()) return "visit_need_hospital_phone"
        if (hosPhone.isNotEmpty() && hosName.isEmpty()) return "visit_need_hospital_name"
        if (docName.isEmpty() && hosName.isEmpty()) return "visit_need_place"
        return null
    }

    fun save(onSaved: (Long) -> Unit) {
        val cat = category ?: return
        val m = member ?: return
        if (saving || importing > 0) return
        val problem = validateVisitPlace()
        if (problem != null) { formError = problem; return }
        formError = null
        saving = true
        viewModelScope.launch {
            val phoneKeys = fields.filter { it.type == FieldType.PHONE || it.type == FieldType.WHATSAPP }.map { it.key }.toSet()
            val cleanValues = values
                .mapValues { (k, v) -> if (k in phoneKeys) Phones.split(v).map { Phones.normalize(it) }.filter { it.isNotEmpty() }.joinToString("\n") else v.trim() }
                .filterValues { it.isNotEmpty() }
            val fromVisit = cleanValues[FieldKeys.RX_SOURCE] == FieldKeys.RX_FROM_VISIT
            val base = original ?: MedicalRecord(memberId = m.id, categoryId = cat.id, dateEpochDay = date.toEpochDay())
            val record = base.copy(
                dateEpochDay = date.toEpochDay(),
                fieldValues = cleanValues,
                tags = tags.toList(),
                linkedRecordId = if (isPharmacy && fromVisit) linkedRecordId else null,
            )
            val added = attachments.filter { it.existing == null }.mapIndexed { i, a ->
                Attachment(
                    recordId = 0, fieldKey = a.fieldKey, fileName = a.fileName, mimeType = a.mimeType,
                    displayName = a.displayName, sizeBytes = a.sizeBytes, sortOrder = 1000 + i,
                )
            }
            val id = records.saveRecord(record, added, removedExisting.toList())
            saved = true
            saving = false
            onSaved(id)
        }
    }

    override fun onCleared() {
        // Leaving without saving: drop files imported in this session
        if (!saved) attachments.filter { it.existing == null }.forEach { storage.delete(it.fileName) }
    }
}

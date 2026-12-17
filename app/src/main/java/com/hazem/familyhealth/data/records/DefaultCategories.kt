package com.hazem.familyhealth.data.records

import com.hazem.familyhealth.data.records.FieldType.ATTACHMENTS
import com.hazem.familyhealth.data.records.FieldType.CHOICE
import com.hazem.familyhealth.data.records.FieldType.MULTILINE
import com.hazem.familyhealth.data.records.FieldType.PHONE
import com.hazem.familyhealth.data.records.FieldType.TEXT
import com.hazem.familyhealth.data.records.FieldType.WHATSAPP

/** Field keys that other code relies on. */
object FieldKeys {
    const val VISIT_TYPE = "visit_type"
    const val DOCTOR_NAME = "doctor_name"
    const val DIAGNOSIS = "diagnosis"
    const val VISIT_REASON = "visit_reason"
    const val DOCTOR_PHONE = "doctor_phone"
    const val SPECIALTY = "specialty"
    const val NOTES = "notes"

    const val RX_SOURCE = "rx_source"
    const val RX_FROM_VISIT = "from_visit"
    const val RX_OTC = "otc"
    const val PHARMACY_NAME = "pharmacy_name"
    const val PHARMACY_PHONE = "pharmacy_phone"
    const val PHARMACY_WHATSAPP = "pharmacy_whatsapp"

    const val LAB_NAME = "lab_name"
    const val LAB_PHONE = "lab_phone"

    const val SCAN_TYPE = "scan_type"
    const val CENTER_NAME = "center_name"
    const val CENTER_PHONE = "center_phone"

    const val SURGERY_TYPE = "surgery_type"
    const val HOSPITAL = "hospital"
    const val HOSPITAL_PHONE = "hospital_phone"

    const val TITLE = "title"
    const val PHONE = "phone"
    const val ATTACHMENTS = "attachments"
}

data class FieldSpec(
    val key: String,
    val type: FieldType,
    val options: List<String> = emptyList(),
    val contactNameKey: String? = null,
)

/** Built-in categories and their fields, in the order the user specified. */
object DefaultCategories {
    const val VISIT = "visit"
    const val PHARMACY = "pharmacy"
    const val LABS = "labs"
    const val RADIOLOGY = "radiology"
    const val SURGERY = "surgery"

    private val K = FieldKeys

    val fields: Map<String, List<FieldSpec>> = linkedMapOf(
        VISIT to listOf(
            FieldSpec(K.VISIT_TYPE, TEXT),
            FieldSpec(K.DOCTOR_NAME, TEXT),
            FieldSpec(K.DOCTOR_PHONE, PHONE, contactNameKey = K.DOCTOR_NAME),
            FieldSpec(K.HOSPITAL, TEXT),
            FieldSpec(K.HOSPITAL_PHONE, PHONE, contactNameKey = K.HOSPITAL),
            FieldSpec(K.DIAGNOSIS, MULTILINE),
            FieldSpec(K.VISIT_REASON, MULTILINE),
            FieldSpec(K.NOTES, MULTILINE),
            FieldSpec("prescription", ATTACHMENTS),
        ),
        PHARMACY to listOf(
            FieldSpec(K.RX_SOURCE, CHOICE, options = listOf(K.RX_FROM_VISIT, K.RX_OTC)),
            FieldSpec(K.PHARMACY_NAME, TEXT),
            FieldSpec(K.PHARMACY_PHONE, PHONE, contactNameKey = K.PHARMACY_NAME),
            FieldSpec(K.PHARMACY_WHATSAPP, WHATSAPP, contactNameKey = K.PHARMACY_NAME),
            FieldSpec(K.NOTES, MULTILINE),
            FieldSpec("prescription_image", ATTACHMENTS),
            FieldSpec("invoice_image", ATTACHMENTS),
        ),
        LABS to listOf(
            FieldSpec(K.DOCTOR_NAME, TEXT),
            FieldSpec(K.SPECIALTY, TEXT),
            FieldSpec(K.LAB_NAME, TEXT),
            FieldSpec(K.LAB_PHONE, PHONE, contactNameKey = K.LAB_NAME),
            FieldSpec(K.NOTES, MULTILINE),
            FieldSpec("lab_request", ATTACHMENTS),
            FieldSpec("lab_result", ATTACHMENTS),
        ),
        RADIOLOGY to listOf(
            FieldSpec(K.SCAN_TYPE, TEXT),
            FieldSpec(K.DOCTOR_NAME, TEXT),
            FieldSpec(K.SPECIALTY, TEXT),
            FieldSpec(K.CENTER_NAME, TEXT),
            FieldSpec(K.CENTER_PHONE, PHONE, contactNameKey = K.CENTER_NAME),
            FieldSpec(K.NOTES, MULTILINE),
            FieldSpec("scan_images", ATTACHMENTS),
            FieldSpec("scan_report", ATTACHMENTS),
        ),
        SURGERY to listOf(
            FieldSpec(K.SURGERY_TYPE, TEXT),
            FieldSpec(K.DOCTOR_NAME, TEXT),
            FieldSpec(K.SPECIALTY, TEXT),
            FieldSpec(K.HOSPITAL, TEXT),
            FieldSpec(K.HOSPITAL_PHONE, PHONE, contactNameKey = K.HOSPITAL),
            FieldSpec(K.NOTES, MULTILINE),
            FieldSpec("hospital_report", ATTACHMENTS),
        ),
    )

    val icons = mapOf(VISIT to "visit", PHARMACY to "pharmacy", LABS to "labs", RADIOLOGY to "radiology", SURGERY to "surgery")

    /** Starting fields for a category the user creates; they can edit them afterwards. */
    val customDefaults = listOf(
        FieldSpec(K.TITLE, TEXT),
        FieldSpec(K.DOCTOR_NAME, TEXT),
        FieldSpec(K.PHONE, PHONE, contactNameKey = K.DOCTOR_NAME),
        FieldSpec(K.NOTES, MULTILINE),
        FieldSpec(K.ATTACHMENTS, ATTACHMENTS),
    )

    /** Which fields make up a record's one-line title in lists. */
    val titleKeys: Map<String, List<String>> = mapOf(
        VISIT to listOf(K.VISIT_TYPE, K.DOCTOR_NAME),
        PHARMACY to listOf(K.PHARMACY_NAME),
        LABS to listOf(K.LAB_NAME, K.DOCTOR_NAME),
        RADIOLOGY to listOf(K.SCAN_TYPE, K.CENTER_NAME),
        SURGERY to listOf(K.SURGERY_TYPE, K.HOSPITAL),
    )
}

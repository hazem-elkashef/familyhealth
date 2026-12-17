package com.hazem.familyhealth.ui.util

import android.content.Context
import android.provider.ContactsContract

/** جهة اتصال واحدة من دفتر الهاتف: الاسم وأول رقم. */
data class PhoneContact(val name: String, val phone: String)

/**
 * قراءة دفتر الهاتف — تُستدعى فقط بعد ما المستخدم يمنح إذن جهات الاتصال بنفسه.
 * ترجع كل جهة لها اسم ورقم، مرتبة بالاسم، بدون تكرار.
 */
object ContactsLoader {

    fun load(context: Context): List<PhoneContact> = runCatching {
        val out = LinkedHashMap<String, PhoneContact>()
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
            ),
            null, null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC",
        )?.use { c ->
            val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (c.moveToNext()) {
                val name = if (nameIdx < 0 || c.isNull(nameIdx)) "" else c.getString(nameIdx)?.trim().orEmpty()
                val phone = if (numIdx < 0 || c.isNull(numIdx)) "" else c.getString(numIdx)?.trim().orEmpty()
                if (name.isEmpty() || phone.isEmpty()) continue
                val key = name + "|" + phone.filter { it.isDigit() }
                if (!out.containsKey(key)) out[key] = PhoneContact(name, phone)
            }
        }
        out.values.toList()
    }.getOrElse { emptyList() }
}

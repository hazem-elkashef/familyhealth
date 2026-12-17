package com.hazem.familyhealth.ui.util

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

/**
 * قراءة الاسم وأول رقم من جهة الاتصال التي اختارها المستخدم من منتقي النظام.
 *
 * منتقي النظام يمنح التطبيق الوصول إلى الجهة المختارة فقط، فلا حاجة إلى إذن
 * READ_CONTACTS ولا إلى طلب أي إذن من المستخدم.
 */
object ContactPickerReader {

    fun read(context: Context, uri: Uri): Pair<String?, String?> {
        val resolver = context.contentResolver
        var name: String? = null
        var phone: String? = null
        resolver.query(
            uri,
            arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME),
            null, null, null,
        )?.use { c ->
            if (c.moveToFirst()) {
                name = c.getString(1)?.trim()
                val id = c.getString(0)
                resolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID + "=?",
                    arrayOf(id),
                    ContactsContract.CommonDataKinds.Phone.IS_PRIMARY + " DESC",
                )?.use { p ->
                    if (p.moveToFirst()) phone = p.getString(0)?.trim()
                }
            }
        }
        return name?.takeIf { it.isNotEmpty() } to phone?.takeIf { it.isNotEmpty() }
    }
}

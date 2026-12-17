package com.hazem.familyhealth.ui.util

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

/**
 * قراءة الاسم وأول رقم من جهة الاتصال التي اختارها المستخدم من منتقي النظام.
 *
 * منتقي النظام يمنح التطبيق حق القراءة للجهة المختارة وحدها (بدون إذن READ_CONTACTS)،
 * لذلك تُقرأ الأرقام من فرع Entity الملحق بالـ URI نفسه — وليس من جدول الهاتف كله.
 * أي فشل في القراءة يرجع (null, null) ولا يرفع استثناءً حتى لا يُغلق التطبيق.
 */
object ContactPickerReader {

    fun read(context: Context, uri: Uri): Pair<String?, String?> = runCatching {
        val resolver = context.contentResolver

        var name: String? = null
        runCatching {
            resolver.query(uri, arrayOf(ContactsContract.Contacts.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) name = c.getString(0)?.trim()
            }
        }

        var phone: String? = null
        runCatching {
            val entity = Uri.withAppendedPath(uri, ContactsContract.Contacts.Entity.CONTENT_DIRECTORY)
            resolver.query(
                entity,
                arrayOf(ContactsContract.Contacts.Entity.MIMETYPE, ContactsContract.Contacts.Entity.DATA1),
                null, null, null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val mime = if (c.isNull(0)) null else c.getString(0)
                    val data = if (c.isNull(1)) null else c.getString(1)?.trim()
                    if (mime == ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE && !data.isNullOrEmpty()) {
                        phone = data
                        break
                    }
                }
            }
        }

        name?.takeIf { it.isNotBlank() } to phone?.takeIf { it.isNotBlank() }
    }.getOrElse { null to null }
}

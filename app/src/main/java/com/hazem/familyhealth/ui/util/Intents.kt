package com.hazem.familyhealth.ui.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract

object Intents {

    fun dial(context: Context, number: String) {
        launch(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + number.filter { it.isDigit() || it == '+' })))
    }

    /** Opens a WhatsApp chat. Local Egyptian numbers (01xxxxxxxxx) get the +20 country code. */
    fun whatsApp(context: Context, number: String) {
        launch(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + internationalDigits(number))))
    }

    fun internationalDigits(number: String): String {
        var digits = number.filter { it.isDigit() }
        if (digits.startsWith("00")) digits = digits.drop(2)
        else if (digits.startsWith("0")) digits = "20" + digits.drop(1)
        return digits
    }

    /** Shares text and any number of files through the system share sheet (WhatsApp, e-mail, Drive…). */
    fun share(context: Context, title: String, text: String?, uris: List<Uri>, mimeType: String = "*/*") {
        val intent = when {
            uris.isEmpty() -> Intent(Intent.ACTION_SEND).apply { type = "text/plain" }
            uris.size == 1 -> Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uris.first())
            }
            else -> Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mimeType
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            }
        }.apply {
            if (!text.isNullOrBlank()) putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, title)
            if (uris.isNotEmpty()) {
                clipData = ClipData.newRawUri(title, uris.first()).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        launch(context, Intent.createChooser(intent, title))
    }

    /** Opens the phone's Contacts app with a new contact pre-filled (no permission needed). */
    fun saveToPhoneContacts(context: Context, name: String, numbers: List<String>, notes: String?) {
        val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.NAME, name)
            numbers.getOrNull(0)?.let { putExtra(ContactsContract.Intents.Insert.PHONE, it) }
            numbers.getOrNull(1)?.let { putExtra(ContactsContract.Intents.Insert.SECONDARY_PHONE, it) }
            numbers.getOrNull(2)?.let { putExtra(ContactsContract.Intents.Insert.TERTIARY_PHONE, it) }
            if (!notes.isNullOrBlank()) putExtra(ContactsContract.Intents.Insert.NOTES, notes)
        }
        launch(context, intent)
    }

    private fun launch(context: Context, intent: Intent) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
        }
    }
}

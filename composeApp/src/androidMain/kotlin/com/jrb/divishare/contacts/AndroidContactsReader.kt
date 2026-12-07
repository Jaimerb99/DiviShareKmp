package com.jrb.divishare.contacts

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Phone
import com.jrb.divishare.domain.model.DeviceContact
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.ContactsReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidContactsReader(private val context: Context) : ContactsReader {

    override suspend fun readContacts(): DiviResult<List<DeviceContact>> = withContext(Dispatchers.IO) {
        try {
            val names = mutableMapOf<Long, String>()
            val phones = mutableMapOf<Long, MutableList<String>>()
            val emails = mutableMapOf<Long, MutableList<String>>()

            query(Phone.CONTENT_URI, Phone.CONTACT_ID, Phone.DISPLAY_NAME, Phone.NUMBER) { id, name, value ->
                names[id] = name
                phones.getOrPut(id) { mutableListOf() } += value
            }
            query(Email.CONTENT_URI, Email.CONTACT_ID, Email.DISPLAY_NAME, Email.ADDRESS) { id, name, value ->
                names.putIfAbsent(id, name)
                emails.getOrPut(id) { mutableListOf() } += value
            }

            DiviResult.Success(
                names.map { (id, name) ->
                    DeviceContact(name = name, phones = phones[id].orEmpty(), emails = emails[id].orEmpty())
                }
            )
        } catch (e: SecurityException) {
            // The permission was taken back while reading
            DiviResult.Error(DiviError.Unknown)
        }
    }

    private fun query(
        uri: Uri,
        idColumn: String,
        nameColumn: String,
        valueColumn: String,
        onRow: (id: Long, name: String, value: String) -> Unit
    ) {
        context.contentResolver.query(uri, arrayOf(idColumn, nameColumn, valueColumn), null, null, null)?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(idColumn)
            val nameIndex = cursor.getColumnIndexOrThrow(nameColumn)
            val valueIndex = cursor.getColumnIndexOrThrow(valueColumn)
            while (cursor.moveToNext()) {
                val value = cursor.getStringOrNull(valueIndex) ?: continue
                onRow(cursor.getLong(idIndex), cursor.getStringOrNull(nameIndex).orEmpty(), value)
            }
        }
    }

    private fun Cursor.getStringOrNull(index: Int): String? = if (isNull(index)) null else getString(index)
}

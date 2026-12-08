package com.jrb.divishare.contacts

import com.jrb.divishare.domain.model.DeviceContact
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.ContactsReader
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.Contacts.CNContactEmailAddressesKey
import platform.Contacts.CNContactFamilyNameKey
import platform.Contacts.CNContactFetchRequest
import platform.Contacts.CNContactGivenNameKey
import platform.Contacts.CNContactPhoneNumbersKey
import platform.Contacts.CNContactStore
import platform.Contacts.CNLabeledValue
import platform.Contacts.CNPhoneNumber
import platform.Foundation.NSError
import kotlinx.cinterop.ObjCObjectVar

@OptIn(ExperimentalForeignApi::class)
class IosContactsReader : ContactsReader {

    override suspend fun readContacts(): DiviResult<List<DeviceContact>> = withContext(Dispatchers.Default) {
        val keys = listOf(CNContactGivenNameKey, CNContactFamilyNameKey, CNContactPhoneNumbersKey, CNContactEmailAddressesKey)
        val request = CNContactFetchRequest(keysToFetch = keys)
        val contacts = mutableListOf<DeviceContact>()

        val completed = memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            CNContactStore().enumerateContactsWithFetchRequest(request, error.ptr) { contact, _ ->
                contact ?: return@enumerateContactsWithFetchRequest
                val phones = contact.phoneNumbers
                    .mapNotNull { ((it as? CNLabeledValue)?.value as? CNPhoneNumber)?.stringValue }
                val emails = contact.emailAddresses
                    .mapNotNull { (it as? CNLabeledValue)?.value as? String }
                val name = listOf(contact.givenName, contact.familyName).filter { it.isNotBlank() }.joinToString(" ")
                contacts += DeviceContact(name = name, phones = phones, emails = emails)
            }
        }

        if (completed) DiviResult.Success(contacts) else DiviResult.Error(DiviError.Unknown)
    }
}

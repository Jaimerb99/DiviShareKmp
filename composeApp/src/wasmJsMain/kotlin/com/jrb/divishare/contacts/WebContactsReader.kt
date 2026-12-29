package com.jrb.divishare.contacts

import com.jrb.divishare.domain.model.DeviceContact
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.ContactsReader

// A page cannot read the address book: people are added by name, by email or with a code
class WebContactsReader : ContactsReader {
    override suspend fun readContacts(): DiviResult<List<DeviceContact>> = DiviResult.Error(DiviError.NotSupported)
}

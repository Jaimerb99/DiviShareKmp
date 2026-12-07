package com.jrb.divishare.contacts

import com.jrb.divishare.domain.model.DeviceContact
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.ContactsReader

class DesktopContactsReader : ContactsReader {
    override suspend fun readContacts(): DiviResult<List<DeviceContact>> = DiviResult.Error(DiviError.NotSupported)
}

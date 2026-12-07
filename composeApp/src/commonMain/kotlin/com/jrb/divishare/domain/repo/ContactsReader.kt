package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.DeviceContact
import com.jrb.divishare.domain.model.DiviResult

/** Reads the address book of the device. Each platform provides its own; the permission must already be granted. */
interface ContactsReader {
    suspend fun readContacts(): DiviResult<List<DeviceContact>>
}

package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.ContactMatch
import com.jrb.divishare.domain.model.ContactSearch
import com.jrb.divishare.domain.model.DiviResult

interface ContactsRepository {

    /** Looks in the device contacts for people who already use the app. */
    suspend fun findRegisteredContacts(): DiviResult<ContactSearch>

    /** The account that uses [email], or null when there is none. */
    suspend fun findAccountByEmail(email: String): DiviResult<ContactMatch?>
}

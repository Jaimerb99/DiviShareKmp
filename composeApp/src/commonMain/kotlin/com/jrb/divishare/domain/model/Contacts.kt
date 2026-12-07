package com.jrb.divishare.domain.model

/** A person of the device's address book, with the raw phones and emails as saved there. */
data class DeviceContact(
    val name: String,
    val phones: List<String>,
    val emails: List<String>
)

/** A contact of the device that owns a DiviShare account. */
data class ContactMatch(
    val userId: String,
    // Name of the account, which is the one used when the person joins a group
    val accountName: String,
    // How the person is saved in the address book
    val contactName: String,
    val avatarUrl: String?
)

data class ContactSearch(
    val matches: List<ContactMatch>,
    // Some phones were saved without country code and the user's own country is unknown
    val skippedLocalNumbers: Boolean
)

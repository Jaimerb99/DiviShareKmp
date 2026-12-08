package com.jrb.divishare.presentation.common

import com.jrb.divishare.domain.model.ContactMatch
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.ContactsRepository
import com.jrb.divishare.presentation.screens.newproject.ContactsStatus
import com.jrb.divishare.presentation.screens.newproject.SelectableContact

/** Where the search of an account by email stands, as the sheet that adds a person shows it. */
sealed interface EmailSearch {
    data object Idle : EmailSearch
    data object Searching : EmailSearch
    data class Found(val match: ContactMatch) : EmailSearch
    data object NotFound : EmailSearch
    data class Failed(val message: UiText) : EmailSearch
}

/** Never answers [EmailSearch.Idle] or [EmailSearch.Searching]: those are states of the screen while it waits. */
suspend fun ContactsRepository.searchByEmail(email: String): EmailSearch =
    when (val result = findAccountByEmail(email.trim())) {
        is DiviResult.Success -> result.data?.let { EmailSearch.Found(it) } ?: EmailSearch.NotFound
        is DiviResult.Error -> EmailSearch.Failed(result.error.toUiText())
    }

data class ContactsLookup(
    val status: ContactsStatus,
    val contacts: List<SelectableContact> = emptyList(),
    val error: UiText? = null,
    val skippedLocalNumbers: Boolean = false
)

/** The contacts of the device that use the app; the ones in [selectedUserIds] come marked as selected. */
suspend fun ContactsRepository.lookUpContacts(selectedUserIds: Set<String>): ContactsLookup =
    when (val result = findRegisteredContacts()) {
        is DiviResult.Success -> ContactsLookup(
            status = ContactsStatus.LOADED,
            contacts = result.data.matches.map { SelectableContact(it, it.userId in selectedUserIds) },
            skippedLocalNumbers = result.data.skippedLocalNumbers
        )
        is DiviResult.Error ->
            if (result.error == DiviError.NotSupported) {
                ContactsLookup(ContactsStatus.UNAVAILABLE)
            } else {
                ContactsLookup(ContactsStatus.FAILED, error = result.error.toUiText())
            }
    }

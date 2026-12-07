package com.jrb.divishare.data.repo

import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.remote.datasource.AuthRemoteDataSource
import com.jrb.divishare.data.remote.dto.MatchContactsRequestDto
import com.jrb.divishare.data.remote.safeApiCall
import com.jrb.divishare.domain.model.ContactMatch
import com.jrb.divishare.domain.model.ContactSearch
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.map
import com.jrb.divishare.domain.repo.ContactsReader
import com.jrb.divishare.domain.repo.ContactsRepository
import com.jrb.divishare.domain.repo.UserRepository
import com.jrb.divishare.utils.dialCodeOf
import com.jrb.divishare.utils.emailKeyOf
import com.jrb.divishare.utils.hasNoCountryCode
import com.jrb.divishare.utils.phoneKeyOf
import kotlinx.coroutines.flow.first

// The server accepts at most this many keys per request
private const val MAX_KEYS_PER_REQUEST = 500

class ContactsRepositoryImpl(
    private val reader: ContactsReader,
    private val remote: AuthRemoteDataSource,
    private val userRepository: UserRepository,
    private val session: SessionLocalDataSource
) : ContactsRepository {

    override suspend fun findRegisteredContacts(): DiviResult<ContactSearch> =
        session.activatedOnly { searchContacts() }

    override suspend fun findAccountByEmail(email: String): DiviResult<ContactMatch?> = session.activatedOnly {
        val key = emailKeyOf(email) ?: return@activatedOnly DiviResult.Success(null)
        safeApiCall { remote.matchContacts(MatchContactsRequestDto(listOf(key))) }.map { response ->
            response.matches.firstOrNull()?.let { ContactMatch(it.userId, it.name, it.name, it.avatarUrl) }
        }
    }

    private suspend fun searchContacts(): DiviResult<ContactSearch> {
        val contacts = when (val result = reader.readContacts()) {
            is DiviResult.Success -> result.data
            is DiviResult.Error -> return result
        }

        // Numbers saved without country code are completed with the one of the user's own phone
        val ownPhone = userRepository.observeProfile().first()?.phone
        val defaultDialCode = ownPhone?.let { dialCodeOf(it) }

        val contactNameByKey = mutableMapOf<String, String>()
        var skippedLocalNumbers = false
        contacts.forEach { contact ->
            contact.phones.forEach { phone ->
                val key = phoneKeyOf(phone, defaultDialCode)
                if (key != null) contactNameByKey.putIfAbsent(key, contact.name)
                else if (hasNoCountryCode(phone)) skippedLocalNumbers = true
            }
            contact.emails.mapNotNull { emailKeyOf(it) }.forEach { contactNameByKey.putIfAbsent(it, contact.name) }
        }

        val matches = mutableListOf<ContactMatch>()
        for (chunk in contactNameByKey.keys.chunked(MAX_KEYS_PER_REQUEST)) {
            val response = safeApiCall { remote.matchContacts(MatchContactsRequestDto(chunk)) }
            when (response) {
                is DiviResult.Error -> return response
                is DiviResult.Success -> response.data.matches.forEach { match ->
                    matches += ContactMatch(
                        userId = match.userId,
                        accountName = match.name,
                        contactName = contactNameByKey[match.key] ?: match.name,
                        avatarUrl = match.avatarUrl
                    )
                }
            }
        }

        // A person can match by phone and by email
        return DiviResult.Success(ContactSearch(matches.distinctBy { it.userId }, skippedLocalNumbers))
    }
}

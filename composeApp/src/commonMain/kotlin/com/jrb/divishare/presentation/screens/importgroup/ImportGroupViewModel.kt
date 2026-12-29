package com.jrb.divishare.presentation.screens.importgroup

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DEFAULT_GROUP_ICON
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.NewMember
import com.jrb.divishare.domain.model.SplitwiseImport
import com.jrb.divishare.domain.model.toEntries
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.domain.repo.UserRepository
import com.jrb.divishare.platform.PickedFile
import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.common.toUiText
import com.jrb.divishare.utils.GROUP_NAME_MAX_LENGTH
import com.jrb.divishare.utils.cutTo
import com.jrb.divishare.utils.parseSplitwiseCsv
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.import_not_valid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Whoever imports is not among the people of the file. */
const val NOT_LISTED = -1

data class ImportGroupUiState(
    val found: SplitwiseImport? = null,
    val name: String = "",
    // Position in the people of the file, or [NOT_LISTED]. Null until it is known: without it the debts would be somebody else's
    val me: Int? = null,
    val isWorking: Boolean = false
) : BaseContract.UiState {
    val canImport: Boolean get() = found != null && name.isNotBlank() && me != null && !isWorking
}

sealed class ImportGroupUiIntent : BaseContract.UiIntent {
    data class FilePicked(val file: PickedFile) : ImportGroupUiIntent()
    data class NameChanged(val name: String) : ImportGroupUiIntent()
    data class MeChanged(val person: Int) : ImportGroupUiIntent()
    data object ClickImport : ImportGroupUiIntent()
    data object Reset : ImportGroupUiIntent()
}

sealed class ImportGroupUiEffect : BaseContract.UiEffect {
    data class Imported(val groupId: String) : ImportGroupUiEffect()
    data class ShowError(val message: UiText) : ImportGroupUiEffect()
}

class ImportGroupViewModel(
    private val groupRepository: GroupRepository,
    private val userRepository: UserRepository
) : BaseViewModel<ImportGroupUiState, ImportGroupUiIntent, ImportGroupUiEffect>() {

    override val initialState = ImportGroupUiState()

    override fun reduce(intent: ImportGroupUiIntent) {
        when (intent) {
            is ImportGroupUiIntent.FilePicked -> read(intent.file)
            is ImportGroupUiIntent.NameChanged -> updateState { copy(name = intent.name.cutTo(GROUP_NAME_MAX_LENGTH)) }
            is ImportGroupUiIntent.MeChanged -> updateState { copy(me = intent.person) }
            is ImportGroupUiIntent.ClickImport -> import()
            is ImportGroupUiIntent.Reset -> if (!currentState.isWorking) updateState { initialState }
        }
    }

    private fun read(file: PickedFile) {
        viewModelScope.launch {
            val found = withContext(Dispatchers.Default) { parseSplitwiseCsv(file.bytes) }
            if (found == null) {
                sendEffect(ImportGroupUiEffect.ShowError(UiText.Resource(Res.string.import_not_valid)))
                return@launch
            }
            val ownName = userRepository.observeProfile().first()?.name.orEmpty().firstWord()
            val sameName = found.people.indices.filter { found.people[it].firstWord() == ownName }
            updateState { copy(found = found, name = projectName(file.name), me = sameName.singleOrNull()) }
        }
    }

    private fun String.firstWord() = trim().substringBefore(' ').lowercase()

    // "viaje-a-oporto_2026-07-11_export.csv" is "Viaje a oporto"
    private fun projectName(file: String): String = file.substringBeforeLast('.')
        .replace(Regex("""\d{4}-\d{2}-\d{2}|\(\d+\)|\bexport\b|(?<=_)export""", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("""[_\-\s]+"""), " ").trim()
        .replaceFirstChar { it.uppercase() }.cutTo(GROUP_NAME_MAX_LENGTH)

    private fun import() {
        val state = currentState
        val found = state.found ?: return
        val me = state.me ?: return
        if (!state.canImport) return
        updateState { copy(isWorking = true) }
        viewModelScope.launch {
            val others = found.people.indices.filter { it != me }
            val results = found.ledgers.map { ledger ->
                val name = state.name.trim().let { if (found.ledgers.size > 1) "$it ${ledger.currency}" else it }
                groupRepository.importGroup(name, ledger.currency, DEFAULT_GROUP_ICON, others.map { NewMember(null, found.people[it]) }) { groupId, memberIds ->
                    // Whoever imports goes first, and then the others in the order of the file
                    val byPerson = found.people.indices.map { person -> if (person == me) memberIds.first() else memberIds[1 + others.indexOf(person)] }
                    ledger.toEntries(groupId, byPerson)
                }
            }
            when (val first = results.first()) {
                // Nothing left to import: another tap while the sheet goes away would bring everything again
                is DiviResult.Success -> {
                    updateState { initialState }
                    sendEffect(ImportGroupUiEffect.Imported(first.data))
                }
                is DiviResult.Error -> {
                    updateState { copy(isWorking = false) }
                    sendEffect(ImportGroupUiEffect.ShowError(first.error.toUiText()))
                }
            }
        }
    }
}

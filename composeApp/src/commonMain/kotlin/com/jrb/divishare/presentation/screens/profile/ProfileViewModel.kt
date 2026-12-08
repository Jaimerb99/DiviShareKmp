package com.jrb.divishare.presentation.screens.profile

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.domain.model.ProfileChanges
import com.jrb.divishare.domain.model.computeProfileStats
import com.jrb.divishare.domain.model.countryForDialCode
import com.jrb.divishare.domain.model.countryOf
import com.jrb.divishare.domain.repo.CurrencyRepository
import com.jrb.divishare.domain.repo.ExpenseRepository
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.domain.repo.SettingsRepository
import com.jrb.divishare.domain.repo.UserRepository
import com.jrb.divishare.domain.usecase.auth.ConfirmRegistrationUseCase
import com.jrb.divishare.domain.usecase.auth.LoginUseCase
import com.jrb.divishare.domain.usecase.auth.LogoutUseCase
import com.jrb.divishare.domain.usecase.auth.SignUpUseCase
import com.jrb.divishare.platform.compressImage
import com.jrb.divishare.platform.deviceCountryIso
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.common.toUiText
import com.jrb.divishare.utils.Constants
import com.jrb.divishare.utils.dialCodeOf
import com.jrb.divishare.utils.displayDateToIso
import com.jrb.divishare.utils.isStrongPassword
import com.jrb.divishare.utils.isValidPersonName
import com.jrb.divishare.utils.isoDateToDisplay
import com.jrb.divishare.utils.phoneKeyOf
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.activation_done
import divishare.composeapp.generated.resources.profile_photo_invalid
import divishare.composeapp.generated.resources.profile_photo_updated
import divishare.composeapp.generated.resources.profile_saved
import divishare.composeapp.generated.resources.verification_code_sent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

private const val UPLOAD_MAX_SIDE = 1024
private const val UPLOAD_QUALITY = 70
private const val LOCAL_MAX_SIDE = 256
private const val LOCAL_QUALITY = 80

class ProfileViewModel(
    private val userRepository: UserRepository,
    private val logoutUseCase: LogoutUseCase,
    private val signUpUseCase: SignUpUseCase,
    private val confirmRegistrationUseCase: ConfirmRegistrationUseCase,
    private val loginUseCase: LoginUseCase,
    private val groupRepository: GroupRepository,
    expenseRepository: ExpenseRepository,
    settingsRepository: SettingsRepository,
    currencyRepository: CurrencyRepository
) : BaseViewModel<ProfileUiState, ProfileUiIntent, ProfileUiEffect>() {

    override val initialState = ProfileUiState(countryIso = countryOf(deviceCountryIso()).isoCode)

    init {
        userRepository.observeProfile()
            .filterNotNull()
            .onEach(::onProfileChanged)
            .launchIn(viewModelScope)

        combine(
            userRepository.observeProfile().filterNotNull(),
            groupRepository.observeGroups(),
            expenseRepository.observeAllExpenses()
        ) { profile, groups, expenses -> computeProfileStats(profile.id, groups, expenses) }
            .onEach { stats -> updateState { copy(stats = stats) } }
            .launchIn(viewModelScope)

        settingsRepository.observeSettings()
            .onEach { settings -> updateState { copy(preferredCurrency = settings.defaultCurrency) } }
            .launchIn(viewModelScope)

        currencyRepository.observeRates()
            .onEach { rates -> updateState { copy(rates = rates) } }
            .launchIn(viewModelScope)

        userRepository.observeOwnAvatar()
            .onEach { avatar -> updateState { copy(ownAvatar = avatar) } }
            .launchIn(viewModelScope)

        userRepository.observeAvatarPending()
            .onEach { pending -> updateState { copy(isPhotoPending = pending) } }
            .launchIn(viewModelScope)

        userRepository.observeIsLocalAccount()
            .onEach { isLocal -> updateState { copy(isLocalAccount = isLocal) } }
            .launchIn(viewModelScope)
    }

    override fun reduce(intent: ProfileUiIntent) {
        when (intent) {
            is ProfileUiIntent.LoadProfile -> viewModelScope.launch {
                userRepository.getMyProfile()
                // A picture chosen without a connection goes up as soon as there is one
                userRepository.uploadPendingAvatar()
            }
            is ProfileUiIntent.ClickBack -> sendEffect(ProfileUiEffect.NavigateBack)
            is ProfileUiIntent.ClickEdit -> updateState { copy(isEditing = true) }
            // Leaving the editor discards what was typed: the form goes back to what the server has
            is ProfileUiIntent.ClickCancelEdit -> updateState { profile?.let { fillFrom(it).copy(isEditing = false) } ?: this }
            is ProfileUiIntent.NameChanged -> edit { copy(name = intent.name) }
            is ProfileUiIntent.CountryChanged -> edit { copy(countryIso = intent.isoCode) }
            is ProfileUiIntent.PhoneChanged -> edit { copy(phone = intent.phone) }
            is ProfileUiIntent.ClickDate -> updateState { copy(showDatePicker = true) }
            is ProfileUiIntent.DismissDate -> updateState { copy(showDatePicker = false) }
            is ProfileUiIntent.DateSelected -> edit { copy(birthDate = intent.date, showDatePicker = false) }
            is ProfileUiIntent.GenderSelected -> edit { copy(gender = intent.gender) }
            is ProfileUiIntent.ClickPhoto -> updateState { copy(showPhotoSheet = true) }
            is ProfileUiIntent.DismissPhotoSheet -> updateState { copy(showPhotoSheet = false) }
            is ProfileUiIntent.PhotoPicked -> choosePhoto(intent.bytes)
            is ProfileUiIntent.RetryPhotoUpload -> uploadPhoto()
            is ProfileUiIntent.ClickSave -> save()
            // A local account has nothing on the server: logging out loses it, so it is confirmed first
            is ProfileUiIntent.ClickLogout -> if (currentState.isLocalAccount) updateState { copy(showLogoutWarning = true) } else logout()
            is ProfileUiIntent.ConfirmLogout -> logout()
            is ProfileUiIntent.DismissLogoutWarning -> updateState { copy(showLogoutWarning = false) }
            is ProfileUiIntent.ClickActivate -> updateState { copy(activation = ActivationStep.Password) }
            is ProfileUiIntent.ActivationPasswordChanged -> updateState { copy(activationPassword = intent.password) }
            is ProfileUiIntent.ActivationConfirmationChanged -> updateState { copy(activationConfirmation = intent.password) }
            is ProfileUiIntent.SubmitActivationPassword -> requestActivationCode()
            is ProfileUiIntent.ActivationPinChanged -> updateState { copy(activationPin = intent.pin.take(Constants.OTP_LENGTH)) }
            is ProfileUiIntent.SubmitActivationPin -> confirmActivation()
            is ProfileUiIntent.ResendActivationCode -> requestActivationCode()
            is ProfileUiIntent.DismissActivation -> updateState { copy(activation = ActivationStep.None).withoutActivationInput() }
            is ProfileUiIntent.ChooseMerge -> updateState { copy(activation = ActivationStep.Merge, activationPassword = "") }
            is ProfileUiIntent.SubmitMerge -> merge()
            is ProfileUiIntent.ChooseRecoverPassword -> {
                updateState { copy(activation = ActivationStep.None).withoutActivationInput() }
                // The device data stays: it is uploaded when the person signs in after recovering the password
                currentState.profile?.email?.let { sendEffect(ProfileUiEffect.NavigateToRecoverPassword(it)) }
            }
            is ProfileUiIntent.ChooseDiscardLocalData -> {
                updateState { copy(activation = ActivationStep.None).withoutActivationInput() }
                logout()
            }
        }
    }

    private fun logout() {
        viewModelScope.launch {
            logoutUseCase()
            sendEffect(ProfileUiEffect.NavigateToLogin)
        }
    }

    private fun ProfileUiState.withoutActivationInput() =
        copy(activationPassword = "", activationConfirmation = "", activationPin = "", isActivating = false)

    // The account is created on the server once the code sent to the email is entered; asking again replaces the earlier attempt
    private fun requestActivationCode() {
        val state = currentState
        val profile = state.profile ?: return
        val email = profile.email ?: return
        if (state.isActivating || !isStrongPassword(state.activationPassword) || state.activationPassword != state.activationConfirmation) return

        updateState { copy(isActivating = true) }
        viewModelScope.launch {
            val isResend = state.activation == ActivationStep.Code
            val result = signUpUseCase(
                email = email,
                password = state.activationPassword,
                fullName = profile.name,
                phone = profile.phone,
                birthDate = profile.birthDate
            )
            updateState { copy(isActivating = false) }
            when (result) {
                is DiviResult.Success -> {
                    updateState { copy(activation = ActivationStep.Code, activationPin = "") }
                    if (isResend) sendEffect(ProfileUiEffect.ShowSuccess(UiText.Resource(Res.string.verification_code_sent)))
                }
                is DiviResult.Error ->
                    if (result.error is DiviError.Conflict) updateState { copy(activation = ActivationStep.EmailExists) }
                    else sendEffect(ProfileUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    private fun confirmActivation() {
        val state = currentState
        val email = state.profile?.email ?: return
        if (state.isActivating || state.activationPin.length != Constants.OTP_LENGTH) return

        updateState { copy(isActivating = true) }
        viewModelScope.launch {
            val result = confirmRegistrationUseCase(email, state.activationPin, state.activationPassword)
            if (result is DiviResult.Error) updateState { copy(isActivating = false, activationPin = "") }
            finishActivation(result)
        }
    }

    // Signs in to the account that already exists, which also brings what was done on the device to it
    private fun merge() {
        val state = currentState
        val email = state.profile?.email ?: return
        if (state.isActivating || state.activationPassword.isEmpty()) return

        updateState { copy(isActivating = true) }
        viewModelScope.launch {
            val result = loginUseCase(email, state.activationPassword)
            if (result is DiviResult.Error) updateState { copy(isActivating = false, activationPassword = "") }
            finishActivation(result)
        }
    }

    // Refreshing the groups uploads what was done on the device first
    private suspend fun finishActivation(result: DiviResult<Unit>) {
        when (result) {
            is DiviResult.Error -> sendEffect(ProfileUiEffect.ShowError(result.error.toUiText()))
            is DiviResult.Success -> {
                updateState { copy(activation = ActivationStep.None).withoutActivationInput() }
                sendEffect(ProfileUiEffect.ShowSuccess(UiText.Resource(Res.string.activation_done)))
                val upload = groupRepository.refreshGroups()
                userRepository.getMyProfile()
                userRepository.uploadPendingAvatar()
                if (upload is DiviResult.Error) sendEffect(ProfileUiEffect.ShowError(upload.error.toUiText()))
            }
        }
    }

    // What the server has fills the form, unless the person is in the middle of editing it (then only the changes are re-checked against it)
    private fun onProfileChanged(profile: Profile) {
        updateState {
            if (this.profile != null && hasChanges) copy(profile = profile).revalidated() else fillFrom(profile)
        }
    }

    private fun ProfileUiState.fillFrom(profile: Profile): ProfileUiState {
        val deviceIso = deviceCountryIso()
        val dialCode = profile.phone?.let { dialCodeOf(it) }
        val country = dialCode?.let { countryForDialCode(it, deviceIso) } ?: countryOf(deviceIso)
        return copy(
            isLoading = false,
            profile = profile,
            name = profile.name,
            countryIso = country.isoCode,
            phone = if (dialCode != null) profile.phone.orEmpty().removePrefix("+$dialCode") else "",
            birthDate = isoDateToDisplay(profile.birthDate),
            gender = profile.gender,
            hasChanges = false,
            isNameInvalid = false,
            isPhoneInvalid = false
        )
    }

    private fun edit(change: ProfileUiState.() -> ProfileUiState) {
        updateState { change().revalidated() }
    }

    private fun ProfileUiState.revalidated(): ProfileUiState {
        val original = profile ?: return this
        val phoneKey = phoneKey()
        return copy(
            isNameInvalid = name.isNotBlank() && !isValidPersonName(name.trim()),
            isPhoneInvalid = phone.isNotBlank() && phoneKey == null,
            hasChanges = name.trim() != original.name ||
                    phoneKey != original.phone ||
                    displayDateToIso(birthDate) != original.birthDate ||
                    gender != original.gender
        )
    }

    private fun ProfileUiState.phoneKey(): String? =
        if (phone.isBlank()) null else phoneKeyOf(phone, countryOf(countryIso).dialCode)

    private fun save() {
        val state = currentState
        if (state.isSaving || !state.hasChanges) return
        if (!isValidPersonName(state.name.trim()) || state.isPhoneInvalid) {
            updateState {
                copy(isNameInvalid = !isValidPersonName(name.trim()), isPhoneInvalid = phone.isNotBlank() && phoneKey() == null)
            }
            return
        }

        updateState { copy(isSaving = true) }
        viewModelScope.launch {
            val result = userRepository.updateProfile(
                ProfileChanges(
                    name = state.name.trim(),
                    phone = state.phoneKey(),
                    birthDate = displayDateToIso(state.birthDate),
                    gender = state.gender
                )
            )
            updateState { copy(isSaving = false) }
            when (result) {
                is DiviResult.Success -> {
                    updateState { copy(isEditing = false) }
                    sendEffect(ProfileUiEffect.ShowSuccess(UiText.Resource(Res.string.profile_saved)))
                }
                is DiviResult.Error -> sendEffect(ProfileUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    // The picture is shrunk before it leaves the device: a big one for the server and a small one that stays here.
    // The small one shows at once; the big one waits to be uploaded, so no connection is needed to change it.
    @OptIn(ExperimentalEncodingApi::class)
    private fun choosePhoto(source: ByteArray) {
        if (currentState.isUploadingPhoto) return
        updateState { copy(isUploadingPhoto = true, showPhotoSheet = false) }

        viewModelScope.launch {
            val (upload, local) = withContext(Dispatchers.Default) {
                compressImage(source, UPLOAD_MAX_SIDE, UPLOAD_QUALITY) to compressImage(source, LOCAL_MAX_SIDE, LOCAL_QUALITY)
            }
            if (upload == null || local == null) {
                updateState { copy(isUploadingPhoto = false) }
                sendEffect(ProfileUiEffect.ShowError(UiText.Resource(Res.string.profile_photo_invalid)))
                return@launch
            }

            userRepository.saveOwnAvatar(local)
            userRepository.keepAvatarForUpload(Base64.encode(upload))
            updateState { copy(isUploadingPhoto = false) }
            uploadPhoto()
        }
    }

    private fun uploadPhoto() {
        if (currentState.isUploadingPhoto) return
        updateState { copy(isUploadingPhoto = true) }
        viewModelScope.launch {
            val result = userRepository.uploadPendingAvatar()
            updateState { copy(isUploadingPhoto = false) }
            when (result) {
                is DiviResult.Success -> sendEffect(ProfileUiEffect.ShowSuccess(UiText.Resource(Res.string.profile_photo_updated)))
                is DiviResult.Error -> sendEffect(ProfileUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }
}

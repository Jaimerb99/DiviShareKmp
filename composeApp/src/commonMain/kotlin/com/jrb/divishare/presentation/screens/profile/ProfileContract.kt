package com.jrb.divishare.presentation.screens.profile

import com.jrb.divishare.domain.model.DEFAULT_CURRENCY
import com.jrb.divishare.domain.model.ExchangeRates
import com.jrb.divishare.domain.model.Gender
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.domain.model.ProfileStats
import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.UiText

data class ProfileUiState(
    val isLoading: Boolean = true,
    val profile: Profile? = null,
    val stats: ProfileStats = ProfileStats(),
    val preferredCurrency: String = DEFAULT_CURRENCY,
    val rates: ExchangeRates? = null,
    val isEditing: Boolean = false,
    val name: String = "",
    val countryIso: String = "",
    // Digits only, without the country prefix
    val phone: String = "",
    // dd/MM/yyyy, as the date dialog gives it
    val birthDate: String = "",
    val gender: Gender? = null,
    val ownAvatar: ByteArray? = null,
    val isUploadingPhoto: Boolean = false,
    // The picture is shown but has not reached the server yet
    val isPhotoPending: Boolean = false,
    val isSaving: Boolean = false,
    val hasChanges: Boolean = false,
    val isNameInvalid: Boolean = false,
    val isPhoneInvalid: Boolean = false,
    val showPhotoSheet: Boolean = false,
    val showDatePicker: Boolean = false,
    // The account was created without a connection and only exists on this device
    val isLocalAccount: Boolean = false,
    val activation: ActivationStep = ActivationStep.None,
    val activationPassword: String = "",
    val activationConfirmation: String = "",
    val activationPin: String = "",
    val isActivating: Boolean = false,
    val showLogoutWarning: Boolean = false
) : BaseContract.UiState

enum class ActivationStep {
    None,
    // Choosing the password of the account that will be created
    Password,
    // Waiting for the code sent to the email
    Code,
    // The email already has an account: what to do with what was done on the device
    EmailExists,
    // Entering the password of the account that already exists
    Merge
}

sealed class ProfileUiIntent : BaseContract.UiIntent {
    data object LoadProfile : ProfileUiIntent()
    data object ClickBack : ProfileUiIntent()
    data object ClickEdit : ProfileUiIntent()
    data object ClickCancelEdit : ProfileUiIntent()
    data class NameChanged(val name: String) : ProfileUiIntent()
    data class CountryChanged(val isoCode: String) : ProfileUiIntent()
    data class PhoneChanged(val phone: String) : ProfileUiIntent()
    data object ClickDate : ProfileUiIntent()
    data class DateSelected(val date: String) : ProfileUiIntent()
    data object DismissDate : ProfileUiIntent()
    data class GenderSelected(val gender: Gender) : ProfileUiIntent()
    data object ClickPhoto : ProfileUiIntent()
    data object RetryPhotoUpload : ProfileUiIntent()
    data object DismissPhotoSheet : ProfileUiIntent()
    data class PhotoPicked(val bytes: ByteArray) : ProfileUiIntent()
    data object ClickSave : ProfileUiIntent()
    data object ClickLogout : ProfileUiIntent()
    data object ConfirmLogout : ProfileUiIntent()
    data object DismissLogoutWarning : ProfileUiIntent()
    data object ClickActivate : ProfileUiIntent()
    data class ActivationPasswordChanged(val password: String) : ProfileUiIntent()
    data class ActivationConfirmationChanged(val password: String) : ProfileUiIntent()
    data object SubmitActivationPassword : ProfileUiIntent()
    data class ActivationPinChanged(val pin: String) : ProfileUiIntent()
    data object SubmitActivationPin : ProfileUiIntent()
    data object ResendActivationCode : ProfileUiIntent()
    data object DismissActivation : ProfileUiIntent()
    data object ChooseMerge : ProfileUiIntent()
    data object SubmitMerge : ProfileUiIntent()
    data object ChooseRecoverPassword : ProfileUiIntent()
    data object ChooseDiscardLocalData : ProfileUiIntent()
}

sealed class ProfileUiEffect : BaseContract.UiEffect {
    data object NavigateBack : ProfileUiEffect()
    data object NavigateToLogin : ProfileUiEffect()
    data class NavigateToRecoverPassword(val email: String) : ProfileUiEffect()
    data class ShowError(val message: UiText) : ProfileUiEffect()
    data class ShowSuccess(val message: UiText) : ProfileUiEffect()
}

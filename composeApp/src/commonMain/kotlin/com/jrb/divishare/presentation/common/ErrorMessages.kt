package com.jrb.divishare.presentation.common

import com.jrb.divishare.domain.model.DiviError
import divishare.composeapp.generated.resources.*

fun DiviError.toUiText(): UiText = when (this) {
    DiviError.NetworkError -> UiText.Resource(Res.string.error_network)
    DiviError.Unauthorized -> UiText.Resource(Res.string.error_unauthorized)
    DiviError.NotSupported -> UiText.Resource(Res.string.error_not_supported)
    DiviError.Unknown -> UiText.Resource(Res.string.error_unknown)
    is DiviError.Custom -> UiText.Dynamic(message)
}

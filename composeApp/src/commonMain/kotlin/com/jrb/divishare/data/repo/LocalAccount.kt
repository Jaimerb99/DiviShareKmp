package com.jrb.divishare.data.repo

import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult

// While the account only exists on this device its cache is the only copy of the data, so it must never be
// replaced with what the server says, and what needs the server answers that the account is not activated.

/**
 * Skips a refresh from the server (and reports success) while the account is local. Once it is activated, what
 * was done on the device goes up first: a refresh before that would replace it with what the server has.
 */
internal suspend fun SessionLocalDataSource.unlessLocal(
    uploader: LocalDataUploader,
    block: suspend () -> DiviResult<Unit>
): DiviResult<Unit> {
    if (isLocalAccount()) return DiviResult.Success(Unit)
    val upload = uploader.uploadPending()
    return if (upload is DiviResult.Error) upload else block()
}

/** Runs something that needs the server; a local account gets [DiviError.AccountNotActivated]. */
internal suspend fun <T> SessionLocalDataSource.activatedOnly(block: suspend () -> DiviResult<T>): DiviResult<T> =
    if (isLocalAccount()) DiviResult.Error(DiviError.AccountNotActivated) else block()

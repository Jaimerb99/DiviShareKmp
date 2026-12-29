package com.jrb.divishare.presentation.screens.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.jrb.divishare.presentation.component.ButtonShape
import com.jrb.divishare.presentation.component.DialogCard
import com.jrb.divishare.presentation.component.IllustrationImage
import com.jrb.divishare.presentation.component.Labeled
import com.jrb.divishare.presentation.component.PasswordRequirements
import com.jrb.divishare.presentation.component.PasswordTextField
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.activation_banner_action
import divishare.composeapp.generated.resources.activation_banner_message
import divishare.composeapp.generated.resources.activation_banner_title
import divishare.composeapp.generated.resources.activation_dialog_message
import divishare.composeapp.generated.resources.activation_dialog_title
import divishare.composeapp.generated.resources.cancel
import divishare.composeapp.generated.resources.confirm_password_label
import divishare.composeapp.generated.resources.email_exists_discard
import divishare.composeapp.generated.resources.email_exists_merge
import divishare.composeapp.generated.resources.email_exists_message
import divishare.composeapp.generated.resources.email_exists_recover
import divishare.composeapp.generated.resources.email_exists_title
import divishare.composeapp.generated.resources.illustration_security
import divishare.composeapp.generated.resources.merge_dialog_message
import divishare.composeapp.generated.resources.password
import org.jetbrains.compose.resources.stringResource

// Tells the person that what they do is only stored on this device until the account is verified
@Composable
internal fun UnverifiedAccountCard(onActivate: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = MaterialTheme.colorScheme.tertiaryContainer
    ) {
        Column(
            modifier = Modifier.padding(DiviShareDimens.SpacingMedium),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            Text(
                text = stringResource(Res.string.activation_banner_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Text(
                text = stringResource(Res.string.activation_banner_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Button(onClick = onActivate, shape = ButtonShape) {
                Text(stringResource(Res.string.activation_banner_action))
            }
        }
    }
}

/** Asks for the password of the account: a new one (with its rules and a repeat) or the one that already exists. */
@Composable
internal fun ActivationPasswordDialog(
    email: String,
    isNewPassword: Boolean,
    password: String,
    confirmation: String,
    canSubmit: Boolean,
    isLoading: Boolean,
    onPasswordChange: (String) -> Unit,
    onConfirmationChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    DialogCard(onDismissRequest = onDismiss) {
        IllustrationImage(Res.drawable.illustration_security)
        Text(
            text = stringResource(Res.string.activation_dialog_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))
        Text(
            text = stringResource(
                if (isNewPassword) Res.string.activation_dialog_message else Res.string.merge_dialog_message,
                email
            ),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))

        Labeled(label = stringResource(Res.string.password)) {
            PasswordTextField(value = password, onValueChange = onPasswordChange)
        }
        if (isNewPassword) {
            PasswordRequirements(password = password)
            Labeled(label = stringResource(Res.string.confirm_password_label)) {
                PasswordTextField(value = confirmation, onValueChange = onConfirmationChange)
            }
        }

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))

        if (isLoading) {
            CircularProgressIndicator()
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall, Alignment.End)
            ) {
                androidx.compose.material3.TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
                Button(onClick = onSubmit, enabled = canSubmit, shape = ButtonShape) {
                    Text(stringResource(Res.string.activation_banner_action))
                }
            }
        }
    }
}

/** The email already has an account, so what was done on this device needs a decision. */
@Composable
internal fun EmailExistsDialog(
    onMerge: () -> Unit,
    onRecoverPassword: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit
) {
    DialogCard(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(Res.string.email_exists_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))
        Text(
            text = stringResource(Res.string.email_exists_message),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            Button(onClick = onMerge, modifier = Modifier.fillMaxWidth(), shape = ButtonShape) {
                Text(stringResource(Res.string.email_exists_merge))
            }
            androidx.compose.material3.TextButton(onClick = onRecoverPassword, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.email_exists_recover))
            }
            androidx.compose.material3.TextButton(onClick = onDiscard, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.email_exists_discard), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

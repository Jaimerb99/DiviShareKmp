package com.jrb.divishare.presentation.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.alert_title
import divishare.composeapp.generated.resources.cancel
import divishare.composeapp.generated.resources.ok
import org.jetbrains.compose.resources.stringResource

@Composable
fun CustomAlertDialog(
    title: String = stringResource(Res.string.alert_title),
    description: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(description) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(Res.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(stringResource(Res.string.cancel)) }
        }
    )
}
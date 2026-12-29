package com.jrb.divishare.presentation.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jrb.divishare.platform.BrowserBackCloses
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.alert_title
import divishare.composeapp.generated.resources.cancel
import divishare.composeapp.generated.resources.ok
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource

/**
 * A confirmation with an icon over the title, a centered message and the confirm action as a filled button.
 * [destructive] paints the icon and the action in the error colors. An [illustration] takes the place of the icon.
 */
private val HeightForPicture = 480.dp

@Composable
fun CustomAlertDialog(
    title: String = stringResource(Res.string.alert_title),
    description: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    icon: ImageVector = Icons.Default.Info,
    illustration: DrawableResource? = null,
    confirmText: String = stringResource(Res.string.ok),
    cancelText: String = stringResource(Res.string.cancel),
    destructive: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val accent = if (destructive) scheme.errorContainer else scheme.primaryContainer
    val onAccent = if (destructive) scheme.onErrorContainer else scheme.onPrimaryContainer

    BrowserBackCloses(onDismiss)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = scheme.surface,
        icon = {
            // On a phone on its side the picture would leave the buttons out
            if (illustration != null && windowSize().height >= HeightForPicture) {
                IllustrationImage(illustration)
            } else {
                Surface(modifier = Modifier.size(56.dp), shape = CircleShape, color = accent, contentColor = onAccent) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
                    }
                }
            }
        },
        title = {
            Text(text = title, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidthText())
        },
        text = {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidthText()
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = ButtonShape,
                colors = if (destructive) {
                    ButtonDefaults.buttonColors(containerColor = scheme.error, contentColor = scheme.onError)
                } else {
                    ButtonDefaults.buttonColors()
                }
            ) { Text(confirmText, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(cancelText) }
        }
    )
}

private fun Modifier.fillMaxWidthText(): Modifier = this.then(Modifier.fillMaxWidth())

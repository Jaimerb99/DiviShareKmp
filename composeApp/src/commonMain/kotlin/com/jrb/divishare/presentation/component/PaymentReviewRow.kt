package com.jrb.divishare.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.review_payments
import divishare.composeapp.generated.resources.review_payments_off
import divishare.composeapp.generated.resources.review_payments_on
import org.jetbrains.compose.resources.stringResource

/** Whether this person wants to confirm the payments that others say they have made to them, or they count at once. */
@Composable
fun PaymentReviewRow(isOn: Boolean, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isOn, role = Role.Switch, onValueChange = onChange)
            .then(modifier)
            .heightIn(min = 56.dp)
            .padding(vertical = DiviShareDimens.SpacingSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
    ) {
        Icon(Icons.Default.FactCheck, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(Res.string.review_payments), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            Text(
                stringResource(if (isOn) Res.string.review_payments_on else Res.string.review_payments_off),
                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
            )
        }
        Switch(checked = isOn, onCheckedChange = null)
    }
}

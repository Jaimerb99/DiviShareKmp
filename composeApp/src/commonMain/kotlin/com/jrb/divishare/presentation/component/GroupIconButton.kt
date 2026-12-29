package com.jrb.divishare.presentation.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.select_icon_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The icon of a group, to touch it and choose another. */
@Composable
fun GroupIconButton(icon: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(56.dp),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(icon.toGroupIcon()), contentDescription = stringResource(Res.string.select_icon_title), modifier = Modifier.size(32.dp))
        }
    }
}

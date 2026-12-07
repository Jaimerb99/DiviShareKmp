package com.jrb.divishare.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme

@Composable
internal fun PreviewSurface(content: @Composable ColumnScope.() -> Unit) {
    DiviShareTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(DiviShareDimens.SpacingLarge),
                verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium),
                content = content
            )
        }
    }
}
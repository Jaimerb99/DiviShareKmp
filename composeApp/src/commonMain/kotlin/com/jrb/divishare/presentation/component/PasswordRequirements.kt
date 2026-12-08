package com.jrb.divishare.presentation.component

import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.utils.PasswordRule
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.password_requirements_title
import divishare.composeapp.generated.resources.password_rule_digit
import divishare.composeapp.generated.resources.password_rule_length
import divishare.composeapp.generated.resources.password_rule_lowercase
import divishare.composeapp.generated.resources.password_rule_special
import divishare.composeapp.generated.resources.password_rule_uppercase
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val PasswordRule.label: StringResource
    get() = when (this) {
        PasswordRule.LENGTH -> Res.string.password_rule_length
        PasswordRule.UPPERCASE -> Res.string.password_rule_uppercase
        PasswordRule.LOWERCASE -> Res.string.password_rule_lowercase
        PasswordRule.DIGIT -> Res.string.password_rule_digit
        PasswordRule.SPECIAL -> Res.string.password_rule_special
    }

// Live list of the rules as chips that cannot be pressed: gray while typing, the app tone once met and red when an
// attempt was made without meeting them
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PasswordRequirements(
    password: String,
    modifier: Modifier = Modifier,
    showErrors: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = DiviShareDimens.SpacingMedium),
        verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
    ) {
        Text(
            text = stringResource(Res.string.password_requirements_title),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            PasswordRule.entries.forEach { rule ->
                RequirementChip(text = stringResource(rule.label), met = rule.isMet(password), failed = showErrors)
            }
        }
    }
}

@Composable
private fun RequirementChip(text: String, met: Boolean, failed: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when {
        met -> scheme.primaryContainer to scheme.onPrimaryContainer
        failed -> scheme.errorContainer to scheme.onErrorContainer
        else -> scheme.surfaceVariant to scheme.onSurfaceVariant
    }
    Surface(shape = CircleShape, color = container, contentColor = content) {
        Row(
            modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingSmall + 4.dp, vertical = DiviShareDimens.SpacingSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraSmall)
        ) {
            Icon(
                imageVector = if (met) Icons.Rounded.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Text(text = text, style = MaterialTheme.typography.labelMedium)
        }
    }
}

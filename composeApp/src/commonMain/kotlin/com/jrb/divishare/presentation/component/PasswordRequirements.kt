package com.jrb.divishare.presentation.component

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

// Live checklist that tells the user which password rules are already satisfied
@Composable
fun PasswordRequirements(
    password: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = DiviShareDimens.SpacingMedium),
        verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraSmall)
    ) {
        Text(
            text = stringResource(Res.string.password_requirements_title),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        PasswordRule.entries.forEach { rule ->
            val met = rule.isMet(password)
            val color = if (met) DiviShareTheme.colors.success else MaterialTheme.colorScheme.onSurfaceVariant
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
            ) {
                Icon(
                    imageVector = if (met) Icons.Rounded.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(rule.label),
                    style = MaterialTheme.typography.bodySmall,
                    color = color
                )
            }
        }
    }
}

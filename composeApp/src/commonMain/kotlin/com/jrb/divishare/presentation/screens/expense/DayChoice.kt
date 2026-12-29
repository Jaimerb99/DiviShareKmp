package com.jrb.divishare.presentation.screens.expense

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.jrb.divishare.presentation.component.ChoiceChip
import com.jrb.divishare.presentation.component.FieldLabel
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.atThisTime
import com.jrb.divishare.utils.dayOf
import com.jrb.divishare.utils.formatMillisDateOnly
import com.jrb.divishare.utils.nowMillis
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.day_other
import divishare.composeapp.generated.resources.day_title
import divishare.composeapp.generated.resources.day_today
import divishare.composeapp.generated.resources.day_yesterday
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.stringResource

/** The day of the expense: today and yesterday at hand, and the calendar for any other. */
@Composable
internal fun DayChoice(day: LocalDate?, onSelect: (LocalDate) -> Unit, onOther: () -> Unit) {
    val today = remember { dayOf(nowMillis()) }
    val yesterday = remember(today) { today.minus(DatePeriod(days = 1)) }
    val chosen = day ?: today
    val isOther = chosen != today && chosen != yesterday
    Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        FieldLabel(stringResource(Res.string.day_title))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            ChoiceChip(stringResource(Res.string.day_today), selected = chosen == today, onClick = { onSelect(today) })
            ChoiceChip(stringResource(Res.string.day_yesterday), selected = chosen == yesterday, onClick = { onSelect(yesterday) })
            ChoiceChip(
                text = if (isOther) formatMillisDateOnly(atThisTime(chosen)) else stringResource(Res.string.day_other),
                selected = isOther,
                onClick = onOther
            )
        }
    }
}

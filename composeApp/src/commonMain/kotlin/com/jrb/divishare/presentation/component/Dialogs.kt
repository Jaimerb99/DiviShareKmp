package com.jrb.divishare.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jrb.divishare.domain.model.DEFAULT_GROUP_ICON
import com.jrb.divishare.platform.BrowserBackCloses
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.Constants
import com.jrb.divishare.utils.dayOf
import com.jrb.divishare.utils.nowMillis
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.accept
import divishare.composeapp.generated.resources.cancel
import divishare.composeapp.generated.resources.date_picker_no_selection
import divishare.composeapp.generated.resources.ic_project_airplane
import divishare.composeapp.generated.resources.ic_project_bag
import divishare.composeapp.generated.resources.ic_project_bandaids
import divishare.composeapp.generated.resources.ic_project_banner
import divishare.composeapp.generated.resources.ic_project_beer
import divishare.composeapp.generated.resources.ic_project_cake
import divishare.composeapp.generated.resources.ic_project_car
import divishare.composeapp.generated.resources.ic_project_cloud
import divishare.composeapp.generated.resources.ic_project_cocktail
import divishare.composeapp.generated.resources.ic_project_coconut_tree
import divishare.composeapp.generated.resources.ic_project_confetti
import divishare.composeapp.generated.resources.ic_project_cross
import divishare.composeapp.generated.resources.ic_project_gift
import divishare.composeapp.generated.resources.ic_project_ice_cube
import divishare.composeapp.generated.resources.ic_project_luggage
import divishare.composeapp.generated.resources.ic_project_papers
import divishare.composeapp.generated.resources.ic_project_pie
import divishare.composeapp.generated.resources.ic_project_pills
import divishare.composeapp.generated.resources.ic_project_pizza
import divishare.composeapp.generated.resources.ic_project_sun
import divishare.composeapp.generated.resources.ic_project_sunglasses
import divishare.composeapp.generated.resources.ic_project_syringe
import divishare.composeapp.generated.resources.ic_project_two_people
import divishare.composeapp.generated.resources.ic_project_water_drop
import divishare.composeapp.generated.resources.illustration_security
import divishare.composeapp.generated.resources.otp_sent_message
import divishare.composeapp.generated.resources.resend_code
import divishare.composeapp.generated.resources.select_birth_date
import divishare.composeapp.generated.resources.select_icon_title
import divishare.composeapp.generated.resources.verify
import divishare.composeapp.generated.resources.verify_account
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val DialogMaxWidth = 420.dp
private val CategoryShape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall)

@Composable
internal fun DialogCard(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    BrowserBackCloses(onDismissRequest)
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(DiviShareDimens.SpacingLarge)
                .widthIn(max = DialogMaxWidth)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    // On a phone on its side not everything fits
                    .verticalScroll(rememberScrollState())
                    .padding(DiviShareDimens.SpacingLarge)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content
            )
        }
    }
}

private fun Long.toDateString(): String {
    val date = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date
    val day = date.day.toString().padStart(2, '0')
    val month = date.month.number.toString().padStart(2, '0')
    return "$day/$month/${date.year}"
}

private val CalendarWidth = 360.dp
private val CalendarHeight = 568.dp
private val ShortCalendarHeight = 456.dp
private val CalendarMargin = 16.dp

/**
 * The calendar of the library has a fixed size, larger than a small phone or than one on its side: there it is drawn smaller.
 * [content] gets whether it has to do without the title and the date in large.
 */
@Composable
private fun CalendarDialog(onDismiss: () -> Unit, onAccept: () -> Unit, content: @Composable (isShort: Boolean) -> Unit) {
    val window = windowSize()
    val isShort = window.height < CalendarHeight + CalendarMargin
    val scale = minOf(1f, (window.width - CalendarMargin) / CalendarWidth, (window.height - CalendarMargin) / (if (isShort) ShortCalendarHeight else CalendarHeight))
    BrowserBackCloses(onDismiss)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density * scale, density.fontScale)) {
            Surface(modifier = Modifier.width(CalendarWidth), shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column {
                    Box(modifier = Modifier.weight(1f, fill = false)) { content(isShort) }
                    Row(modifier = Modifier.fillMaxWidth().padding(end = DiviShareDimens.SpacingSmall, bottom = DiviShareDimens.SpacingSmall), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
                        TextButton(onClick = onAccept) { Text(stringResource(Res.string.accept)) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(
    showDatePicker: Boolean,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (!showDatePicker) return

    // A birth date cannot be in the future (the server refuses it)
    val datePickerState = rememberDatePickerState(
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= nowMillis()
        }
    )

    CalendarDialog(
        onDismiss = onDismiss,
        onAccept = {
            datePickerState.selectedDateMillis?.let { onDateSelected(it.toDateString()) }
            onDismiss()
        }
    ) { isShort -> Calendar(datePickerState, stringResource(Res.string.select_birth_date), stringResource(Res.string.date_picker_no_selection), isShort) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Calendar(state: DatePickerState, title: String, nothing: String, isShort: Boolean) = DatePicker(
    state = state,
    colors = DatePickerDefaults.colors(containerColor = Color.Transparent),
    title = if (isShort) null else {
        { Text(text = title, modifier = Modifier.padding(DiviShareDimens.SpacingMedium)) }
    },
    headline = if (isShort) null else {
        {
            Text(
                text = state.selectedDateMillis?.toDateString() ?: nothing,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = DiviShareDimens.SpacingMedium, bottom = DiviShareDimens.SpacingMedium)
            )
        }
    },
    showModeToggle = !isShort
)

/** Asks for a day that has already come; the last one that can be chosen is today. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDialog(title: String, day: LocalDate, onSelect: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    // The calendar gives and takes the days as midnight in UTC, wherever the device is
    val today = remember { dayOf(nowMillis()).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds() }
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= today
        }
    )
    CalendarDialog(
        onDismiss = onDismiss,
        onAccept = { picker.selectedDateMillis?.let { onSelect(Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date) } ?: onDismiss() }
    ) { isShort -> Calendar(picker, title, nothing = "", isShort = isShort) }
}

@Composable
fun OtpDialog(
    email: String,
    otpValue: String,
    onOtpChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    otpLength: Int = Constants.OTP_LENGTH,
    isLoading: Boolean = false,
    onResend: (() -> Unit)? = null,
    shakeTrigger: Int = 0
) {
    DialogCard(onDismissRequest = onDismiss) {
        IllustrationImage(Res.drawable.illustration_security)
        Text(
            text = stringResource(Res.string.verify_account),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))

        Text(
            text = stringResource(Res.string.otp_sent_message, otpLength),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = email,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))

        PinTextField(value = otpValue, onValueChange = onOtpChange, length = otpLength, shakeTrigger = shakeTrigger)

        if (onResend != null) {
            TextButton(onClick = onResend, enabled = !isLoading) { Text(stringResource(Res.string.resend_code)) }
        }

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))

        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(40.dp))
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall, Alignment.End)
            ) {
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
                Button(
                    onClick = onConfirm,
                    enabled = otpValue.length == otpLength,
                    shape = ButtonShape
                ) {
                    Text(stringResource(Res.string.verify))
                }
            }
        }
    }
}

@Composable
fun IconPickerDialog(
    onIconSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    selectedIconKey: String? = null
) {
    val scheme = MaterialTheme.colorScheme

    BrowserBackCloses(onDismiss)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.select_icon_title),
                fontWeight = FontWeight.Bold,
                color = scheme.primary
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
        },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = IconCellMinSize),
                modifier = Modifier.heightIn(max = 350.dp),
                verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium - 4.dp),
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium - 4.dp)
            ) {
                items(allProjectCategories, key = { it.first }) { (type, resource) ->
                    val isSelected = type == selectedIconKey
                    // Square cells that grow with the width the dialog gives them; the icon keeps its proportion inside
                    Surface(
                        onClick = { onIconSelected(type) },
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        shape = CategoryShape,
                        color = if (isSelected) scheme.primary else scheme.primaryContainer,
                        contentColor = if (isSelected) scheme.onPrimary else scheme.onPrimaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(resource),
                                contentDescription = type,
                                modifier = Modifier.fillMaxSize(ICON_FILL_FRACTION)
                            )
                        }
                    }
                }
            }
        }
    )
}

private const val ICON_FILL_FRACTION = 0.6f
private val IconCellMinSize = 64.dp

val allProjectCategories = listOf(
    "airplane" to Res.drawable.ic_project_airplane,
    "car" to Res.drawable.ic_project_car,
    "luggage" to Res.drawable.ic_project_luggage,
    "bag" to Res.drawable.ic_project_bag,
    "sun" to Res.drawable.ic_project_sun,
    "coconut_tree" to Res.drawable.ic_project_coconut_tree,
    "sunglasses" to Res.drawable.ic_project_sunglasses,
    "beer" to Res.drawable.ic_project_beer,
    "cocktail" to Res.drawable.ic_project_cocktail,
    "pizza" to Res.drawable.ic_project_pizza,
    "pie" to Res.drawable.ic_project_pie,
    "ice_cube" to Res.drawable.ic_project_ice_cube,
    "cake" to Res.drawable.ic_project_cake,
    "gift" to Res.drawable.ic_project_gift,
    "confetti" to Res.drawable.ic_project_confetti,
    "banner" to Res.drawable.ic_project_banner,
    "bandaids" to Res.drawable.ic_project_bandaids,
    "pills" to Res.drawable.ic_project_pills,
    "syringe" to Res.drawable.ic_project_syringe,
    "cross" to Res.drawable.ic_project_cross,
    "papers" to Res.drawable.ic_project_papers,
    "water_drop" to Res.drawable.ic_project_water_drop,
    "cloud" to Res.drawable.ic_project_cloud,
    DEFAULT_GROUP_ICON to Res.drawable.ic_project_two_people
)

private val groupIconsByKey: Map<String, DrawableResource> = allProjectCategories.toMap()

fun String?.toGroupIcon(): DrawableResource =
    groupIconsByKey[this] ?: Res.drawable.ic_project_two_people

@Preview(name = "Date Dialog", showBackground = true)
@Composable
private fun DateDialogPreview() {
    PreviewSurface { DateDialog(showDatePicker = true, onDateSelected = {}, onDismiss = {}) }
}

@Preview(name = "Icon Picker Dialog", showBackground = true)
@Composable
private fun IconPickerDialogPreview() {
    PreviewSurface { IconPickerDialog(onIconSelected = {}, onDismiss = {}) }
}

@Preview(name = "OTP Dialog - Normal", showBackground = true)
@Composable
private fun OtpDialogPreview() {
    PreviewSurface {
        OtpDialog(
            email = "hola@divishare.com",
            otpValue = "2414",
            onOtpChange = {},
            onConfirm = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "OTP Dialog - Loading", showBackground = true)
@Composable
private fun OtpDialogLoadingPreview() {
    PreviewSurface {
        OtpDialog(
            email = "hola@divishare.com",
            otpValue = "123456",
            onOtpChange = {},
            onConfirm = {},
            onDismiss = {},
            isLoading = true
        )
    }
}
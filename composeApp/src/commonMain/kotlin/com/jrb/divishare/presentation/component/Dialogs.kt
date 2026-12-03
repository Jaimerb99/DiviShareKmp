package com.jrb.divishare.presentation.component

import com.jrb.divishare.utils.Constants
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jrb.divishare.presentation.theme.DiviShareTheme
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.tooling.preview.Preview

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(
    showDatePicker: Boolean,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()

        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->

                            val seconds = millis / 1000
                            val minutes = seconds / 60
                            val hours = minutes / 60


                            val instant = kotlinx.datetime.Instant.fromEpochMilliseconds(millis)
                            val localDate = instant.toLocalDateTime(kotlinx.datetime.TimeZone.UTC).date

                            val dayStr = localDate.day.toString().padStart(2, '0')
                            val monthStr = localDate.month.number.toString().padStart(2, '0')
                            val yearStr = localDate.year.toString()

                            val dateString = "$dayStr/$monthStr/$yearStr"

                            onDateSelected(dateString)
                        }
                        onDismiss()
                    }
                ) {
                    Text(stringResource(Res.string.accept))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                title = {
                    Text(
                        text = stringResource(Res.string.select_birth_date),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            )
        }
    }
}

@Composable
fun OtpDialog(
    email: String,
    otpValue: String,
    onOtpChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    otpLength: Int = Constants.OTP_LENGTH,
    isLoading: Boolean = false
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(Res.string.verify_account),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(16.dp))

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

                Spacer(modifier = Modifier.height(24.dp))

                PinTextField(
                    value = otpValue,
                    onValueChange = onOtpChange,
                    length = otpLength
                )

                Spacer(modifier = Modifier.height(32.dp))

                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(40.dp))
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(Res.string.cancel))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onConfirm,
                            enabled = otpValue.length == otpLength,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(stringResource(Res.string.verify))
                        }
                    }
                }
            }
        }
    }
}
@Composable
fun IconPickerDialog(onIconSelected: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Select Icon",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
        },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.height(350.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(allProjectCategories) { (type, res) ->
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                            .clickable { onIconSelected(type) },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(res),
                            contentDescription = type,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
        }
    )
}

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
    "general" to Res.drawable.ic_project_two_people
)



// =========================================================================
// PREVIEWS DE DIÁLOGOS
// =========================================================================

@Preview(name = "Date Dialog", showBackground = true)
@Composable
private fun DateDialogPreview() {
    DiviShareTheme {
        DateDialog(
            showDatePicker = true,
            onDateSelected = {},
            onDismiss = {}
        )
    }
}


@Preview(name = "Date Dialog", showBackground = true)
@Composable
private fun IconPickerDialogPreview() {
    DiviShareTheme {
        IconPickerDialog(
            onIconSelected = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "OTP Dialog - Normal", showBackground = true)
@Composable
private fun OtpDialogPreview() {
    DiviShareTheme {
        OtpDialog(
            email = "hola@divishare.com",
            otpValue = "2414",
            onOtpChange = {},
            onConfirm = {},
            onDismiss = {},
            isLoading = false
        )
    }
}

@Preview(name = "OTP Dialog - Loading", showBackground = true)
@Composable
private fun OtpDialogLoadingPreview() {
    DiviShareTheme {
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
package com.jrb.divishare.presentation.component

import com.jrb.divishare.utils.Constants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.isValidEmail
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun Labeled(
    label: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onBackground,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = DiviShareDimens.SpacingMedium)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = textColor,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )
        content()
    }
}

@Composable
fun EmailTextField(
    value: String,
    onValueChange: (String) -> Unit,
    inverted: Boolean = false
) {
    val focusManager = LocalFocusManager.current
    val isError = value.isNotEmpty() && !isValidEmail(value)

    val bgColor = if (inverted) Color.White else MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
    val textColor = if (inverted) MaterialTheme.colorScheme.primary else Color.White
    val phColor = if (inverted) Color.LightGray else Color.White.copy(alpha = 0.8f)

    TextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        isError = isError,
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = bgColor,
            unfocusedContainerColor = bgColor,
            errorContainerColor = bgColor,
            focusedTextColor = textColor,
            unfocusedTextColor = textColor,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            errorIndicatorColor = MaterialTheme.colorScheme.error,
            unfocusedPlaceholderColor = phColor,
            focusedPlaceholderColor = phColor,
            cursorColor = textColor
        ),
        placeholder = { Text(stringResource(Res.string.email_placeholder)) },
        modifier = Modifier
            .fillMaxWidth()
            .height(DiviShareDimens.TextFieldHeight),
        keyboardOptions = KeyboardOptions.Default.copy(
            capitalization = KeyboardCapitalization.None,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = { focusManager.clearFocus() }
        )
    )
}
@Composable
fun PinTextField(
    value: String,
    onValueChange: (String) -> Unit,
    inverted: Boolean = false,
    length: Int = Constants.OTP_LENGTH
) {
    // Colores según el modo invertido
    val bgColor = if (inverted) Color.White else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
    val textColor = if (inverted) MaterialTheme.colorScheme.primary else Color.White
    val borderColor = if (inverted) MaterialTheme.colorScheme.primary else Color.White

    BasicTextField(
        value = value,
        onValueChange = { newValue ->
            if (newValue.length <= length && newValue.all { it.isDigit() }) {
                onValueChange(newValue)
            }
        },
        keyboardOptions = KeyboardOptions.Default.copy(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Next
        ),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                repeat(length) { index ->
                    val isFocused = value.length == index
                    val char = when {
                        index >= value.length -> ""
                        else -> value[index].toString()
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f) // Todos ocupan el mismo ancho
                            .aspectRatio(1f) // Forzamos a que sean cuadrados perfectos
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgColor)
                            .border(
                                width = if (isFocused) 2.dp else (-1).dp, // Borde solo si está enfocado
                                color = if (isFocused) borderColor else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = char,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = textColor,
                                fontSize = 24.sp
                            )
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun PasswordTextField(
    value: String,
    onValueChange: (String) -> Unit,
    error: Boolean = false,
    inverted: Boolean = false,
    placeholder: String = "********"
) {
    var passwordVisibility by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val bgColor = if (inverted) Color.White else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
    val textColor = if (inverted) MaterialTheme.colorScheme.primary else Color.White
    val phColor = if (inverted) Color.LightGray else Color.White.copy(alpha = 0.8f)
    val iconColor = if (inverted) MaterialTheme.colorScheme.primary else Color.White

    TextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        isError = error,
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        trailingIcon = {
            IconButton(onClick = { passwordVisibility = !passwordVisibility }) {
                Icon(
                    imageVector = if (passwordVisibility) vectorResource(Res.drawable.ic_open_eye)
                    else vectorResource(Res.drawable.ic_closed_eye),
                    contentDescription = null,
                    tint = iconColor
                )
            }
        },
        visualTransformation = if (passwordVisibility) VisualTransformation.None else PasswordVisualTransformation(),
        placeholder = { Text(placeholder) },
        colors = TextFieldDefaults.colors(
            focusedContainerColor = bgColor,
            unfocusedContainerColor = bgColor,
            errorContainerColor = bgColor,
            focusedTextColor = textColor,
            unfocusedTextColor = textColor,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            errorIndicatorColor = MaterialTheme.colorScheme.error,
            unfocusedPlaceholderColor = phColor,
            focusedPlaceholderColor = phColor,
            cursorColor = textColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(DiviShareDimens.TextFieldHeight),
        keyboardOptions = KeyboardOptions.Default.copy(
            capitalization = KeyboardCapitalization.None,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = { focusManager.clearFocus() }
        )
    )
}

@Composable
fun NameTextField(
    modifier: Modifier = Modifier.fillMaxWidth(),
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    val focusManager = LocalFocusManager.current
    val bgColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)

    TextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = bgColor,
            unfocusedContainerColor = bgColor,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            unfocusedPlaceholderColor = Color.White.copy(alpha = 0.8f),
            focusedPlaceholderColor = Color.White.copy(alpha = 0.6f),
            cursorColor = Color.White
        ),
        placeholder = { Text(placeholder) },
        modifier = modifier.height(DiviShareDimens.TextFieldHeight),
        keyboardOptions = KeyboardOptions.Default.copy(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next
        ),
        keyboardActions = KeyboardActions(
            onDone = { focusManager.clearFocus() }
        )
    )
}

@Composable
fun PhoneTextField(
    prefixValue: String,
    phoneValue: String,
    onPrefixChange: (String) -> Unit,
    onPhoneNumberChange: (String) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val bgColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)

    Row(
        modifier = Modifier.fillMaxWidth().height(DiviShareDimens.TextFieldHeight)
    ) {
        TextField(
            value = prefixValue,
            onValueChange = { newPrefix ->
                val filtered = newPrefix.filter { it.isDigit() || it == '+' }
                if (filtered.length <= 4) {
                    onPrefixChange(if (filtered.startsWith("+")) filtered else "+$filtered")
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = bgColor,
                unfocusedContainerColor = bgColor,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                unfocusedPlaceholderColor = Color.White.copy(alpha = 0.8f),
                cursorColor = Color.White
            ),
            placeholder = { Text(stringResource(Res.string.phone_prefix_placeholder)) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.width(70.dp).fillMaxHeight()
        )

        TextField(
            value = phoneValue, // Aquí ahora solo habrá números puros
            onValueChange = { newValue ->
                val digitsOnly = newValue.filter { it.isDigit() }
                if (digitsOnly.length <= 15) {
                    // Solo pasamos los números, sin espacios
                    onPhoneNumberChange(digitsOnly)
                }
            },
            // APLICAMOS LA MAGIA AQUÍ
            visualTransformation = PhoneVisualTransformation(),
            singleLine = true,
            shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = bgColor,
                unfocusedContainerColor = bgColor,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                unfocusedPlaceholderColor = Color.White.copy(alpha = 0.8f),
                cursorColor = Color.White
            ),
            placeholder = { Text(stringResource(Res.string.phone_number_placeholder)) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp).fillMaxHeight()
        )
    }
}

class PhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        // Añade un espacio cada 3 números solo visualmente
        var out = ""
        for (i in text.indices) {
            out += text[i]
            if ((i + 1) % 3 == 0 && i != text.lastIndex) {
                out += " "
            }
        }

        // Mapea la posición del cursor para que no salte al añadir los espacios visuales
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 0) return 0
                return offset + (offset - 1) / 3
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (offset <= 0) return 0
                return offset - offset / 4
            }
        }

        return TransformedText(AnnotatedString(out), offsetMapping)
    }
}

@Composable
fun DateBox(
    dateText: String,
    onClick: () -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DiviShareDimens.CornerRadius))
            .background(bgColor)
            .clickable { onClick() }
            .height(DiviShareDimens.TextFieldHeight)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val isEmpty = dateText.isEmpty()
        Text(
            text = dateText.ifEmpty { stringResource(Res.string.select_date) },
            style = TextStyle(
                color = if (isEmpty) Color.White.copy(alpha = 0.8f) else Color.White,
                fontSize = 16.sp
            )
        )
    }
}

@Composable
fun AmountTextField(
    value: String,
    onValueChange: (String) -> Unit,
    currencySymbol: String = "€"
) {
    val focusManager = LocalFocusManager.current
    val bgColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)

    TextField(
        value = value,
        onValueChange = { newValue ->
            if (newValue.matches(Regex("^\\d*[.,]?\\d{0,2}\$"))) {
                onValueChange(newValue.replace(',', '.'))
            }
        },
        singleLine = true,
        textStyle = TextStyle(
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        ),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = bgColor,
            unfocusedContainerColor = bgColor,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            unfocusedPlaceholderColor = Color.White.copy(alpha = 0.8f),
            cursorColor = Color.White
        ),
        placeholder = {
            Text(
                text = "0.00",
                style = TextStyle(fontSize = 32.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
            )
        },
        leadingIcon = {
            Text(
                text = currencySymbol,
                style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White),
                modifier = Modifier.padding(start = 16.dp)
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = { focusManager.clearFocus() }
        )
    )
}

// =========================================================================
// PREVIEWS
// =========================================================================
@Preview(showBackground = true)
@Composable
private fun TextFieldsPreview() {
    DiviShareTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surface)
                .padding(20.dp),
        ) {
            Labeled(label = "Email") {
                EmailTextField(value = "", onValueChange = {})
            }

            Labeled(label = "Password (Normal)") {
                PasswordTextField(value = "12356", onValueChange = {})
            }

            Labeled(label = "Password (Inverted)") {
                PasswordTextField(value = "12356", onValueChange = {}, inverted = true)
            }

            Labeled(label = "PIN Code") {
                PinTextField(value = "123", onValueChange = {})
            }

            Labeled(label = "Full Name") {
                NameTextField(value = "", onValueChange = {}, placeholder = "Example Name")
            }

            Labeled(label = "Mobile Number") {
                PhoneTextField(prefixValue = "+34", phoneValue = "", onPrefixChange = {}, onPhoneNumberChange = {})
            }

            Labeled(label = "Date Of Birth") {
                DateBox(dateText = "DD / MM / YYYY", onClick = {})
            }

            Labeled(label = "Amount") {
                AmountTextField(value = "", onValueChange = {})
            }
        }
    }
}
package com.jrb.divishare.presentation.component

import divishare.composeapp.generated.resources.pin_field_name
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.delay
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.Country
import com.jrb.divishare.domain.model.countryOf
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.Constants
import com.jrb.divishare.utils.isValidEmail
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.email_placeholder
import divishare.composeapp.generated.resources.ic_closed_eye
import divishare.composeapp.generated.resources.ic_open_eye
import divishare.composeapp.generated.resources.password_placeholder
import divishare.composeapp.generated.resources.password_visibility_toggle_desc
import divishare.composeapp.generated.resources.phone_number_placeholder
import divishare.composeapp.generated.resources.select_date
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private val PREFIX_BOX_WIDTH = 110.dp
private const val PHONE_MAX_LENGTH = 15
private const val PHONE_GROUP_SIZE = 3
private const val ECHO_GRACE_MS = 100L

/**
 * The text of a field, kept by the field itself. The screen state comes back through the view model a moment after
 * each key, and a field that waits for it makes iOS put the cursor before the first letter. If the screen ends up
 * with a different text (it refused or changed the input), the field follows it.
 */
@Composable
internal fun rememberFieldValue(value: String): MutableState<TextFieldValue> {
    val field = remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    LaunchedEffect(value, field.value.text) {
        if (field.value.text != value) {
            delay(ECHO_GRACE_MS)
            if (field.value.text != value) field.value = TextFieldValue(value, TextRange(value.length))
        }
    }
    return field
}

/** Takes what was typed and tells the screen only when the text changed, not when just the cursor moved. */
internal fun MutableState<TextFieldValue>.edit(typed: TextFieldValue, onTextChange: (String) -> Unit) {
    val changed = typed.text != value.text
    value = typed
    if (changed) onTextChange(typed.text)
}

// Enter moves to the next field or, when there is none, closes the keyboard
internal fun FocusManager.moveOnOrClear() {
    if (!moveFocus(FocusDirection.Next)) clearFocus()
}

internal val AmountRegex = Regex("^\\d*[.,]?\\d{0,2}\$")
private val FieldShape = RoundedCornerShape(DiviShareDimens.CornerRadius)
private val PinCellShape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall)

@Composable
private fun fieldContainerColor(inverted: Boolean): Color =
    if (inverted) MaterialTheme.colorScheme.surfaceContainerLowest
    else MaterialTheme.colorScheme.primaryContainer

@Composable
private fun fieldContentColor(inverted: Boolean): Color =
    if (inverted) MaterialTheme.colorScheme.onSurface
    else MaterialTheme.colorScheme.onPrimaryContainer

@Composable
private fun diviTextFieldColors(inverted: Boolean): TextFieldColors {
    val container = fieldContainerColor(inverted)
    val content = fieldContentColor(inverted)
    val placeholder = content.copy(alpha = 0.6f)
    val error = MaterialTheme.colorScheme.error

    return TextFieldDefaults.colors(
        focusedContainerColor = container,
        unfocusedContainerColor = container,
        errorContainerColor = container,
        focusedTextColor = content,
        unfocusedTextColor = content,
        errorTextColor = content,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        errorIndicatorColor = error,
        focusedPlaceholderColor = placeholder,
        unfocusedPlaceholderColor = placeholder,
        errorPlaceholderColor = placeholder,
        focusedLeadingIconColor = content,
        unfocusedLeadingIconColor = content,
        errorLeadingIconColor = content,
        focusedTrailingIconColor = content,
        unfocusedTrailingIconColor = content,
        errorTrailingIconColor = content,
        cursorColor = content,
        errorCursorColor = error
    )
}

@Composable
private fun DiviTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = DiviShareDimens.TextFieldHeight),
    inverted: Boolean = false,
    isError: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    onDone: (() -> Unit)? = null
) {
    val focusManager = LocalFocusManager.current
    val field = rememberFieldValue(value)

    TextField(
        value = field.value,
        onValueChange = { field.edit(it, onValueChange) },
        modifier = modifier.fieldName(LocalFieldName.current ?: placeholder),
        singleLine = true,
        isError = isError,
        textStyle = textStyle,
        shape = FieldShape,
        colors = diviTextFieldColors(inverted),
        placeholder = { Text(text = placeholder, style = textStyle, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth()) },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = KeyboardActions(
            onDone = {
                focusManager.clearFocus()
                onDone?.invoke()
            },
            onNext = { focusManager.moveOnOrClear() }
        )
    )
}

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
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(
                start = DiviShareDimens.SpacingExtraSmall,
                bottom = DiviShareDimens.SpacingExtraSmall
            )
        )
        CompositionLocalProvider(LocalFieldName provides label, content = content)
    }
}

@Composable
fun EmailTextField(
    value: String,
    onValueChange: (String) -> Unit,
    inverted: Boolean = false
) {
    DiviTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = stringResource(Res.string.email_placeholder),
        inverted = inverted,
        isError = value.isNotEmpty() && !isValidEmail(value),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Done
        )
    )
}

@Composable
fun PasswordTextField(
    value: String,
    onValueChange: (String) -> Unit,
    error: Boolean = false,
    inverted: Boolean = false,
    placeholder: String = stringResource(Res.string.password_placeholder),
    // For the last field of a form: the key that closes the keyboard also sends it
    onDone: (() -> Unit)? = null
) {
    var passwordVisibility by remember { mutableStateOf(false) }

    DiviTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        inverted = inverted,
        isError = error,
        visualTransformation = if (passwordVisibility) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { passwordVisibility = !passwordVisibility }) {
                Icon(
                    imageVector = vectorResource(
                        if (passwordVisibility) Res.drawable.ic_open_eye else Res.drawable.ic_closed_eye
                    ),
                    contentDescription = stringResource(Res.string.password_visibility_toggle_desc)
                )
            }
        },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        ),
        onDone = onDone
    )
}

@Composable
fun NameTextField(
    modifier: Modifier = Modifier.fillMaxWidth(),
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    trailingContent: @Composable (() -> Unit)? = null
) {
    DiviTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        modifier = modifier.heightIn(min = DiviShareDimens.TextFieldHeight),
        trailingIcon = trailingContent,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next
        )
    )
}

@Composable
fun PhoneTextField(
    country: Country,
    phoneValue: String,
    onCountryChange: (Country) -> Unit,
    onPhoneNumberChange: (String) -> Unit
) {
    val phoneTransformation = remember { PhoneVisualTransformation() }
    var showCountries by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = DiviShareDimens.TextFieldHeight)
    ) {
        Surface(
            onClick = { showCountries = true },
            modifier = Modifier
                .width(PREFIX_BOX_WIDTH)
                .fillMaxHeight(),
            shape = FieldShape,
            color = fieldContainerColor(inverted = false),
            contentColor = fieldContentColor(inverted = false)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraSmall)) {
                    FlagIcon(isoCode = country.isoCode)
                    Text(text = country.dialPrefix, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        DiviTextField(
            value = phoneValue,
            onValueChange = { newValue ->
                val digitsOnly = newValue.filter { it.isDigit() }
                if (digitsOnly.length <= PHONE_MAX_LENGTH) onPhoneNumberChange(digitsOnly)
            },
            placeholder = stringResource(Res.string.phone_number_placeholder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = DiviShareDimens.SpacingSmall)
                .fillMaxHeight(),
            visualTransformation = phoneTransformation,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done)
        )
    }

    if (showCountries) {
        CountryPickerSheet(
            onSelect = {
                onCountryChange(it)
                showCountries = false
            },
            onDismiss = { showCountries = false }
        )
    }
}

// Groups digits visually in blocks of 3 while the stored value stays digits-only
class PhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val formatted = text.text.chunked(PHONE_GROUP_SIZE).joinToString(" ")

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                if (offset <= 0) 0 else offset + (offset - 1) / PHONE_GROUP_SIZE

            override fun transformedToOriginal(offset: Int): Int =
                if (offset <= 0) 0 else offset - offset / (PHONE_GROUP_SIZE + 1)
        }

        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

@Composable
fun PinTextField(
    value: String,
    onValueChange: (String) -> Unit,
    inverted: Boolean = false,
    length: Int = Constants.OTP_LENGTH,
    shakeTrigger: Int = 0
) {
    val container = fieldContainerColor(inverted)
    val content = fieldContentColor(inverted)
    val focusBorderColor = MaterialTheme.colorScheme.primary
    val focus = remember { FocusRequester() }

    // There is nothing else to do while a code is awaited: it can be typed without touching the boxes first
    LaunchedEffect(Unit) {
        withFrameNanos { }
        focus.requestFocus()
    }

    BasicTextField(
        value = value,
        // A code copied from the email may bring spaces around it or in the middle
        onValueChange = { newValue -> onValueChange(newValue.filter { it in '0'..'9' }.take(length)) },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Next
        ),
        modifier = Modifier.fillMaxWidth().focusRequester(focus).shake(shakeTrigger).fieldName(LocalFieldName.current ?: stringResource(Res.string.pin_field_name)),
        decorationBox = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall),
                modifier = Modifier.fillMaxWidth()
            ) {
                repeat(length) { index ->
                    val isFocused = value.length == index

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .background(container, PinCellShape)
                            .then(
                                if (isFocused) Modifier.border(2.dp, focusBorderColor, PinCellShape)
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = value.getOrNull(index)?.toString().orEmpty(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = content
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun DateBox(
    dateText: String,
    onClick: () -> Unit
) {
    val isEmpty = dateText.isEmpty()

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = DiviShareDimens.TextFieldHeight),
        shape = FieldShape,
        color = fieldContainerColor(inverted = false),
        contentColor = fieldContentColor(inverted = false)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingMedium),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = dateText.ifEmpty { stringResource(Res.string.select_date) },
                style = MaterialTheme.typography.bodyLarge,
                color = fieldContentColor(inverted = false).copy(alpha = if (isEmpty) 0.6f else 1f)
            )
        }
    }
}

@Preview(showBackground = true, name = "Text fields")
@Composable
private fun TextFieldsPreview() {
    PreviewSurface {
        Labeled(label = "Email") { EmailTextField(value = "", onValueChange = {}) }
        Labeled(label = "Password") { PasswordTextField(value = "12356", onValueChange = {}) }
        Labeled(label = "PIN Code") { PinTextField(value = "123", onValueChange = {}) }
        Labeled(label = "Full Name") {
            NameTextField(value = "", onValueChange = {}, placeholder = "Example Name")
        }
        Labeled(label = "Mobile Number") {
            PhoneTextField(country = countryOf("ES"), phoneValue = "", onCountryChange = {}, onPhoneNumberChange = {})
        }
        Labeled(label = "Date Of Birth") { DateBox(dateText = "", onClick = {}) }
    }
}

@Preview(showBackground = true, name = "Inverted fields")
@Composable
private fun InvertedTextFieldsPreview() {
    PreviewSurface {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primary, FieldShape)
                .padding(DiviShareDimens.SpacingMedium),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            EmailTextField(value = "", onValueChange = {}, inverted = true)
            PasswordTextField(value = "12356", onValueChange = {}, inverted = true)
            PinTextField(value = "12", onValueChange = {}, inverted = true)
        }
    }
}
package com.jrb.divishare.presentation.component

import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp

// Fixed palette (not themed) so a person gets the same color on every device and in light or dark mode.
// All of them keep white text readable.
private val AvatarColors = listOf(
    Color(0xFF00796B),
    Color(0xFF1565C0),
    Color(0xFF6A1B9A),
    Color(0xFFAD1457),
    Color(0xFFBF360C),
    Color(0xFF2E7D32),
    Color(0xFF4527A0),
    Color(0xFF00838F),
    Color(0xFF6D4C41),
    Color(0xFF455A64),
    Color(0xFFC62828)
)

private const val INITIAL_FALLBACK = "?"
private const val INITIAL_TEXT_RATIO = 0.45f

/** String.hashCode is specified by Kotlin, so the same key gives the same color on every platform. */
fun avatarColorFor(key: String): Color =
    AvatarColors[(key.hashCode() and Int.MAX_VALUE) % AvatarColors.size]

fun initialOf(name: String): String =
    name.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: INITIAL_FALLBACK

/** Initial letter over a color picked from [colorKey] (use the user or member id, which never changes). */
@Composable
fun InitialAvatar(
    name: String,
    colorKey: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .background(avatarColorFor(colorKey), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initialOf(name),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = (size * INITIAL_TEXT_RATIO).asLetters(), lineHeight = TextUnit.Unspecified),
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}


/**
 * The person's picture over their initial: the initial shows while the picture loads, offline or when there is none.
 * [photo] is the bytes of a local copy or the URL of a remote picture.
 */
@Composable
fun ProfileAvatar(
    name: String,
    colorKey: String,
    size: Dp,
    photo: Any?,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        InitialAvatar(name = name, colorKey = colorKey, size = size)
        if (photo != null) {
            AsyncImage(
                model = photo,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size).clip(CircleShape)
            )
        }
    }
}

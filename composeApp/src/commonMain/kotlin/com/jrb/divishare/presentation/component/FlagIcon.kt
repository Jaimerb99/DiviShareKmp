package com.jrb.divishare.presentation.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.jrb.divishare.domain.model.flagEmoji
import com.jrb.divishare.platform.supportsFlagEmoji

private val FlagWidth = 28.dp
private const val FLAG_ASPECT = 0.75f
private val FlagCorner = 3.dp
private const val FLAG_IMAGE_URL = "https://flagcdn.com/w80/"

/** The flag of a country: the emoji where the system draws it, a picture where it does not, with the ISO code while it loads. */
@Composable
fun FlagIcon(isoCode: String, modifier: Modifier = Modifier, width: Dp = FlagWidth) {
    if (supportsFlagEmoji()) {
        Text(text = flagEmoji(isoCode), style = MaterialTheme.typography.titleMedium, modifier = modifier)
        return
    }
    Box(
        modifier = modifier.width(width).height(width * FLAG_ASPECT).clip(RoundedCornerShape(FlagCorner)),
        contentAlignment = Alignment.Center
    ) {
        Text(text = isoCode.uppercase(), style = MaterialTheme.typography.labelSmall)
        AsyncImage(
            model = FLAG_IMAGE_URL + isoCode.lowercase() + ".png",
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(width).height(width * FLAG_ASPECT)
        )
    }
}

/** For places that only take text: the emoji where it is drawn, the ISO code where it is not. */
fun flagOrCode(isoCode: String): String = if (supportsFlagEmoji()) flagEmoji(isoCode) else isoCode.uppercase()

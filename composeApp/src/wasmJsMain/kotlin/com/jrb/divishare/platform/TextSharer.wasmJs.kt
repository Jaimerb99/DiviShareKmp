package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberTextSharer(): TextSharer = remember { TextSharer { text -> shareText(text) } }

// The share sheet of a phone; on a computer it is usually missing or of little use, and there WhatsApp opens in another tab
@JsFun(
    """(text) => {
        const isPhone = matchMedia('(pointer: coarse)').matches;
        if (isPhone && navigator.share) navigator.share({ text: text }).catch(() => {});
        else window.open('https://wa.me/?text=' + encodeURIComponent(text), '_blank', 'noopener');
    }"""
)
private external fun shareText(text: String)

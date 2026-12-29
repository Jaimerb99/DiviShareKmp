package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
@Composable
actual fun rememberFileSaver(): FileSaver = remember {
    FileSaver { file -> downloadFile(file.name, file.mimeType, Base64.encode(file.bytes)) }
}

// The bytes cross to JavaScript as base64 text, and the browser downloads them as any other file
@JsFun(
    """(name, mimeType, base64) => {
        const binary = atob(base64);
        const bytes = new Uint8Array(binary.length);
        for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
        const url = URL.createObjectURL(new Blob([bytes], { type: mimeType }));
        const link = document.createElement('a');
        link.href = url;
        link.download = name;
        document.body.appendChild(link);
        link.click();
        link.remove();
        setTimeout(() => URL.revokeObjectURL(url), 60000);
    }"""
)
private external fun downloadFile(name: String, mimeType: String, base64: String)

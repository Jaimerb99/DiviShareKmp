package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import org.khronos.webgl.Int8Array
import org.khronos.webgl.toByteArray

@Composable
actual fun rememberFilePicker(onPicked: (PickedFile) -> Unit): () -> Unit {
    val currentCallback by rememberUpdatedState(onPicked)
    return remember { { chooseFile { name, bytes -> currentCallback(PickedFile(name.toString(), bytes.toByteArray())) } } }
}

// It must run inside a click, or the browser does not open the chooser
@JsFun(
    """(onChosen) => {
        const input = document.createElement('input');
        input.type = 'file';
        input.accept = '.csv,text/csv,text/plain';
        input.onchange = () => {
            const file = input.files && input.files[0];
            if (file) file.arrayBuffer().then((bytes) => onChosen(file.name, new Int8Array(bytes)));
        };
        input.click();
    }"""
)
private external fun chooseFile(onChosen: (JsString, Int8Array) -> Unit)

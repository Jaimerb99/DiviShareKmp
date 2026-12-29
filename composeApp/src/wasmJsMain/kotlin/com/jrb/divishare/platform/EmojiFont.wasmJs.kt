package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import org.khronos.webgl.Int8Array
import org.khronos.webgl.toByteArray
import kotlin.coroutines.resume

/**
 * The app is drawn without the fonts of the device, and its own have no emoji: a group called "Playa 🏖" would show an empty
 * box. The font (emoji.ttf: Noto Color Emoji without the combined ones, SIL Open Font License) weighs 3 MB, so it is only
 * downloaded the first time there is an emoji on the screen.
 */
@Composable
fun WithEmoji(content: @Composable () -> Unit) {
    val fonts = LocalFontFamilyResolver.current
    val density = LocalDensity.current
    var isLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(fonts) {
        val font = suspendCancellableCoroutine { waiting -> onFirstEmoji { if (waiting.isActive) waiting.resume(it) } }
        try {
            fonts.preload(FontFamily(Font("NotoColorEmoji", font.toByteArray())))
            isLoaded = true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The boxes stay, and everything else works
        }
    }

    // What was already written keeps its boxes until it is measured again: a change of size nobody can see makes it happen
    CompositionLocalProvider(
        LocalDensity provides if (isLoaded) Density(density.density, density.fontScale * 1.00001f) else density,
        content = content
    )
}

// Looks at the texts the app gives to screen readers, which are all of those on the screen, and at what is being typed.
// The font is kept apart from the files of the service worker (sw.js), which are downloaded whether they are used or not
@JsFun(
    """(onFont) => {
        const emoji = /(?![©®™])\p{Extended_Pictographic}|[\u{1F1E6}-\u{1F1FF}]/u;
        const watched = new Set();
        let isLoading = false;
        const load = async () => {
            if (isLoading) return;
            isLoading = true;
            try {
                const cache = window.caches ? await caches.open('divishare-emoji-1').catch(() => null) : null;
                let answer = cache ? await cache.match('emoji.ttf') : null;
                if (!answer) {
                    answer = await fetch('emoji.ttf');
                    if (!answer.ok) throw new Error(String(answer.status));
                    if (cache) await cache.put('emoji.ttf', answer.clone()).catch(() => {});
                }
                const font = new Int8Array(await answer.arrayBuffer());
                observer.disconnect();
                document.removeEventListener('input', typed, true);
                onFont(font);
            } catch (e) {
                // Without a connection: the next emoji tries again
                setTimeout(() => { isLoading = false; }, 10000);
            }
        };
        const look = (text) => { if (text && emoji.test(text)) load(); };
        const typed = (event) => {
            const field = event.composedPath()[0];
            look(event.data || (field && field.value));
        };
        const watch = (root) => {
            if (watched.has(root)) return;
            watched.add(root);
            observer.observe(root, { childList: true, subtree: true, characterData: true, attributes: true, attributeFilter: ['aria-label'] });
            visit(root);
        };
        const visit = (node) => {
            if (node.nodeType === 3) { look(node.data); return; }
            if (node.nodeName === 'STYLE' || node.nodeName === 'SCRIPT') return;
            if (node.getAttribute) look(node.getAttribute('aria-label'));
            if (node.shadowRoot) watch(node.shadowRoot);
            node.childNodes.forEach(visit);
        };
        const observer = new MutationObserver((changes) => {
            for (const change of changes) {
                if (change.type === 'childList') change.addedNodes.forEach(visit); else visit(change.target);
            }
        });
        document.addEventListener('input', typed, true);
        watch(document.body);
        // Whoever needed it once will need it again, and it is already here
        if (window.caches) caches.has('divishare-emoji-1').then((isHere) => { if (isHere) load(); }).catch(() => {});
    }"""
)
private external fun onFirstEmoji(onFont: (Int8Array) -> Unit)

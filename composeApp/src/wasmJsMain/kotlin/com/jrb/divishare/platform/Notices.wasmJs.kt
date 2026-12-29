package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import kotlin.js.Promise
import kotlinx.coroutines.await

actual fun createPushGateway(): PushGateway? = if (pushState() == "unsupported") null else BrowserPush

/** Web Push: the service worker (sw.js) shows what arrives, with the app open or closed. */
private object BrowserPush : PushGateway {

    override val permission: PushPermission
        get() = when (pushState()) {
            "granted" -> PushPermission.GRANTED
            "denied" -> PushPermission.DENIED
            "install" -> PushPermission.NEEDS_INSTALL
            else -> PushPermission.NOT_ASKED
        }

    override suspend fun address(serverKey: String, ask: Boolean): PushAddress? {
        val labels = if (ask) AskLabels.current else null
        // Three lines: the address and the two keys of the browser. Empty when there is none, because a null inside a promise
        // breaks await and nobody would ever get an answer
        val parts = subscribe(serverKey, ask, labels?.title.orEmpty(), labels?.accept.orEmpty(), labels?.cancel.orEmpty()).await<JsString>()
            .toString().split("\n")
        if (parts.size < 3) return null
        return PushAddress(parts[0], parts[1], parts[2])
    }

    override suspend fun forget() {
        unsubscribe().await<JsString>()
    }
}

/** The words of the question that Safari needs (see [subscribe]). */
private class AskLabels(val title: String, val accept: String, val cancel: String) {
    companion object {
        val current: AskLabels
            get() = if (deviceLanguageTag().startsWith("es")) AskLabels("¿Quieres que DiviShare te avise?", "Permitir avisos", "Ahora no")
            else AskLabels("Let DiviShare notify you?", "Allow notifications", "Not now")
    }
}

@JsFun(
    """() => {
        const apple = /iPhone|iPad|iPod/.test(navigator.userAgent) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
        const installed = matchMedia('(display-mode: standalone)').matches || navigator.standalone === true;
        if (apple && !installed) return 'install';
        if (!('serviceWorker' in navigator) || !('PushManager' in window) || !('Notification' in window)) return 'unsupported';
        return Notification.permission;
    }"""
)
private external fun pushState(): String

// Safari only asks when the permission is requested inside the tap on a real button of the page, and the buttons of the app are
// drawn on a canvas. So there the question comes first in a small dialog of the page, with a button of its own
@JsFun(
    """async (serverKey, ask, title, accept, cancel) => {
        const request = () => Notification.requestPermission();
        const isSafari = /AppleWebKit/.test(navigator.userAgent) && !/Chrome|Chromium|Edg/.test(navigator.userAgent);
        if (Notification.permission !== 'granted') {
            if (!ask) return '';
            const answer = !isSafari ? await request() : await new Promise((done) => {
                const dialog = document.createElement('dialog');
                dialog.style.cssText = 'border:0;border-radius:26px;padding:24px;max-width:320px;font:600 18px system-ui;text-align:center;background:#F8FCFA;color:#1B2B26';
                const text = document.createElement('p');
                text.style.margin = '0 0 20px';
                text.textContent = title;
                const button = (label, background, color) => {
                    const it = document.createElement('button');
                    it.textContent = label;
                    it.style.cssText = 'display:block;width:100%;min-height:52px;border:0;border-radius:16px;margin-top:8px;font:600 16px system-ui;background:' + background + ';color:' + color;
                    return it;
                };
                const yes = button(accept, '#1F6F5C', '#FFFFFF');
                const no = button(cancel, 'transparent', '#1F6F5C');
                const close = (value) => { dialog.close(); dialog.remove(); done(value); };
                yes.onclick = () => { request().then(close, () => close('default')); };
                no.onclick = () => close('default');
                dialog.oncancel = () => close('default');
                dialog.append(text, yes, no);
                document.body.append(dialog);
                dialog.showModal();
            });
            if (answer !== 'granted') return '';
        }
        const registration = await navigator.serviceWorker.ready;
        const raw = atob(serverKey.replace(/-/g, '+').replace(/_/g, '/'));
        const key = Uint8Array.from(raw, (letter) => letter.charCodeAt(0));
        let subscription = await registration.pushManager.getSubscription();
        // Made with another key of the server: it no longer works
        const current = subscription && subscription.options.applicationServerKey;
        if (current && !new Uint8Array(current).every((value, i) => value === key[i])) {
            await subscription.unsubscribe();
            subscription = null;
        }
        if (!subscription) subscription = await registration.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: key });
        const keys = subscription.toJSON().keys;
        return subscription.endpoint + String.fromCharCode(10) + keys.p256dh + String.fromCharCode(10) + keys.auth;
    }"""
)
private external fun subscribe(serverKey: String, ask: Boolean, title: String, accept: String, cancel: String): Promise<JsString>

@JsFun(
    """async () => {
        const registration = await navigator.serviceWorker.getRegistration();
        const subscription = registration && registration.pushManager && await registration.pushManager.getSubscription();
        if (subscription) await subscription.unsubscribe();
        return '';
    }"""
)
private external fun unsubscribe(): Promise<JsString>

/** The browser asks when the address is requested ([subscribe]). */
@Composable
actual fun rememberNoticePermission(onResult: (Boolean) -> Unit): () -> Unit = { onResult(true) }

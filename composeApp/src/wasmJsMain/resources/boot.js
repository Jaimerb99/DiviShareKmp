// Starts the page. It is a file and not part of index.html because the Content-Security-Policy (deploy/Caddyfile.example)
// forbids scripts written inside the page, which is how foreign ones usually get in

// What an invitation or a notification asks to open: in the address when it starts the app, in a message when the app was already
// open. The app reads it (main.kt). It waits in the tab while the person goes to sign in with Google
window.divishareLinks = [sessionStorage.getItem("divishare-link"), location.search].filter((link) => link);
sessionStorage.removeItem("divishare-link");
if (location.search) history.replaceState(history.state, "", location.pathname);
if ("serviceWorker" in navigator) navigator.serviceWorker.addEventListener("message", (event) => {
    if (event.data && event.data.open) window.divishareLinks.push(new URL(event.data.open).search);
});

function say(text) {
    const label = document.getElementById("loading-text");
    if (label) label.textContent = text;
}

function start() {
    // The smallest WebAssembly with garbage collection, which is what Kotlin needs
    const module = new Uint8Array([0, 97, 115, 109, 1, 0, 0, 0, 1, 5, 1, 95, 1, 120, 0]);
    if (!window.WebAssembly || !WebAssembly.validate(module)) {
        say("Este navegador es demasiado antiguo. Actualiza el iPhone a iOS 18.2 o posterior, o usa una versión reciente de Chrome, Edge o Firefox.");
        return;
    }
    // The file name must match outputFileName in composeApp/build.gradle.kts
    const script = document.createElement("script");
    script.src = "composeApp.js";
    script.onerror = () => say("No se ha podido cargar. Comprueba la conexión y vuelve a abrir la app.");
    document.head.appendChild(script);
}

/** True when a version downloaded earlier takes over: the page has to load again to use it. */
async function takeNewVersion() {
    const registration = await navigator.serviceWorker.getRegistration();
    if (!registration || !registration.waiting || !navigator.serviceWorker.controller) return false;
    return new Promise((done) => {
        navigator.serviceWorker.addEventListener("controllerchange", () => done(true), { once: true });
        registration.waiting.postMessage("activate");
        // Whatever goes wrong, the version that is there opens
        setTimeout(() => done(false), 3000);
    });
}

async function keepUpToDate() {
    const registration = await navigator.serviceWorker.register("sw.js", { updateViaCache: "none" });
    let checked = Date.now();
    // An installed app can stay open for days
    document.addEventListener("visibilitychange", () => {
        if (document.visibilityState !== "visible" || Date.now() - checked < 3600000) return;
        checked = Date.now();
        registration.update().catch(() => {});
    });
}

(async () => {
    if (!("serviceWorker" in navigator)) return start();
    try {
        if (await takeNewVersion()) return location.reload();
    } catch (error) {
        console.warn(error);
    }
    start();
    // Installed, the changes not sent yet must outlive a full phone. In a tab some browsers would ask, so it is left alone
    if (matchMedia("(display-mode: standalone)").matches && navigator.storage?.persist) navigator.storage.persist().catch(() => {});
    keepUpToDate().catch((error) => console.warn(error));
})();

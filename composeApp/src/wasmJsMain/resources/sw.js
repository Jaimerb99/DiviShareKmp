// Service worker: keeps the files of the app on the device, so it opens without a connection once it has been opened with one.
// It never touches the API: expenses, sessions and pictures go to the server as always.
// It also shows the notifications, which arrive with the app closed.

// [path, hash of the content] of each file. Gradle writes it when it builds the site (composeApp/build.gradle.kts).
// Empty while developing, and then this worker does nothing
const FILES = [];

const CACHE = "divishare-files";
const scope = self.registration.scope;
// Hosts redirect /index.html to /, and a page cannot be served from a redirected answer
const addressOf = (path) => new URL(path === "index.html" ? "./" : path, scope).href;
// The hash goes in the key: a file that does not change between versions is not downloaded again
const files = new Map(FILES.map(([path, hash]) => [addressOf(path), addressOf(path) + "?v=" + hash]));

self.addEventListener("install", (event) => {
    // While developing there are no files to mix: the last worker takes over at once
    if (FILES.length === 0) self.skipWaiting();
    event.waitUntil(download());
});

async function download() {
    const cache = await caches.open(CACHE);
    for (const [address, key] of files) {
        if (await cache.match(key, { ignoreVary: true })) continue;
        const response = await fetch(address, { cache: "no-cache" });
        // The version is only used whole. What did arrive stays, so the next attempt goes on from here
        if (!response.ok || response.redirected) throw new Error("Cannot keep " + address + ": " + response.status);
        await cache.put(key, response);
    }
}

self.addEventListener("activate", (event) => event.waitUntil(tidy()));

async function tidy() {
    const cache = await caches.open(CACHE);
    const wanted = new Set(files.values());
    for (const request of await cache.keys()) if (!wanted.has(request.url)) await cache.delete(request);
    await self.clients.claim();
}

// A new version waits until the app starts again (index.html asks for it): changing the files of an app that is open would
// mix two versions
self.addEventListener("message", (event) => {
    if (event.data === "activate") self.skipWaiting();
});

self.addEventListener("fetch", (event) => {
    if (event.request.method !== "GET") return;
    const url = new URL(event.request.url);
    url.search = "";
    url.hash = "";
    const key = files.get(url.href === new URL("index.html", scope).href ? scope : url.href);
    if (!key) return;
    event.respondWith(
        caches.open(CACHE).then((cache) => cache.match(key, { ignoreVary: true })).then((kept) => kept || fetch(event.request))
    );
});

// ---------------------------------------------------------------------------------------------- notifications
// The server sends { title, body, url, tag } (notifications/PushChannel.kt of the backend), encrypted for this browser

self.addEventListener("push", (event) => {
    let notice = {};
    try {
        notice = event.data.json();
    } catch (error) {
        // Safari takes the permission away from a site that receives something and shows nothing
    }
    event.waitUntil(self.registration.showNotification(notice.title || "DiviShare", {
        body: notice.body || "",
        icon: "icon-192.png",
        badge: "badge-96.png",
        tag: notice.tag || undefined,
        renotify: !!notice.tag,
        data: { url: notice.url || "./" },
    }));
});

self.addEventListener("notificationclick", (event) => {
    event.notification.close();
    const url = new URL(event.notification.data.url, scope);
    if (url.origin === self.location.origin) event.waitUntil(open(url.href));
});

/** Goes to the app that is already open, or opens it. */
async function open(url) {
    const windows = await self.clients.matchAll({ type: "window", includeUncontrolled: true });
    const app = windows.find((client) => client.url.startsWith(scope));
    if (!app) return self.clients.openWindow(url);
    app.postMessage({ open: url });
    return app.focus();
}

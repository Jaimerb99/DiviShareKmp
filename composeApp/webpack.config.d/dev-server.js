// Settings of the development server (./gradlew :composeApp:wasmJsBrowserDevelopmentRun)

config.devServer = config.devServer || {};

// 8080 is where the backend runs, so the page uses 8081. The backend must allow this origin (CORS_ALLOWED_ORIGINS).
config.devServer.port = 8081;

// SQLite WebAssembly keeps the database in the private file system of the site, and the browser only allows that in
// pages isolated from other origins: these two headers isolate it. A production host must send them as well.
config.devServer.headers = Object.assign({}, config.devServer.headers, {
    "Cross-Origin-Opener-Policy": "same-origin",
    "Cross-Origin-Embedder-Policy": "require-corp"
});

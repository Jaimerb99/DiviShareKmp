# Versión web

DiviShare en el navegador es la **misma app** (Compose Multiplatform sobre WebAssembly): mismas pantallas, ViewModels y sincronización. Solo cambian las piezas de `composeApp/src/wasmJsMain/`.

Navegadores: Chrome y Edge 119+, Firefox 120+, Safari 18.2+. Compose para web es **Beta**.

## Probarla en tu ordenador

Con el backend arrancado (`./gradlew run` en `divishare_backend`):

```bash
./gradlew :composeApp:wasmJsBrowserDevelopmentRun -PapiEnvironment=local
```

Abre **http://localhost:8081**. La primera vez descarga Node.js y tarda varios minutos.

## Publicarla en tu servidor

Solo la primera vez:

1. **Dirección.** En [duckdns.org](https://www.duckdns.org) crea `divishare-app` con la IP del servidor.
2. **Carpeta**, en el servidor:
   ```bash
   sudo mkdir -p /var/www/divishare-app && sudo chown ubuntu:ubuntu /var/www/divishare-app
   ```
3. **Caddy.** Copia `/etc/caddy/Caddyfile` por si acaso, añade **al final** el bloque de `deploy/Caddyfile.example` y ejecuta:
   ```bash
   sudo caddy validate --config /etc/caddy/Caddyfile --adapter caddyfile && sudo systemctl reload caddy
   ```
4. **Permiso en la API.** En el `.env` del backend pon `CORS_ALLOWED_ORIGINS=https://divishare-app.duckdns.org` y ejecuta `docker compose up -d --no-deps api`.

Cada versión, desde tu ordenador:

```bash
./scripts/deploy-web.sh ubuntu@IP_DEL_SERVIDOR https://divishare-app.duckdns.org
```

Compila, sube los archivos y comprueba las cabeceras y el permiso. La versión nueva se estrena la siguiente vez que se abre la app.

## Qué cambia en el navegador

| Pieza | Android, iOS, escritorio | Navegador |
|:--|:--|:--|
| Base de datos | Room con SQLite nativo | Room con SQLite en un *worker*, guardado en el almacenamiento privado del sitio (OPFS) |
| Preferencias y sesión | DataStore en un archivo | DataStore en `localStorage` |
| Fotos | Galería y cámara | Selector de archivos; en el móvil también ofrece la cámara |
| Contactos | Agenda del teléfono | No disponible |
| Avisos en directo | Token en la cabecera | Un vale de un solo uso (`POST /live/ticket`) y `/live/web?ticket=…` |
| Sincronización en segundo plano | Sí | Solo con la página abierta |
| Avisos con la app cerrada | Android pregunta al servidor cada 15 minutos o más | Llegan al momento (Web Push). En iPhone, solo con la web añadida a la pantalla de inicio |

- **Los tokens quedan en `localStorage`.** Los protege la `Content-Security-Policy` del bloque de Caddy: no la quites ni cargues scripts de terceros.
- **Es instalable (PWA).** En iPhone, Compartir → *Añadir a pantalla de inicio*. En Android y ordenador, desde el menú del navegador.
- **Empezar de cero:** herramientas del navegador → *Application* → *Clear site data*.

## Si algo falla

| Síntoma | Causa |
|:--|:--|
| `blocked by CORS policy` | `CORS_ALLOWED_ORIGINS` no es idéntica a la dirección de la web |
| `SharedArrayBuffer is not defined` | Faltan las cabeceras `Cross-Origin-*` del bloque de Caddy |
| Falta `sqlite-wasm-worker/worker.js` | Ejecuta `./scripts/fetch-sqlite-web-worker.sh` |

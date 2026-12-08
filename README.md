# Cloud Clipboard

One shared clipboard for all my devices. Push whatever is copied (text, an image, a video, any file or a
whole set of copied files) and pull it on another device, ready to paste.

- **Server**: `backend/`, a Quarkus/Kotlin service that keeps the latest clip on disk, any media type, up to 1 GB.
- **Web**: `https://clipboard.cloud.vtichy.com`, a page served by the backend. Paste, drop or pick a file to
  push; preview, copy or download the current clip. Works in any browser.
- **Linux**: `clients/linux/clipboard-share push|pull` for Wayland (`wl-clipboard`).
- **DMS**: `clients/dms/clipboardShare`, a DankMaterialShell bar widget plus IPC for keybindings.

## API

Every `/api` request needs `Authorization: Bearer <token>`.

| Request | Result |
| --- | --- |
| `PUT /api/clip?filename=<name>` with the raw content as body and its `Content-Type` | `201` and the clip's metadata; replaces the current clip |
| `GET /api/clip` | `200` with the raw content, its `Content-Type`, `Content-Disposition` and `X-Clip-Filename` (percent-encoded); `404` when empty |
| `GET /api/clip/metadata` | `{id, mediaType, filename, sizeBytes, createdAt}`; `404` when empty |
| `DELETE /api/clip` | `204`; clears the clipboard |

A clip over the limit is rejected with `413` and the previous clip stays.

## Linux and DMS

```bash
clients/linux/install.sh
```

The installer links `~/.local/bin/clipboard-share` to this checkout, copies the DMS plugin (run it again after
changing the plugin) and asks for the server URL and token, which it keeps in `~/.config/clipboard-share/env`. Enable **Clipboard Share** in DMS
Settings → Plugins and add it to the bar.

What gets pushed, in order of preference:

1. Copied files: a single file as is, several files or a folder as a zip.
2. Text.
3. An image (PNG when offered), otherwise any other binary type.

What a pull does:

- Text and images go straight onto the clipboard.
- Anything else (videos, archives, documents) is saved to Downloads and copied as a file, so it pastes into
  Files or a chat app.

Keybindings with feedback toasts, for niri:

```kdl
Mod+Alt+C repeat=false hotkey-overlay-title="Push Clipboard" { spawn "dms" "ipc" "call" "clipboardShare" "push"; }
Mod+Alt+V repeat=false hotkey-overlay-title="Pull Clipboard" { spawn "dms" "ipc" "call" "clipboardShare" "pull"; }
```

## iPhone Shortcuts

**Push clipboard**: *Get Clipboard* → *Get Contents of URL* with `https://clipboard.cloud.vtichy.com/api/clip`,
method **PUT**, header `Authorization: Bearer <token>`, request body **File** set to *Clipboard*.

**Pull clipboard**: *Get Contents of URL* with `https://clipboard.cloud.vtichy.com/api/clip`, method **GET**,
header `Authorization: Bearer <token>` → *Copy to Clipboard* with *Contents of URL*.

## Development

```bash
cd backend && ./gradlew quarkusDev     # http://localhost:8080, token dev-token
cd backend && ./gradlew test
cd infra/1_LOCAL && docker compose up --build   # token local-token
```

## Production

- Runs on `docker.home` from `/opt/github-deployed/clipboard`: `docker-compose.yml` is installed by CI,
  `env/backend.env` holds `CLIPBOARD_TOKEN` and `data/` holds the current clip.
- Every push to `main` builds and tests, publishes `ghcr.io/vtichy/cloud-clipboard/backend` and deploys through
  the repository's self-hosted runner on `docker.home`.
- Pangolin publishes `clipboard.cloud.vtichy.com` from the labels in `infra/2_PROD/docker-compose.yml`. The
  host's newt reads them through its Docker socket (`newt --docker-socket unix:///var/run/docker.sock`).
- To rotate the token, edit `env/backend.env`, run `sudo docker compose up -d` in the deployment directory and
  update every client.

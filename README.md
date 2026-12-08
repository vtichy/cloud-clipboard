# Cloud Clipboard

One shared clipboard for all my devices. Push whatever is copied (text, an image, a video, any file or a
whole set of copied files) and pull it on another device, ready to paste.

- **Server**: `backend/`, a Quarkus/Kotlin service that keeps the latest clip on disk, any media type, up to 1 GB.
- **Web**: `https://clipboard.cloud.vtichy.com`, a page served by the backend. Paste, drop or pick a file to
  push; preview, copy or download the current clip. Works in any browser.
- **Linux**: `clients/linux/clipboard-share push|pull` for Wayland (`wl-clipboard`).
- **DMS**: `clients/dms/clipboardShare`, a DankMaterialShell bar widget plus IPC for keybindings.

## API

Pangolin protects the whole site with basic auth (user `clipboard`), so every request needs
`Authorization: Basic <base64 of user:password>`. Browsers ask for it once.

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
changing the plugin) and asks for the server URL, user and password, which it keeps in `~/.config/clipboard-share/env`. Enable **Clipboard Share** in DMS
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

Both use the header `Authorization: Basic <base64 of clipboard:password>`; `echo -n clipboard:<password> | base64`
prints the value.

**Push clipboard**: *Get Clipboard* → *Get Contents of URL* with `https://clipboard.cloud.vtichy.com/api/clip`,
method **PUT**, the header above, request body **File** set to *Clipboard*.

**Pull clipboard**: *Get Contents of URL* with `https://clipboard.cloud.vtichy.com/api/clip`, method **GET**,
the header above → *Copy to Clipboard* with *Contents of URL*.

## Development

```bash
cd backend && ./gradlew quarkusDev     # http://localhost:8080
cd backend && ./gradlew test
cd infra/1_LOCAL && docker compose up --build
```

## Production

- Runs on `docker.home` from `/opt/github-deployed/clipboard`: CI installs `docker-compose.yml` there and `data/`
  holds the current clip. The container listens only on `127.0.0.1:9003`.
- Every push to `main` builds and tests, publishes `ghcr.io/vtichy/cloud-clipboard/backend` and deploys through
  the repository's self-hosted runner on `docker.home`.
- Pangolin publishes `clipboard.cloud.vtichy.com` with basic auth, defined in
  `infra/2_PROD/pangolin-blueprint.yaml`. After changing it or the password in `~/.config/clipboard-share/env`,
  apply it with the Pangolin CLI (logged in to the `personal` org):

  ```bash
  set -a; . ~/.config/clipboard-share/env; set +a
  envsubst '$CLIPBOARD_SHARE_USER $CLIPBOARD_SHARE_PASSWORD' < infra/2_PROD/pangolin-blueprint.yaml |
      pangolin apply blueprint --name cloud-clipboard -f -
  ```

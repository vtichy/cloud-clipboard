#!/usr/bin/env bash
# Links the clipboard-share CLI, installs the DMS plugin from this checkout and writes the client config.
# Safe to run again: the CLI link and plugin are refreshed and an existing config is kept.
set -euo pipefail

repo_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
config_root=${XDG_CONFIG_HOME:-$HOME/.config}
config_file="$config_root/clipboard-share/env"
plugin_dir="$config_root/DankMaterialShell/plugins/clipboardShare"
default_url="https://clipboard.cloud.vtichy.com"

for command in curl jq wl-copy wl-paste python3 file numfmt; do
    command -v "$command" >/dev/null || { echo "Missing dependency: $command" >&2; exit 1; }
done

mkdir -p "$HOME/.local/bin"
ln -sfn "$repo_dir/clients/linux/clipboard-share" "$HOME/.local/bin/clipboard-share"
echo "Linked ~/.local/bin/clipboard-share"

# Copied rather than linked: Qt refuses to load QML through a symlinked directory.
if [[ -d $(dirname "$plugin_dir") ]]; then
    rm -rf "$plugin_dir"
    cp -R "$repo_dir/clients/dms/clipboardShare" "$plugin_dir"
    if command -v dms >/dev/null && dms ipc call plugin-scan rescan clipboardShare >/dev/null 2>&1; then
        dms ipc call plugins reload clipboardShare >/dev/null 2>&1 || true
    fi
    echo "Installed the DMS plugin; enable Clipboard Share in DMS Settings → Plugins"
fi

if [[ ! -f $config_file ]]; then
    read -rp "Server URL [$default_url]: " url
    read -rp "User [clipboard]: " user
    read -rsp "Password: " password
    echo
    mkdir -p "$(dirname "$config_file")"
    (
        umask 077
        printf 'CLIPBOARD_SHARE_URL=%s\nCLIPBOARD_SHARE_USER=%s\nCLIPBOARD_SHARE_PASSWORD=%s\n' \
            "${url:-$default_url}" "${user:-clipboard}" "$password" >"$config_file"
    )
    echo "Wrote $config_file"
fi

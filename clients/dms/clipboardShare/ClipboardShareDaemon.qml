import QtQuick
import Quickshell.Io
import qs.Modules.Plugins

// Lets keybindings trigger transfers with feedback: dms ipc call clipboardShare push|pull
PluginComponent {
    id: root

    ClipboardTransfer {
        id: transfer
    }

    IpcHandler {
        target: "clipboardShare"

        function push(): string {
            return transfer.run("push") ? "pushing" : "busy";
        }

        function pull(): string {
            return transfer.run("pull") ? "pulling" : "busy";
        }
    }
}

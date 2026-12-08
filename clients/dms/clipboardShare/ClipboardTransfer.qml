import QtQuick
import Quickshell
import Quickshell.Io
import qs.Services

// Runs the clipboard-share CLI and reports its one-line outcome as a toast.
Item {
    id: root

    readonly property bool busy: process.running
    property string operation: ""

    function run(operation) {
        if (root.busy)
            return false;
        root.operation = operation;
        process.command = [Quickshell.env("HOME") + "/.local/bin/clipboard-share", operation];
        process.running = true;
        return true;
    }

    Process {
        id: process

        stdout: StdioCollector {
            id: output
        }
        stderr: StdioCollector {
            id: errors
        }

        onExited: (exitCode, exitStatus) => {
            if (exitCode === 0) {
                ToastService.showInfo(output.text.trim() || "Done");
                return;
            }
            const title = root.operation === "push" ? "Could not push clipboard" : "Could not pull clipboard";
            ToastService.showError(title, errors.text.trim() || "clipboard-share exited with code " + exitCode);
        }
    }
}

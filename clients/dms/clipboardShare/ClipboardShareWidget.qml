import QtQuick
import qs.Common
import qs.Modules.Plugins
import qs.DCommon.Widgets

PluginComponent {
    id: root

    ClipboardTransfer {
        id: transfer
    }

    horizontalBarPill: Component {
        DIcon {
            name: transfer.busy ? "sync" : "content_copy"
            size: root.iconSize
            color: Theme.surfaceText
        }
    }

    verticalBarPill: Component {
        DIcon {
            name: transfer.busy ? "sync" : "content_copy"
            size: root.iconSize
            color: Theme.surfaceText
        }
    }

    popoutWidth: 280
    popoutContent: Component {
        PopoutComponent {
            id: menu
            spacing: Theme.spacingXS

            DButton {
                width: parent.width
                text: "Push clipboard"
                iconName: "cloud_upload"
                variant: "text"
                tooltipText: "Send text, an image or copied files to the shared clipboard"
                enabled: !transfer.busy
                onClicked: {
                    menu.closePopout();
                    transfer.run("push");
                }
            }
            DButton {
                width: parent.width
                text: "Pull clipboard"
                iconName: "cloud_download"
                variant: "text"
                tooltipText: "Fetch the shared clipboard, ready to paste here"
                enabled: !transfer.busy
                onClicked: {
                    menu.closePopout();
                    transfer.run("pull");
                }
            }
        }
    }
}

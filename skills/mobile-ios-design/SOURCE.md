# Where this came from

- Upstream: `wshobson/agents`, path `plugins/ui-design/skills/mobile-ios-design`
- Repository: https://github.com/wshobson/agents
- Commit copied: `31c8c6b062bfdd68486c5af0792d050ea0157213` (2026-12-08)
- Licence: MIT. MIT is compatible with this repository's GPL-3.0.
- Copied as published: `SKILL.md` and `references/` (hig-patterns, ios-navigation, swiftui-components).

## This one is not for this app

Nagham is Android-only, so iOS Human Interface Guidelines and SwiftUI patterns describe a platform this repository does not ship. It is installed because the owner named it explicitly, and it earns its place only in two narrow ways: as a source of cross-platform interaction conventions that DESIGN.md already borrows from deliberately (the sheet behaviour, the rubber band, the shared-axis transition), and as a head start if an iOS build ever exists.

Do not apply its SwiftUI or HIG specifics to the Android app. When the two disagree, this repository's `docs/DESIGN.md` and `skills/mobile-android-design` win.

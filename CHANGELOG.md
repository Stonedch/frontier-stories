# Changelog

## 0.1.0–0.16.0

### Added

- Set up the LibGDX desktop game, port the animated space backdrop, and add a loading screen with scene transitions.
- Add prototype-based storyteller and scenario selection, a squad editor with customizable appearance, and ECS rendering for the starting squad.
- Add a selectable squad roster and limit camera movement to the view radius of selected units. Support keyboard panning, a speed boost, mouse-wheel zoom, and middle-click zoom reset.
- Add a configurable calendar, simulation speeds from 0.5× to 10×, and a pause shortcut. Support two key bindings per action in Controls.
- Add a reusable main menu and an in-game pause menu with settings, credits, changelog, and confirmation when returning to the main menu or quitting.
- Add English and Russian localization, adjustable interface scale, display mode preview with confirmation, developer mode, and automatic settings persistence.
- Add background music, a main-menu music player with playback controls, and separate master, music, and interface volume controls.
- Add Gradle tasks for running the desktop game and building a standalone JAR.

### Changed

- Centralize resource-based configuration and organize settings into tabs.
- Use shared floating windows, fonts, and a configurable UI palette. Pressing Escape closes stacked windows one at a time.

### Fixed

- Align UI borders to screen pixels at fractional interface scales.
- Refresh UI layout across scenes when switching languages.
- Show a vertical scrollbar in the credits window and keep the full unit card visible while dragging in the squad editor.

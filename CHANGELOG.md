# Changelog

## 0.13.0 — 2026-11-21

### Added
- add in-game changelog with collapsible release notes

### Changed
- align profiler with game windows and fit it to content
- automate button shapes in menu rows and columns
- replace Disconnect with Multiplayer and separate it from Quit
- move action availability to ECS and define HUD actions in JSON
- move equipment to ECS and define slots in JSON

### Fixed
- render hands above jumpsuits using species hand layers

## 0.12.0 — 2026-11-20

### Added
- add minimap
- add save/load system, quicksave and menu improvements
- add guide window
- add event chat for unit dialogues
- add keybindings for inventory and actions toggle
- add PDA flashlight action with ambient glow
- redesign action HUD with draggable actions and inventory toggle
- add shuttle grouping and prevent merging separate shuttles
- add zero-gravity movement with inertia and smooth steering
- add automatic equipment pickup for empty slots

### Changed
- move squad list to top-left corner

## 0.11.0 — 2026-11-19

### Added
- add passenger jumpsuit
- add inventory system
- add Unathi, Tajaran, Vox and Vulpkanin races
- add audio settings
- add footstep sounds
- add background music
- add synthesized voice lines for units
- add random dialogue system
- add idle wandering based on floor and combat state
- add lighting rendering in editor
- add glass floor and wall tiles with light transmission
- add floor lamps with integrated lighting
- add lighting system with hull breach support
- add solar systems, shuttles, stations and more background effects
- refine background visuals
- add periodic cosmic dust background effect
- add periodic star twinkling
- add background and periodic shooting stars

### Changed
- rename project to Frontier Stories
- remove stations from background

### Fixed
- improve voice line synthesis
- remove camera follow for active squad unit

## 0.10.0 — 2026-11-17

### Added
- add entity component viewing, adding, editing, and removal
- add entity and tile spawning and removal to developer menu
- add actions tab and HUD customization settings
- add action HUD and combat mode
- add console and profiler to menu using shared windows
- add control settings, language selector, and developer mode checkbox
- add settings menu and fix window stretching issue
- add bottom UI button panel and in-game menu
- allow route planning outside station floor boundaries
- add WASD camera movement with distance limit from active unit
- add squad slots with unit sprites and names at the top
- update entity outline color
- minor changes to localization
- update route line styling to light theme

### Changed
- replace rotation with rotation_degrees in transform system
- move movement speed to transform component
- add console toggled by ~ key
- add debug panel toggled by F3

## 0.1.0–0.9.0 — 2026-11-16

### Added
- add collision-aware path movement and directional human sprites
- add camera follow for human and mouse wheel zoom
- add human personal data and red hover outline
- add editable maps and localized tile prototypes with wall autotiling
- add wrench sprite, Sprite and Transform components, and SpriteSystem
- add CSV localization with Godot TranslationServer
- add JSON prototypes and component registry with PrototypeController
- add ECS core and ECSController to main scene

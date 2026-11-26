# Changelog

## 0.15.0

### Added

- add ten station floor types with English and Russian names and descriptions
- generate space debris and shuttle wrecks from ten debris layouts and five shuttle layouts with damaged decks and separate compartments
- scatter equipment, clothing, tools, and working floor lamps across wrecks, with one-third the loot density on shuttle wrecks
- show numbered wreck names and unnamed structures when hovering over the minimap

### Changed

- simulate and stream entities in 64 × 64 tile chunks around squad members, preserving NPCs, items, and lights when chunks unload
- limit camera movement to a continuous radius around selected squad members
- use a chunk index for nearby terrain queries and check route cells as needed across physics frames
- show progress through map generation, wall preparation, and lighting when starting or loading a game

### Fixed

- avoid rebuilding the entire lighting map when issuing a ground movement order or moving a PDA light
- keep NPC movement from querying the squad-only order queue

## 0.14.0

### Added
- add storyteller and scenario selection and an ECS-backed squad editor with station-themed perks and starting point allocation
- add a station map with separate floor and wall layers, dynamic lighting, and NPC presets for each species
- add squad movement, drag formations, and NPC wandering
- add weighted inventory and equipment, station supplies, layered equipment sprites, and NPC loadouts
- add unit and perk panels, creature hover outlines, movement XP, and perk-adjusted ground and space speed displays
- add a game calendar, simulation speed controls, and a rebindable pause control
- add WASD camera movement with a configurable speed boost, mouse-wheel zoom, and middle-click reset
- add a zoom-aware minimap, a resizable event log, idle squad dialogue, and an in-game guide
- add named saves, quicksave, resume from the latest save, and save deletion with confirmation
- show the scenario and storyteller in the save list
- add a music player and expand the soundtrack
- add interface scaling, a loading screen, a credits window, and quit confirmation

### Changed
- rebuild the main menu and pause menu with reusable windows, including audio, language, and developer mode settings
- add a non-blocking English and Russian language picker and persist language preferences separately
- move the music player to an autoload for seamless scene transitions and sync the space backdrop with simulation speed
- migrate to node-based ECS, give items individual scenes, and convert floor lamps to ECS entities
- move the station map directly into the game scene
- disable the Station Residents scenario in the new game menu

### Fixed
- keep squad cards fixed-width and display up to six name characters
- remove a redundant collapsible panel from the in-game changelog
- restore hover and click sounds on credits buttons and links
- resolve GDScript warnings in controls, saves, and lighting

## 0.13.0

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

## 0.12.0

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

## 0.11.0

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

## 0.10.0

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

## 0.1.0–0.9.0

### Added
- add collision-aware path movement and directional human sprites
- add camera follow for human and mouse wheel zoom
- add human personal data and red hover outline
- add editable maps and localized tile prototypes with wall autotiling
- add wrench sprite, Sprite and Transform components, and SpriteSystem
- add CSV localization with Godot TranslationServer
- add JSON prototypes and component registry with PrototypeController
- add ECS core and ECSController to main scene

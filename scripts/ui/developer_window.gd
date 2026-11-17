extends "res://scripts/ui/game_window.gd"

signal placement_requested(category: StringName, prototype_id: String)
signal removal_requested(category: StringName)

const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const Prototypes = preload("res://scripts/prototypes/prototype_controller.gd")
const Catalog = preload("res://scripts/ui/prototype_list_window.gd")
const REMOVAL_CATEGORIES := {&"entities": "Удаление сущностей", &"floors": "Удаление тайлов пола", &"walls": "Удаление тайлов стен"}

var ecs: ECS
var _component_editor: Window
var _component_section: VBoxContainer
var prototypes: Prototypes
var entity_id: int = -1
var _catalogs: Dictionary[StringName, Window] = {}

func _configure_window() -> void:
	title = "Меню разработчика"
	min_size = Vector2i(280, 160)
	preferred_size = Vector2i(360, 280)
	close_requested.connect(hide)
	GameSettings.developer_mode_changed.connect(_on_developer_mode_changed)

func _build_content(body: PanelContainer) -> void:
	var column := VBoxContainer.new()
	column.add_theme_constant_override("separation", 4)
	body.add_child(column)
	_component_editor = preload("res://scripts/ui/component_editor_window.gd").new()
	_component_editor.ecs = ecs
	_component_editor.menu_audio = menu_audio
	_component_editor.visible = false
	add_child(_component_editor)
	_component_section = VBoxContainer.new()
	_component_section.visible = false
	column.add_child(_component_section)
	var components := _add_button(_component_section, "Настройки компонентов", "", false, true)
	components.pressed.connect(func(): _component_editor.open_for(entity_id))
	_add_separator(_component_section)
	for category: StringName in Catalog.CATEGORIES:
		var window := Catalog.new()
		window.category = category
		window.prototypes = prototypes
		window.menu_audio = menu_audio
		window.visible = false
		add_child(window)
		_catalogs[category] = window
		window.placement_requested.connect(_on_placement_requested)
		var button := _add_button(column, Catalog.CATEGORIES[category], "", false, true)
		button.pressed.connect(window.open)

	_add_separator(column)
	for category: StringName in REMOVAL_CATEGORIES:
		var button := _add_button(column, REMOVAL_CATEGORIES[category], "", false, true)
		button.pressed.connect(_on_removal_requested.bind(category))

func _on_developer_mode_changed(enabled: bool) -> void:
	if not enabled:
		_component_editor.hide()
		for window in _catalogs.values():
			window.hide()

func open_for(id: int, screen_position: Vector2) -> void:
	set_entity_context(id)
	show_near(screen_position)

func _on_placement_requested(category: StringName, prototype_id: String) -> void:
	placement_requested.emit(category, prototype_id)

func _on_removal_requested(category: StringName) -> void:
	if GameSettings.developer_mode:
		removal_requested.emit(category)

func set_entity_context(id: int) -> void:
	entity_id = id
	_component_section.visible = id >= 0 and ecs.entities.has_entity(id)

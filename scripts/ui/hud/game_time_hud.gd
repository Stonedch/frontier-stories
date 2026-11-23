extends CanvasLayer

const GameClock := preload("res://scripts/time/game_clock.gd")
const StationMinimap := preload("res://scripts/ui/hud/station_minimap.gd")
const UnitInfoPanel := preload("res://scripts/ui/hud/unit_info_panel.gd")
const UnitPerksPanel := preload("res://scripts/ui/hud/unit_perks_panel.gd")
const BUTTON_SCENE := preload("res://scenes/ui/button.tscn")
const BUTTON_STYLES := [&"normal", &"hover", &"pressed", &"hover_pressed"]

@export var clock: GameClock
@export var entities: EntityContainer
@export var speech_system: IdleSpeechSystem
@export var squad_system: SquadSystem
@export var floor_layer: TileMapLayer
@export var wall_layer: TileMapLayer

var _speed_buttons: Dictionary[float, Button] = {}
var _inspected_npc: CharacterUnit

@onready var _date: Label = %Date
@onready var _speeds: HBoxContainer = %Speeds
@onready var _button_sounds: ButtonSounds = $ButtonSounds
@onready var _minimap: StationMinimap = %Minimap/Body/Map
@onready var _unit_button: Button = %UnitButton
@onready var _perks_button: Button = %PerksButton
@onready var _inspector: PanelContainer = %Inspector
@onready var _inspector_title: Label = %InspectorHeader/Row/Heading
@onready var _close_inspector_button: Button = %InspectorHeader/Row/Close
@onready var _unit_info: UnitInfoPanel = %UnitInfo
@onready var _unit_perks: UnitPerksPanel = %UnitPerks

func _ready() -> void:
	_unit_info.floor_layer = floor_layer
	_minimap.entities = entities
	_minimap.squad_system = squad_system
	_minimap.set_station_layers(floor_layer, wall_layer)
	$SquadSelection.bind_squad(squad_system)
	$SquadBar.bind_squad(squad_system, _button_sounds)
	$SquadBar.member_clicked.connect($SquadSelection.click_member)
	$SquadSelection.npc_selected.connect(_select_npc)
	squad_system.active_members_changed.connect(_update_inspector)
	_unit_button.pressed.connect(_toggle_inspector.bind(false))
	_perks_button.pressed.connect(_toggle_inspector.bind(true))
	_close_inspector_button.focus_mode = Control.FOCUS_NONE
	_close_inspector_button.pressed.connect(_close_inspector)
	_button_sounds.bind_buttons($BottomBar)
	set_process_input(false)
	_update_inspector()
	$Rows.item_rect_changed.connect(_fit_squad_bar)
	_fit_squad_bar()
	_button_sounds.bind_buttons(%Minimap)
	_button_sounds.bind_buttons(%EventLog)
	_button_sounds.bind_buttons(%Guide)
	%EventLog.resize_with_column($Rows)
	%Guide.resize_with_column($Rows, %EventLog)
	speech_system.unit_spoke.connect($UnitSpeech.show_speech)
	$UnitSpeech.visible_unit_spoke.connect(%EventLog.append_message)
	var group := ButtonGroup.new()
	var compact_styles: Dictionary[StringName, StyleBox] = {}
	for multiplier: float in GameClock.SPEEDS:
		var button := BUTTON_SCENE.instantiate() as UIButton
		if multiplier == 0.0:
			button.text = "||"
			button.tooltip_text = "calendar.pause"
		else:
			button.text = "%sx" % String.num(multiplier, 1).trim_suffix(".0")
		button.custom_minimum_size = Vector2(26, 22)
		button.add_theme_font_size_override("font_size", 16)
		for style_name: StringName in BUTTON_STYLES:
			if not compact_styles.has(style_name):
				var style := button.get_theme_stylebox(style_name).duplicate() as StyleBox
				style.content_margin_left = 3.0
				style.content_margin_right = 3.0
				compact_styles[style_name] = style
			button.add_theme_stylebox_override(style_name, compact_styles[style_name])
		button.alignment = HORIZONTAL_ALIGNMENT_CENTER
		button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		button.focus_mode = Control.FOCUS_NONE
		button.toggle_mode = true
		button.button_group = group
		button.button_sounds = _button_sounds
		button.pressed.connect(clock.set_speed.bind(multiplier))
		_speeds.add_child(button)
		_speed_buttons[multiplier] = button
	clock.hour_changed.connect(_update_date)
	clock.speed_changed.connect(_update_speed)
	_update_date()
	_update_speed(clock.speed)

func _fit_squad_bar() -> void:
	$SquadBar.offset_right = $Rows.offset_left - 12.0

func _select_npc(unit: CharacterUnit) -> void:
	if unit != _inspected_npc:
		if is_instance_valid(_inspected_npc):
			_inspected_npc.tree_exiting.disconnect(_clear_npc)
		_inspected_npc = unit
		if _inspected_npc != null:
			_inspected_npc.tree_exiting.connect(_clear_npc)
	_update_inspector()

func _clear_npc() -> void:
	_select_npc(null)

func _update_inspector() -> void:
	var unit := _inspected_npc
	if unit == null:
		var selected := squad_system.get_active_members()
		if not selected.is_empty():
			unit = selected[0]
	_unit_button.disabled = unit == null
	_perks_button.disabled = unit == null
	if unit == null:
		_close_inspector()
	elif _inspector.visible:
		if _unit_perks.visible:
			_unit_perks.show_unit(unit)
		else:
			_unit_info.show_unit(unit)

func _toggle_inspector(show_perks: bool) -> void:
	if _inspector.visible and _unit_perks.visible == show_perks:
		_close_inspector()
		return
	_unit_info.clear_unit()
	_unit_perks.clear_unit()
	_unit_info.visible = not show_perks
	_unit_perks.visible = show_perks
	_inspector_title.text = "perks.title" if show_perks else "unit.info"
	_inspector.show()
	_unit_button.set_pressed_no_signal(not show_perks)
	_perks_button.set_pressed_no_signal(show_perks)
	set_process_input(true)
	_update_inspector()

func _close_inspector() -> void:
	_inspector.hide()
	_unit_info.clear_unit()
	_unit_perks.clear_unit()
	_unit_button.set_pressed_no_signal(false)
	_perks_button.set_pressed_no_signal(false)
	set_process_input(false)

func _input(event: InputEvent) -> void:
	if event.is_action_pressed("ui_cancel") and not event.is_echo():
		_close_inspector()
		get_viewport().set_input_as_handled()
	elif event is InputEventMouseButton and event.pressed and not _inspector.get_global_rect().has_point(event.position):
		var focused := get_viewport().gui_get_focus_owner()
		if focused != null and _inspector.is_ancestor_of(focused):
			focused.release_focus()

func _unhandled_key_input(event: InputEvent) -> void:
	if event.is_action_pressed("toggle_pause", false, true):
		clock.toggle_pause()
		get_viewport().set_input_as_handled()

func _update_date() -> void:
	var date := clock.get_calendar()
	_date.text = tr("calendar.date") % [date.year, tr(date.season), date.day, date.hour]

func _update_speed(multiplier: float) -> void:
	for option: float in _speed_buttons:
		_speed_buttons[option].set_pressed_no_signal(option == multiplier)

func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready():
		_update_date()

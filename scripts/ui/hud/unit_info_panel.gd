extends VBoxContainer

const CAPTION := preload("res://scenes/ui/caption.tscn")
const TEXT_INPUT := preload("res://scenes/ui/text_input.tscn")
const PathMovementSystem := preload("res://scripts/ecs/system/path_movement_system.gd")
const FIELDS := [&"first_name", &"last_name", &"nickname", &"height", &"width", &"sex", &"species"]

var floor_layer: TileMapLayer

var _unit: CharacterUnit
var _fields: Dictionary[StringName, Label] = {}

var _nickname: LineEdit

@onready var _details: GridContainer = %Details
@onready var _ground_speed: Label = %GroundSpeed
@onready var _space_speed: Label = %SpaceSpeed
@onready var _carry_weight: Label = %CarryWeight

func _ready() -> void:
	for field: StringName in FIELDS:
		var caption := _add_label(_details, "squad.%s" % field)
		caption.size_flags_vertical = Control.SIZE_SHRINK_CENTER
		if field == &"nickname":
			_nickname = TEXT_INPUT.instantiate() as LineEdit
			_nickname.max_length = 32
			_nickname.placeholder_text = "squad.nickname"
			_nickname.text_changed.connect(_update_nickname)
			_nickname.text_submitted.connect(func(_value: String): _nickname.release_focus())
			_details.add_child(_nickname)
		var value := _add_label(_details)
		value.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		value.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		value.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
		_fields[field] = value

func show_unit(unit: CharacterUnit) -> void:
	if unit != _unit:
		clear_unit()
		_unit = unit
		_unit.personal_data.display_name_changed.connect(_refresh_details)
		_unit.stats.speed_changed.connect(_refresh_speed)
		_unit.stats.carry_limit_changed.connect(_refresh_weight)
		_unit.perks.progress_changed.connect(_refresh_speed)
		_unit.inventory.changed.connect(_refresh_weight)
	_refresh_details()

func clear_unit() -> void:
	if is_instance_valid(_unit):
		_unit.personal_data.display_name_changed.disconnect(_refresh_details)
		_unit.stats.speed_changed.disconnect(_refresh_speed)
		_unit.stats.carry_limit_changed.disconnect(_refresh_weight)
		_unit.perks.progress_changed.disconnect(_refresh_speed)
		_unit.inventory.changed.disconnect(_refresh_weight)
	_unit = null

func _update_nickname(value: String) -> void:
	if _unit is SquadUnit:
		_unit.personal_data.nickname = value

func _add_label(parent: Container, caption := "") -> Label:
	var label := CAPTION.instantiate() as Label
	label.text = caption
	parent.add_child(label)
	return label

func _refresh_details() -> void:
	var personal := _unit.personal_data
	_fields[&"first_name"].text = _display_value(personal.first_name)
	_fields[&"last_name"].text = _display_value(personal.last_name)
	_nickname.visible = _unit is SquadUnit
	_fields[&"nickname"].visible = not _nickname.visible
	if _nickname.visible and _nickname.text != personal.nickname:
		_nickname.text = personal.nickname
	_fields[&"nickname"].text = _display_value(personal.nickname)
	_fields[&"height"].text = String.num(_unit.appearance.height_percent, 2).trim_suffix(".0") + "%"
	_fields[&"width"].text = String.num(_unit.appearance.width_percent, 2).trim_suffix(".0") + "%"
	_fields[&"sex"].text = tr("squad.sex.%s" % _unit.species_data.sex)
	_fields[&"species"].text = tr("entity.%s.name" % _unit.species_data.species)
	_refresh_speed()
	_refresh_weight()

func _refresh_weight() -> void:
	var stats := _unit.stats
	_carry_weight.text = tr("inventory.carry_weight") % [
		stats.carried_weight_grams / 1000.0, stats.carry_limit_grams / 1000.0,
	]

func _refresh_speed() -> void:
	var tile_width := PathMovementSystem.get_tile_width(floor_layer)
	var stats := _unit.stats
	var perks := _unit.perks
	_ground_speed.text = _format_speed(stats.get_movement_speed(perks, true, tile_width))
	_space_speed.text = _format_speed(stats.get_movement_speed(perks, false, tile_width))

func _format_speed(speed: float) -> String:
	return tr("unit.speed_value") % String.num(speed, 2).trim_suffix(".0")

func _display_value(value: String) -> String:
	return "—" if value.strip_edges().is_empty() else value

func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready() and is_instance_valid(_unit):
		_refresh_details()

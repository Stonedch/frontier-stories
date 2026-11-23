extends VBoxContainer

const CAPTION := preload("res://scenes/ui/caption.tscn")
const BUTTON := preload("res://scenes/ui/button.tscn")
const PERK_GROUP := preload("res://scenes/ui/perk_group.tscn")
const PROGRESS_BAR := preload("res://scenes/ui/progress_bar.tscn")
const PerkCatalog := preload("res://scripts/game/perks/perk_catalog.gd")
const EXPERIENCE_STEP := 0.1

var _unit: CharacterUnit
var _levels: Dictionary[StringName, Label] = {}
var _progress: Dictionary[StringName, ProgressBar] = {}
var _developer_rows: Array[HBoxContainer] = []
var _level_decrease: Dictionary[StringName, Button] = {}
var _experience_decrease: Dictionary[StringName, Button] = {}

@onready var _scroll: ScrollContainer = %Scroll
@onready var _groups: VBoxContainer = %Groups
@onready var _unit_name: Label = %UnitName

func _ready() -> void:
	for group: StringName in PerkCatalog.GROUPS:
		var panel := PERK_GROUP.instantiate()
		var heading: Label = panel.get_node("Content/Header/Title")
		heading.text = "perks.group.%s" % group
		var rows: VBoxContainer = panel.get_node("Content/Padding/Rows")
		_groups.add_child(panel)
		for perk: StringName in PerkCatalog.GROUPS[group]:
			var title_row := HBoxContainer.new()
			rows.add_child(title_row)
			var caption := _add_label(title_row, "perks.name.%s" % perk)
			caption.size_flags_horizontal = Control.SIZE_EXPAND_FILL
			caption.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
			caption.mouse_filter = Control.MOUSE_FILTER_PASS
			caption.tooltip_text = "perks.description.%s" % perk
			_levels[perk] = _add_label(title_row)
			var bar := PROGRESS_BAR.instantiate() as ProgressBar
			rows.add_child(bar)
			_progress[perk] = bar
			_add_developer_controls(rows, perk)
	GameSettings.developer_mode_changed.connect(_update_developer_controls)
	_update_developer_controls(GameSettings.developer_mode)

func _add_developer_controls(parent: Container, perk: StringName) -> void:
	var row := HBoxContainer.new()
	row.alignment = BoxContainer.ALIGNMENT_END
	parent.add_child(row)
	_developer_rows.append(row)
	_add_label(row, "unit.perk_level")
	_level_decrease[perk] = _add_adjustment_button(row, "−", _change_level.bind(perk, -1))
	_add_adjustment_button(row, "+", _change_level.bind(perk, 1))
	_add_label(row, "unit.perk_experience")
	_experience_decrease[perk] = _add_adjustment_button(row, "−", _change_experience.bind(perk, -1))
	_add_adjustment_button(row, "+", _change_experience.bind(perk, 1))

func _add_adjustment_button(parent: Container, caption: String, action: Callable) -> Button:
	var button := BUTTON.instantiate() as Button
	button.text = caption
	button.alignment = HORIZONTAL_ALIGNMENT_CENTER
	button.focus_mode = Control.FOCUS_NONE
	button.custom_minimum_size.y = 24.0
	button.add_theme_font_size_override("font_size", 16)
	button.pressed.connect(action)
	parent.add_child(button)
	return button

func _update_developer_controls(enabled: bool) -> void:
	for row in _developer_rows:
		row.visible = enabled

func _change_level(perk: StringName, amount: int) -> void:
	if GameSettings.developer_mode and is_instance_valid(_unit):
		_unit.perks.set_level(perk, _unit.perks.get_level(perk) + amount)

func _change_experience(perk: StringName, direction: int) -> void:
	if GameSettings.developer_mode and is_instance_valid(_unit):
		var perks := _unit.perks
		var step := roundi(perks.get_experience_required(perk) * EXPERIENCE_STEP)
		if direction > 0:
			perks.add_experience(perk, step)
		else:
			perks.set_experience(perk, maxi(0, perks.get_experience(perk) - step))

func show_unit(unit: CharacterUnit) -> void:
	if unit != _unit:
		clear_unit()
		_unit = unit
		_unit.personal_data.display_name_changed.connect(_refresh_name)
		_unit.perks.progress_changed.connect(_refresh_perks)
		_scroll.scroll_vertical = 0
	_refresh_name()
	_refresh_perks()

func clear_unit() -> void:
	if is_instance_valid(_unit):
		_unit.personal_data.display_name_changed.disconnect(_refresh_name)
		_unit.perks.progress_changed.disconnect(_refresh_perks)
	_unit = null

func _refresh_name() -> void:
	_unit_name.text = _unit.get_display_name()

func _add_label(parent: Container, caption := "") -> Label:
	var label := CAPTION.instantiate() as Label
	label.text = caption
	parent.add_child(label)
	return label

func _refresh_perks() -> void:
	for perk: StringName in _levels:
		var level := _unit.perks.get_level(perk)
		var experience := _unit.perks.get_experience(perk)
		var required := _unit.perks.get_experience_required(perk)
		_levels[perk].text = tr("unit.perk_progress") % [level, experience, required]
		_progress[perk].max_value = required
		_progress[perk].value = experience
		_level_decrease[perk].disabled = level == 0
		_experience_decrease[perk].disabled = experience == 0

func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready() and is_instance_valid(_unit):
		_refresh_perks()

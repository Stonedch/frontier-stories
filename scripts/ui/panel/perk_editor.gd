class_name PerkEditor
extends CollapsibleSection

const CAPTION_SCENE := preload("res://scenes/ui/caption.tscn")
const BUTTON_SCENE := preload("res://scenes/ui/button.tscn")
const GROUP_SCENE := preload("res://scenes/ui/perk_group.tscn")
const PerkCatalog := preload("res://scripts/game/perks/perk_catalog.gd")
const StartingPerks := preload("res://scripts/game/perks/starting_perks.gd")

var _perks: PerksComponent
var _levels: Dictionary[StringName, Label] = {}
var _decrease: Dictionary[StringName, Button] = {}
var _increase: Dictionary[StringName, Button] = {}

@onready var _points: Label = $Body/Allocation/Points
@onready var _reroll: Button = $Body/Allocation/Reroll
@onready var _groups: VBoxContainer = $Body/Allocation/Groups

func _ready() -> void:
	super()
	_reroll.pressed.connect(_reroll_allocation)
	for group: StringName in PerkCatalog.GROUPS:
		var panel := GROUP_SCENE.instantiate()
		var heading: Label = panel.get_node("Content/Header/Title")
		heading.text = "perks.group.%s" % group
		var rows: VBoxContainer = panel.get_node("Content/Padding/Rows")
		_groups.add_child(panel)
		for perk: StringName in PerkCatalog.GROUPS[group]:
			_add_perk_row(rows, perk)
	_refresh()

func show_perks(perks: PerksComponent) -> void:
	_perks = perks
	_refresh()

func _add_perk_row(parent: VBoxContainer, perk: StringName) -> void:
	var row := HBoxContainer.new()
	parent.add_child(row)
	var caption := _add_label(row, "perks.name.%s" % perk)
	caption.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	caption.mouse_filter = Control.MOUSE_FILTER_PASS
	caption.tooltip_text = "perks.description.%s" % perk
	_decrease[perk] = _add_button(row, "−", "perks.decrease", perk, -1)
	var level := _add_label(row, "")
	level.custom_minimum_size.x = 24
	level.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_levels[perk] = level
	_increase[perk] = _add_button(row, "+", "perks.increase", perk, 1)

func _add_label(parent: Container, caption: String) -> Label:
	var label := CAPTION_SCENE.instantiate() as Label
	label.text = caption
	parent.add_child(label)
	return label

func _add_button(row: HBoxContainer, caption: String, tooltip: String, perk: StringName, change: int) -> Button:
	var button := BUTTON_SCENE.instantiate() as Button
	button.text = caption
	button.tooltip_text = tooltip
	button.alignment = HORIZONTAL_ALIGNMENT_CENTER
	button.add_theme_font_size_override("font_size", 18)
	button.pressed.connect(_change_level.bind(perk, change))
	row.add_child(button)
	return button

func _change_level(perk: StringName, change: int) -> void:
	if is_instance_valid(_perks) and StartingPerks.set_level(_perks, perk, _perks.get_level(perk) + change):
		_refresh()

func _reroll_allocation() -> void:
	if is_instance_valid(_perks):
		StartingPerks.randomize_allocation(_perks)
		_refresh()

func _refresh() -> void:
	var has_unit := is_instance_valid(_perks)
	_reroll.disabled = not has_unit
	var remaining := StartingPerks.remaining_points(_perks) if has_unit else 0
	_points.text = tr("perks.points_remaining") % [remaining, StartingPerks.POINT_BUDGET]
	for perk: StringName in _levels:
		var level := _perks.get_level(perk) if has_unit else 0
		_levels[perk].text = str(level)
		_decrease[perk].disabled = level == 0
		_increase[perk].disabled = remaining == 0

func _notification(what: int) -> void:
	super(what)
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready():
		_refresh()

extends CollapsiblePanel

const CAPTION := preload("res://scenes/ui/caption.tscn")
const BUTTON := preload("res://scenes/ui/button.tscn")
const SECTION := preload("res://scenes/ui/collapsible_section.tscn")
const BUTTON_STYLES := [&"normal", &"hover", &"pressed", &"hover_pressed", &"disabled"]
const ICON_COLOR := Color("#ede9de")
const ACTION_PIXELS := {
	"inventory.pick_up": [
		"...##...", "..####..", ".######.", "...##...",
		"...##...", "#......#", "#......#", "########",
	],
	"inventory.drop": [
		"...##...", "...##...", ".######.", "..####..",
		"...##...", "#......#", "#......#", "########",
	],
	"inventory.equip": [
		"..#.#...", ".#####..", "##.##...",
		"...##.#.", "...#.###", "...##.#.", "...##...", "........",
	],
	"inventory.unequip": [
		"..#.#...", ".#####..", "##.##...",
		"...##...", "...#.###", "...##...", "...##...", "........",
	],
	"inventory.light_on": [
		"....#..#", ".....##.", "...#....", "..###..#",
		".###....", "###.....", "##......", "........",
	],
	"inventory.light_off": [
		".....#.#", "......#.", "...#.#.#", "..###...",
		".###....", "###.....", "##......", "........",
	],
}

var inventory_system: InventorySystem
var button_sounds: ButtonSounds

var _unit: CharacterUnit
var _nearby: Array[WorldItem] = []
var _action_icons: Dictionary[String, Texture2D] = {}
var _action_styles: Dictionary[StringName, StyleBox] = {}
var _sections: VBoxContainer
var _worn_items: VBoxContainer
var _carried_items: VBoxContainer
var _nearby_items: VBoxContainer

@onready var _weight_label: Label = %CarryWeight
@onready var _scroll: ScrollContainer = $Content/Body/Scroll

func _ready() -> void:
	super()
	for action: String in ACTION_PIXELS:
		var pixels: Array = ACTION_PIXELS[action]
		var icon := Image.create_empty(8, 8, false, Image.FORMAT_RGBA8)
		for y in pixels.size():
			for x in pixels[y].length():
				if pixels[y][x] == "#":
					icon.set_pixel(x, y, ICON_COLOR)
		icon.resize(16, 16, Image.INTERPOLATE_NEAREST)
		_action_icons[action] = ImageTexture.create_from_image(icon)
	_sections = VBoxContainer.new()
	content.add_child(_sections)
	_worn_items = _add_section("inventory.worn")
	_carried_items = _add_section("inventory.carried")
	_nearby_items = _add_section("inventory.nearby")
	clear_unit()

func _add_section(title_key: String) -> VBoxContainer:
	var section := SECTION.instantiate() as CollapsibleSection
	section.title = title_key
	var header: Button = section.get_node("Header")
	header.focus_mode = Control.FOCUS_NONE
	header.add_theme_font_size_override("font_size", 16)
	_sections.add_child(section)
	section.content.add_theme_constant_override("margin_left", 4)
	section.content.add_theme_constant_override("margin_right", 0)
	var rows := VBoxContainer.new()
	rows.add_theme_constant_override("separation", 4)
	section.content.add_child(rows)
	return rows

func show_unit(unit: CharacterUnit) -> void:
	if unit == _unit:
		return
	clear_unit()
	_unit = unit
	_unit.inventory.changed.connect(_refresh)
	_unit.stats.carry_limit_changed.connect(_refresh)
	_scroll.scroll_vertical = 0
	set_process(_body.visible)
	_weight_label.show()
	_sections.show()
	_refresh()

func clear_unit() -> void:
	if is_instance_valid(_unit):
		_unit.inventory.changed.disconnect(_refresh)
		_unit.stats.carry_limit_changed.disconnect(_refresh)
	_unit = null
	_nearby.clear()
	_clear_rows()
	_weight_label.hide()
	_sections.hide()
	set_process(false)

func _set_expanded(expanded: bool) -> void:
	super(expanded)
	set_process(expanded and is_instance_valid(_unit))

func _process(_delta: float) -> void:
	var nearby := inventory_system.nearby_items(_unit)
	if nearby != _nearby:
		_refresh()

func _clear_rows() -> void:
	for rows in [_worn_items, _carried_items, _nearby_items]:
		for child in rows.get_children():
			rows.remove_child(child)
			child.queue_free()

func _refresh() -> void:
	_clear_rows()
	var inventory := _unit.inventory
	var stats := _unit.stats
	_weight_label.text = tr("inventory.carry_weight") % [
		stats.carried_weight_grams / 1000.0, stats.carry_limit_grams / 1000.0,
	]
	var entries := inventory.entries()
	for index in entries.size():
		var rows := _worn_items if entries[index].slot != &"" else _carried_items
		_add_inventory_row(rows, entries[index], index)
	_nearby = inventory_system.nearby_items(_unit)
	for item in _nearby:
		var row := _item_row(_nearby_items, item.item_id)
		var pickup := _add_button(row, "inventory.pick_up", inventory_system.pick_up.bind(_unit, item))
		pickup.disabled = not inventory.can_add_item(item.item_id, stats.carry_limit_grams)
		if pickup.disabled:
			pickup.tooltip_text = "inventory.too_heavy"
	for rows in [_worn_items, _carried_items, _nearby_items]:
		if rows.get_child_count() == 0:
			_add_caption(rows, "—")

func _add_inventory_row(parent: VBoxContainer, entry: Dictionary, index: int) -> void:
	var row := _item_row(parent, entry.id)
	if not _unit is SquadUnit:
		return
	var inventory := _unit.inventory
	var slots: Array = ItemCatalog.ITEMS[entry.id].slots
	if entry.slot != &"":
		_add_button(row, "inventory.unequip", inventory.unequip.bind(index))
		if entry.slot == &"pda":
			var action := "inventory.light_off" if inventory.pda_light_on else "inventory.light_on"
			_add_button(row, action, inventory.toggle_pda_light)
	elif not slots.is_empty():
		var equip := _add_button(row, "inventory.equip", inventory.equip.bind(index))
		equip.disabled = slots.all(func(slot: StringName): return inventory.get_slot_item(slot) != &"")
	_add_button(row, "inventory.drop", inventory_system.drop.bind(_unit, index))

func _item_row(parent: VBoxContainer, id: StringName) -> HBoxContainer:
	var item: Dictionary = ItemCatalog.ITEMS[id]
	var row := HBoxContainer.new()
	parent.add_child(row)
	var icon := TextureRect.new()
	icon.custom_minimum_size = Vector2(24, 24)
	icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	icon.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	icon.texture = item.icon
	row.add_child(icon)
	var caption := _add_caption(row, item.name)
	caption.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	caption.text_overrun_behavior = TextServer.OVERRUN_TRIM_CHAR
	caption.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	caption.mouse_filter = Control.MOUSE_FILTER_PASS
	caption.tooltip_text = tr(item.name)
	var description: String = item.get("description", "")
	if not description.is_empty():
		caption.tooltip_text += "\n" + tr(description)
	var weight := _add_caption(row, tr("inventory.item_weight") % (item.weight_grams / 1000.0))
	weight.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
	weight.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	return row

func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready() and is_instance_valid(_unit):
		_refresh()

func _add_caption(parent: Container, caption: String) -> Label:
	var label := CAPTION.instantiate() as Label
	label.text = caption
	parent.add_child(label)
	return label

func _add_button(parent: Container, action_name: String, action: Callable) -> Button:
	var button := BUTTON.instantiate() as UIButton
	button.icon = _action_icons[action_name]
	button.tooltip_text = action_name
	button.custom_minimum_size = Vector2(32, 28)
	button.icon_alignment = HORIZONTAL_ALIGNMENT_CENTER
	button.focus_mode = Control.FOCUS_NONE
	button.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	button.add_theme_color_override("icon_disabled_color", Color(1.0, 1.0, 1.0, 0.4))
	for style_name: StringName in BUTTON_STYLES:
		if not _action_styles.has(style_name):
			var style := button.get_theme_stylebox(style_name).duplicate() as StyleBox
			style.content_margin_left = 8.0
			style.content_margin_right = 8.0
			_action_styles[style_name] = style
		button.add_theme_stylebox_override(style_name, _action_styles[style_name])
	button.button_sounds = button_sounds
	button.pressed.connect(action)
	parent.add_child(button)
	return button

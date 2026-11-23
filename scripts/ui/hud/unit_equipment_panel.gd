extends VBoxContainer

const CAPTION := preload("res://scenes/ui/caption.tscn")

var _unit: CharacterUnit
var _slots: Dictionary[StringName, Label] = {}

@onready var _scroll: ScrollContainer = %Scroll
@onready var _rows: VBoxContainer = %Slots

func _ready() -> void:
	for slot: StringName in ItemCatalog.SLOTS:
		var row := CAPTION.instantiate() as Label
		row.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
		row.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		_rows.add_child(row)
		_slots[slot] = row

func show_unit(unit: CharacterUnit) -> void:
	if unit == _unit:
		return
	clear_unit()
	_unit = unit
	_unit.inventory.changed.connect(_refresh)
	_scroll.scroll_vertical = 0
	_refresh()

func clear_unit() -> void:
	if is_instance_valid(_unit):
		_unit.inventory.changed.disconnect(_refresh)
	_unit = null

func _refresh() -> void:
	for slot: StringName in _slots:
		var id := _unit.inventory.get_slot_item(slot)
		var item_name := tr(ItemCatalog.ITEMS[id].name) if id != &"" else "—"
		_slots[slot].text = "%s: %s" % [tr("inventory.%s" % slot), item_name]

func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready() and is_instance_valid(_unit):
		_refresh()

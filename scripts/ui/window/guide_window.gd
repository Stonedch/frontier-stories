extends FloatingWindow

const GameClock := preload("res://scripts/time/game_clock.gd")
const PerkCatalog := preload("res://scripts/game/perks/perk_catalog.gd")
const CAPTION_SCENE := preload("res://scenes/ui/caption.tscn")
const SECTION_SCENE := preload("res://scenes/ui/collapsible_section.tscn")

var _season_order: Label

@onready var _sections: VBoxContainer = %Sections

func _ready() -> void:
	super()
	var seasons := _add_section(_sections, "guide.seasons")
	_season_order = _add_label(seasons, "")
	_season_order.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
	_update_season_order()
	_add_label(seasons, "guide.seasons_intro")

	var perks := _add_section(_sections, "perks.title")
	for group: StringName in PerkCatalog.GROUPS:
		var rows := _add_section(perks, "perks.group.%s" % group)
		for perk: StringName in PerkCatalog.GROUPS[group]:
			var details := _add_section(rows, "perks.name.%s" % perk)
			_add_label(details, "perks.description.%s" % perk)

func _add_section(parent: VBoxContainer, title_key: String) -> VBoxContainer:
	var section := SECTION_SCENE.instantiate() as CollapsibleSection
	section.title = title_key
	var header: Button = section.get_node("Header")
	header.focus_mode = Control.FOCUS_NONE
	header.add_theme_font_size_override("font_size", 16)
	parent.add_child(section)
	section.content.add_theme_constant_override("margin_left", 8)
	section.content.add_theme_constant_override("margin_right", 0)
	var rows := VBoxContainer.new()
	rows.add_theme_constant_override("separation", 4)
	section.content.add_child(rows)
	return rows

func _add_label(parent: VBoxContainer, caption: String) -> Label:
	var label := CAPTION_SCENE.instantiate() as Label
	label.text = caption
	label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	parent.add_child(label)
	return label

func _update_season_order() -> void:
	var names := PackedStringArray()
	for season: String in GameClock.SEASONS:
		names.append(tr(season))
	_season_order.text = " → ".join(names)

func _notification(what: int) -> void:
	super(what)
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_instance_valid(_season_order):
		_update_season_order()

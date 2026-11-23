class_name CollapsibleSection
extends VBoxContainer

@export var title := ""
@export var starts_expanded := false

@onready var content: MarginContainer = $Body
@onready var _header: Button = $Header
@onready var _indicator: Label = _header.get_node_or_null("Indicator")

func _ready() -> void:
	_header.set_pressed_no_signal(starts_expanded)
	_header.toggled.connect(_set_expanded)
	_set_expanded(starts_expanded)

func _set_expanded(expanded: bool) -> void:
	var marker := "−" if expanded else "+"
	if _indicator != null:
		_header.text = tr(title)
		_indicator.text = marker
	else:
		_header.text = marker + "  " + tr(title)
	content.visible = expanded

func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready():
		_set_expanded(_header.button_pressed)

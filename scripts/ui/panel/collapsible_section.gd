class_name CollapsibleSection
extends VBoxContainer

@export var title := ""
@export var starts_expanded := false

@onready var content: MarginContainer = $Body
@onready var _header: Button = $Header

func _ready() -> void:
	_header.set_pressed_no_signal(starts_expanded)
	_header.toggled.connect(_set_expanded)
	_set_expanded(starts_expanded)

func _set_expanded(expanded: bool) -> void:
	_header.text = ("−  " if expanded else "+  ") + tr(title)
	content.visible = expanded

func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready():
		_set_expanded(_header.button_pressed)

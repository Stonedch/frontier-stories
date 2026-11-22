class_name CollapsiblePanel
extends PanelContainer

@export var title := ""
@export var starts_expanded := true
@export var adjacent_control: Control

@onready var content: VBoxContainer = $Content/Body/Scroll/Items
@onready var _resizer: PanelResizer = $ResizeHandles
@onready var _header: Button = $Content/Header
@onready var _indicator: Label = $Content/Header/Indicator
@onready var _body: HBoxContainer = $Content/Body

func _ready() -> void:
	_resizer.reserve_space_for(adjacent_control)
	_header.text = title
	_header.set_pressed_no_signal(starts_expanded)
	_header.toggled.connect(_set_expanded)
	_set_expanded(starts_expanded)

func _set_expanded(expanded: bool) -> void:
	_body.visible = expanded
	_indicator.text = "−" if expanded else "+"

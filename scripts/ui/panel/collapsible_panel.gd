class_name CollapsiblePanel
extends PanelContainer

@export var title := ""
@export var starts_expanded := true
@export var adjacent_control: Control
@export var expanded_tooltip := ""
@export var collapsed_tooltip := ""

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
	if not expanded_tooltip.is_empty() or not collapsed_tooltip.is_empty():
		_header.tooltip_text = expanded_tooltip if expanded else collapsed_tooltip

func resize_with_column(column: Control, panel_above: CollapsiblePanel = null) -> void:
	_resizer.resize_with_column(column, panel_above._resizer if panel_above != null else null)

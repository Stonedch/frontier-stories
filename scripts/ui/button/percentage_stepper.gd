class_name PercentageStepper
extends HBoxContainer

signal value_changed(percent: float)

@export_range(1.0, 100.0, 1.0) var step := 5.0
@export var minimum := 0.0
@export var maximum := 100.0

var _percent := 0.0

@onready var _value_label: Label = $Value

func _ready() -> void:
	$Decrease.pressed.connect(_adjust.bind(-1.0))
	$Increase.pressed.connect(_adjust.bind(1.0))
	_update_label()

func set_value_no_signal(percent: float) -> void:
	_percent = clampf(percent, minimum, maximum)
	if is_node_ready():
		_update_label()

func _adjust(direction: float) -> void:
	var previous := _percent
	set_value_no_signal(_percent + direction * step)
	if _percent != previous:
		value_changed.emit(_percent)

func _update_label() -> void:
	_value_label.text = "%d%%" % roundi(_percent)

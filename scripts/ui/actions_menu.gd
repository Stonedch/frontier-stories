extends "res://scripts/ui/bottom_bar_button.gd"

const Actions = preload("res://scripts/ui/action_bar.gd")
@export var actions: Actions
@export var inventory_menu: Button

func _ready() -> void:
	super._ready()
	text = "Действия"
	inventory_menu.toggled.connect(_on_inventory_toggled)
	toggled.connect(_on_actions_toggled)

func _on_actions_toggled(opened: bool) -> void:
	if opened:
		inventory_menu.button_pressed = false
	actions.visible = opened

func _on_inventory_toggled(opened: bool) -> void:
	if opened:
		button_pressed = false

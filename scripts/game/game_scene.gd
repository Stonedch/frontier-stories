extends Node2D

func _ready() -> void:
	SessionSaves.apply_pending(self)

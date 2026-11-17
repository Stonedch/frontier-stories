class_name System
extends RefCounted

var entities: EntityManager

func _init(manager: EntityManager) -> void:
	entities = manager
	GameLog.info(get_script().get_global_name(), "System initialized")

func update(_delta: float) -> void:
	pass

func physics_update(_delta: float) -> void:
	pass

func shutdown() -> void:
	pass

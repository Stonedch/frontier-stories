class_name Entity
extends RefCounted

signal component_changed(key: String)

var id: int
# Translation key, or a literal name for entities named at runtime.
var name: String
var prototype_id: String = ""
var _components: Dictionary[String, Component] = {}
var components: Dictionary[String, Component]:
	get:
		return _components.duplicate()

func _init(entity_id: int, entity_name: String = "Entity") -> void:
	id = entity_id
	name = entity_name

func get_display_name() -> String:
	return TranslationServer.translate(name)

func add_component(component: Component) -> void:
	var key: String = component.get_script().resource_path
	_components[key] = component
	component_changed.emit(key)
	GameLog.info("Entity #%d" % id, "Component added: %s" % key.get_file())

func get_component(component_script: Script) -> Component:
	return _components.get(component_script.resource_path)

func has_component(component_script: Script) -> bool:
	return _components.has(component_script.resource_path)

func remove_component(component_script: Script) -> void:
	var key := component_script.resource_path
	if _components.erase(key):
		component_changed.emit(key)
		GameLog.info("Entity #%d" % id, "Component removed: %s" % key.get_file())

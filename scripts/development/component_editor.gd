class_name ComponentEditor
extends RefCounted

const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const Equipment = preload("res://scripts/components/equipment_component.gd")
const Equippable = preload("res://scripts/components/equippable_component.gd")
var ecs: ECS
var last_error: String = ""

func _init(controller: ECS) -> void:
	ecs = controller

func component_types() -> PackedStringArray:
	return ecs.prototypes.get_component_types()

func component(entity_id: int, type: String) -> Component:
	var entity := ecs.entities.get_entity(entity_id)
	var script := ecs.prototypes.get_component_script(type)
	return entity.get_component(script) if entity != null and script != null else null

func default_configuration(type: String) -> Dictionary:
	var script := ecs.prototypes.get_component_script(type)
	if script == null:
		return {}
	var instance := script.new() as Component
	return instance.get_configuration()

func apply(entity_id: int, type: String, data: Dictionary, expected: Component, adding: bool) -> Error:
	last_error = ""
	var entity := ecs.entities.get_entity(entity_id)
	if not GameSettings.developer_mode or entity == null:
		return _fail("Сущность недоступна или режим разработчика выключен.")
	var script := ecs.prototypes.get_component_script(type)
	if script == null:
		return _fail("Компонент не зарегистрирован.")
	var current := entity.get_component(script)
	if (adding and current != null) or (not adding and (current == null or current != expected)):
		return _fail("Компонент изменился. Обновите список.")
	# Validate a separate instance before touching the live component.
	var candidate := script.new() as Component
	if candidate.configure(data.duplicate(true)) != OK:
		return _fail("Параметры не прошли проверку компонента.")
	if current is Equippable and candidate.slot != current.slot and _is_equipped(entity_id):
		return _fail("Сначала выбросьте этот предмет.")
	if adding:
		entity.add_component(candidate)
	else:
		# Configure in place: preserve unrelated state such as a movement path.
		if current.configure(data.duplicate(true)) != OK:
			return _fail("Не удалось применить параметры компонента.")
		entity.component_changed.emit(script.resource_path)
		GameLog.info("ComponentEditor", "Updated %s on entity #%d" % [type, entity_id])
	return OK

func remove(entity_id: int, type: String, expected: Component) -> Error:
	last_error = ""
	var entity := ecs.entities.get_entity(entity_id)
	if not GameSettings.developer_mode or entity == null:
		return _fail("Сущность недоступна или режим разработчика выключен.")
	var script := ecs.prototypes.get_component_script(type)
	if script == null:
		return _fail("Компонент не зарегистрирован.")
	if expected == null or entity.get_component(script) != expected:
		return _fail("Компонент изменился. Обновите список.")
	if expected is Equipment and not expected.slots.is_empty():
		return _fail("Сначала выбросьте экипированные предметы.")
	if expected is Equippable and _is_equipped(entity_id):
		return _fail("Сначала выбросьте этот предмет.")
	entity.remove_component(script)
	return OK

func _is_equipped(item_id: int) -> bool:
	for owner in ecs.entities.get_entities_with(Equipment):
		var equipment := owner.get_component(Equipment) as Equipment
		for equipped in equipment.slots.values():
			if equipped.item_id == item_id:
				return true
	return false

func _fail(message: String) -> Error:
	last_error = TranslationServer.translate(message)
	return ERR_INVALID_DATA

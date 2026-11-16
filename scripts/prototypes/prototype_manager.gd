class_name PrototypeManager
extends RefCounted

var last_error: String = ""
var _components: Dictionary[String, Script] = {}
var _prototypes: Dictionary[String, Dictionary] = {}
var _sources: Dictionary[String, String] = {}

func register_component(type: String, component_script: Script) -> Error:
	if type.strip_edges().is_empty() or _components.has(type) or component_script == null or not component_script.can_instantiate():
		return _fail("Invalid or duplicate component registration: '%s'" % type)
	var instance = component_script.new()
	if not instance is Component:
		return _fail("Component '%s' must extend Component" % type)
	_components[type] = component_script
	last_error = ""
	return OK

func load_components(path: String) -> Error:
	var file := FileAccess.open(path, FileAccess.READ)
	if file == null:
		return _fail("Cannot read component registry: %s" % path)
	var json := JSON.new()
	if json.parse(file.get_as_text()) != OK:
		return _fail("%s:%d: %s" % [path, json.get_error_line(), json.get_error_message()])
	if not json.data is Array:
		return _fail("%s: component registry must be an array" % path)
	# Commit only after the entire registry has passed validation.
	var pending := PrototypeManager.new()
	for index in range(json.data.size()):
		var entry = json.data[index]
		var context := "%s: entry %d" % [path, index + 1]
		if not entry is Dictionary or not entry.get("type") is String or not entry.get("script") is String:
			return _fail("%s: expected string 'type' and 'script'" % context)
		for key in entry:
			if key not in ["type", "script"]:
				return _fail("%s: unknown field '%s'" % [context, key])
		var type: String = entry.type
		var script_path: String = entry.script
		context += " [%s]" % type
		if _components.has(type) or pending._components.has(type):
			return _fail("%s: duplicate component type" % context)
		if not script_path.begins_with("res://") or not ResourceLoader.exists(script_path, "Script"):
			return _fail("%s: script does not exist: %s" % [context, script_path])
		var script := load(script_path) as Script
		if pending.register_component(type, script) != OK:
			return _fail("%s: %s (%s)" % [context, pending.last_error, script_path])
	_components.merge(pending._components)
	last_error = ""
	return OK

func load_directory(path: String = "res://resources/prototypes/entities") -> Error:
	var directory := DirAccess.open(path)
	if directory == null:
		return _fail("Cannot open prototype directory: %s" % path)
	var names := directory.get_directories()
	names.sort()
	for name in names:
		var error := load_directory(path.path_join(name))
		if error != OK:
			return error
	names = directory.get_files()
	names.sort()
	for name in names:
		if name.get_extension().to_lower() == "json":
			var error := load_file(path.path_join(name))
			if error != OK:
				return error
	last_error = ""
	return OK

func load_file(path: String) -> Error:
	var file := FileAccess.open(path, FileAccess.READ)
	if file == null:
		return _fail("Cannot read prototype: %s" % path)
	var json := JSON.new()
	if json.parse(file.get_as_text()) != OK:
		return _fail("%s:%d: %s" % [path, json.get_error_line(), json.get_error_message()])
	if not json.data is Dictionary:
		return _fail("%s: expected one prototype object" % path)
	var data: Dictionary = json.data
	var id = data.get("id")
	if not id is String or id.strip_edges().is_empty():
		return _fail("%s: 'id' must be a nonempty string" % path)
	var context := "%s [%s]" % [path, id]
	if _prototypes.has(id):
		return _fail("%s: duplicate ID, already loaded from %s" % [context, _sources[id]])
	for key in data:
		if key not in ["id", "name", "components"]:
			return _fail("%s: unknown field '%s'" % [context, key])
	if not data.get("name", id) is String or not data.get("components") is Array:
		return _fail("%s: expected string 'name' and array 'components'" % context)
	if _build_components(data.components, context) == null:
		return ERR_INVALID_DATA
	_prototypes[id] = data.duplicate(true)
	_sources[id] = path
	last_error = ""
	return OK

func spawn(id: String, entities: EntityManager) -> Entity:
	if not _prototypes.has(id):
		_fail("Unknown prototype: '%s'" % id)
		return null
	var data := _prototypes[id]
	var components = _build_components(data.components, "%s [%s]" % [_sources[id], id])
	if components == null:
		return null
	var entity := entities.create_entity(data.get("name", id))
	entity.prototype_id = id
	for component in components:
		entity.add_component(component)
	last_error = ""
	return entity

func _build_components(definitions: Array, context: String) -> Variant:
	var result: Array[Component] = []
	var seen: Dictionary = {}
	for definition in definitions:
		if not definition is Dictionary or not definition.get("type") is String:
			_fail("%s: each component requires a string 'type'" % context)
			return null
		var type: String = definition.type
		if not _components.has(type):
			_fail("%s: unknown component '%s'" % [context, type])
			return null
		var script := _components[type]
		if seen.has(script.resource_path):
			_fail("%s: duplicate component '%s'" % [context, type])
			return null
		seen[script.resource_path] = true
		var fields: Dictionary = definition.duplicate(true)
		fields.erase("type")
		var component: Component = script.new()
		if component.configure(fields) != OK:
			_fail("%s: invalid parameters for component '%s'" % [context, type])
			return null
		result.append(component)
	return result

func _fail(message: String) -> Error:
	last_error = message
	push_error(message)
	return ERR_INVALID_DATA

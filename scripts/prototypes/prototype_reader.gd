@tool
class_name PrototypeReader
extends RefCounted

# Data-only access: safe for editor previews without instantiating ECS scripts.
var last_error: String = ""

func read_file(path: String) -> Dictionary:
	last_error = ""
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
	for key in data:
		if key not in ["id", "name", "components"]:
			return _fail("%s: unknown field '%s'" % [context, key])
	if not data.get("name", id) is String or not data.get("components") is Array:
		return _fail("%s: expected string 'name' and array 'components'" % context)
	var seen: Dictionary = {}
	for component in data.components:
		if not component is Dictionary or not component.get("type") is String:
			return _fail("%s: each component requires a string 'type'" % context)
		if component.type.strip_edges().is_empty() or seen.has(component.type):
			return _fail("%s: empty or duplicate component type '%s'" % [context, component.type])
		seen[component.type] = true
	return data

func find(id: String, directory: String) -> Dictionary:
	last_error = ""
	var paths: Array[String] = []
	if not _collect_files(directory, paths):
		return {}
	var found: Dictionary = {}
	for path in paths:
		var data := read_file(path)
		if data.is_empty():
			return {}
		if data.id == id:
			if not found.is_empty():
				return _fail("Duplicate prototype ID '%s' in %s" % [id, directory])
			found = data
	if found.is_empty():
		return _fail("Unknown prototype '%s' in %s" % [id, directory])
	return found

func _collect_files(path: String, result: Array[String]) -> bool:
	var directory := DirAccess.open(path)
	if directory == null:
		_fail("Cannot open prototype directory: %s" % path)
		return false
	var names := directory.get_directories()
	names.sort()
	for name in names:
		if not _collect_files(path.path_join(name), result):
			return false
	names = directory.get_files()
	names.sort()
	for name in names:
		if name.get_extension().to_lower() == "json":
			result.append(path.path_join(name))
	return true

func _fail(message: String) -> Dictionary:
	last_error = message
	return {}

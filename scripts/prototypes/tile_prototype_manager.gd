@tool
class_name TilePrototypeManager
extends RefCounted

const Patterns = preload("res://scripts/maps/wall_patterns.gd")
const DEFAULT_DIRECTORY := "res://resources/prototypes/tiles"

var last_error: String = ""
var _prototypes: Dictionary[String, Dictionary] = {}
var _source_ids: Dictionary[int, String] = {}
var _source_paths: Dictionary[String, String] = {}

func load_directory(path: String = DEFAULT_DIRECTORY, validate_textures: bool = true) -> Error:
	# Stage a full directory before replacing the current registry.
	var pending = get_script().new()
	if pending._read_directory(path, validate_textures) != OK:
		return _fail(pending.last_error)
	_prototypes = pending._prototypes
	_source_ids = pending._source_ids
	_source_paths = pending._source_paths
	last_error = ""
	return OK

func get_prototype(id: String) -> Dictionary:
	return _prototypes.get(id, {}).duplicate(true)

func get_all_prototypes(category: String = "") -> Array[Dictionary]:
	var result: Array[Dictionary] = []
	var ids := _prototypes.keys()
	ids.sort()
	for id in ids:
		# Tile categories follow the existing floors/walls prototype directories.
		if not category.is_empty() and not _source_paths[id].get_base_dir().split("/").has(category):
			continue
		result.append(_prototypes[id].duplicate(true))
	return result

func get_display_name(id: String) -> String:
	return TranslationServer.translate(_prototypes.get(id, {}).get("name", id))

func get_description(id: String) -> String:
	return TranslationServer.translate(_prototypes.get(id, {}).get("description", ""))

static func update_translations(tiles: TileSet) -> void:
	if tiles == null:
		return
	for index in range(tiles.get_source_count()):
		var source := tiles.get_source(tiles.get_source_id(index))
		if not source.has_meta("name_key"):
			continue
		var name := TranslationServer.translate(source.get_meta("name_key"))
		source.resource_name = name
		var terrain_set: int = source.get_meta("terrain_set", -1)
		if terrain_set >= 0:
			tiles.set_terrain_name(terrain_set, 0, name)

func create_tileset() -> TileSet:
	var tiles := TileSet.new()
	tiles.tile_size = Vector2i(Patterns.TILE_SIZE, Patterns.TILE_SIZE)
	tiles.add_physics_layer()
	tiles.set_physics_layer_collision_layer(0, 1)
	tiles.add_custom_data_layer()
	tiles.set_custom_data_layer_name(0, "prototype_id")
	tiles.set_custom_data_layer_type(0, TYPE_STRING)
	var source_ids := _source_ids.keys()
	source_ids.sort()
	for source_id in source_ids:
		var data := _prototypes[_source_ids[source_id]]
		var source := TileSetAtlasSource.new()
		source.resource_name = get_display_name(data.id)
		source.set_meta("name_key", data.get("name", data.id))
		source.set_meta("description_key", data.get("description", ""))
		source.texture = load(data.texture) as Texture2D
		if source.texture == null:
			_fail("Tile '%s': cannot load texture '%s'" % [data.id, data.texture])
			return null
		source.texture_region_size = tiles.tile_size
		source.set_meta("prototype_id", data.id)
		if data.get("transmits_light", false):
			source.set_meta("transmits_light", true)
		tiles.add_source(source, data.source_id)
		var terrain_set := -1
		var masks: Array[int] = [0]
		if data.has("autotile"):
			source.set_meta("wall_connections", true)
			terrain_set = tiles.get_terrain_sets_count()
			source.set_meta("terrain_set", terrain_set)
			tiles.add_terrain_set()
			tiles.set_terrain_set_mode(terrain_set, TileSet.TERRAIN_MODE_MATCH_CORNERS_AND_SIDES)
			tiles.add_terrain(terrain_set)
			tiles.set_terrain_name(terrain_set, 0, get_display_name(data.id))
			tiles.set_terrain_color(terrain_set, 0, Color("708090"))
			masks = Patterns.masks
		for mask in masks:
			var coords := Patterns.atlas_coords(mask) if terrain_set >= 0 else Vector2i.ZERO
			source.create_tile(coords)
			var tile := source.get_tile_data(coords, 0)
			tile.set_custom_data("prototype_id", data.id)
			if terrain_set >= 0:
				tile.terrain_set = terrain_set
				tile.terrain = 0
				for index in range(Patterns.PEERING_BITS.size()):
					tile.set_terrain_peering_bit(Patterns.PEERING_BITS[index], 0 if mask & (1 << index) else -1)
			if data.collision:
				var half := Patterns.TILE_SIZE * 0.5
				tile.set_collision_polygons_count(0, 1)
				tile.set_collision_polygon_points(0, 0, PackedVector2Array([
					Vector2(-half, -half), Vector2(half, -half), Vector2(half, half), Vector2(-half, half)]))
	last_error = ""
	return tiles

func _read_directory(path: String, validate_textures: bool) -> Error:
	var directory := DirAccess.open(path)
	if directory == null:
		return _fail("Cannot open tile prototype directory: %s" % path)
	var names := directory.get_directories()
	names.sort()
	for name in names:
		if _read_directory(path.path_join(name), validate_textures) != OK:
			return ERR_INVALID_DATA
	names = directory.get_files()
	names.sort()
	for name in names:
		if name.get_extension().to_lower() == "json":
			if _read_file(path.path_join(name), validate_textures) != OK:
				return ERR_INVALID_DATA
	return OK

func _read_file(path: String, validate_textures: bool) -> Error:
	var file := FileAccess.open(path, FileAccess.READ)
	if file == null:
		return _fail("Cannot read tile prototype: %s" % path)
	var json := JSON.new()
	if json.parse(file.get_as_text()) != OK:
		return _fail("%s:%d: %s" % [path, json.get_error_line(), json.get_error_message()])
	if not json.data is Dictionary:
		return _fail("%s: expected one tile prototype object" % path)
	var data: Dictionary = json.data
	for key in data:
		if key not in ["id", "name", "description", "source_id", "texture", "collision", "autotile",
				"transmits_light"]:
			return _fail("%s: unknown tile field '%s'" % [path, key])
	if not data.get("id") is String or data.id.strip_edges().is_empty():
		return _fail("%s: expected nonempty string 'id'" % path)
	var context := "%s [%s]" % [path, data.id]
	if not data.get("name", data.id) is String or not data.get("description", "") is String:
		return _fail("%s: 'name' and 'description' must be strings" % context)
	if _prototypes.has(data.id):
		return _fail("%s: duplicate prototype ID" % context)
	var source_id = data.get("source_id")
	if not (source_id is float or source_id is int):
		return _fail("%s: 'source_id' must be a nonnegative integer" % context)
	if not is_finite(float(source_id)) or source_id < 0 or source_id > 2147483647 or source_id != floor(source_id):
		return _fail("%s: 'source_id' must be a nonnegative 32-bit integer" % context)
	data.source_id = int(source_id)
	if _source_ids.has(data.source_id):
		return _fail("%s: duplicate source_id %d" % [context, data.source_id])
	if not data.get("collision") is bool:
		return _fail("%s: 'collision' must be a boolean" % context)
	if not data.get("transmits_light", false) is bool:
		return _fail("%s: 'transmits_light' must be a boolean" % context)
	if not _valid_texture_path(data.get("texture")):
		return _fail("%s: invalid texture path" % context)
	if data.has("autotile"):
		var config = data.autotile
		if not config is Dictionary or config.get("type") != "wall_corners":
			return _fail("%s: unsupported autotile configuration" % context)
		for key in config:
			if key not in ["type", "corner_textures"]:
				return _fail("%s: unknown autotile field '%s'" % [context, key])
		var corners = config.get("corner_textures")
		if not corners is Dictionary or corners.size() != 5:
			return _fail("%s: expected corner textures 0, 1, 2, 5, 6" % context)
		for state in ["0", "1", "2", "5", "6"]:
			if not _valid_texture_path(corners.get(state)):
				return _fail("%s: invalid corner texture '%s'" % [context, state])
			var exists := ResourceLoader.exists(corners[state], "Texture2D") if validate_textures else FileAccess.file_exists(corners[state])
			if not exists:
				return _fail("%s: missing corner texture '%s'" % [context, state])
	if validate_textures:
		if not ResourceLoader.exists(data.texture, "Texture2D"):
			return _fail("%s: missing texture '%s'" % [context, data.texture])
		var texture := load(data.texture) as Texture2D
		var required := Vector2(256, 192) if data.has("autotile") else Vector2(32, 32)
		if texture == null or texture.get_size() != required:
			return _fail("%s: expected texture size %s" % [context, required])
	_source_paths[data.id] = path
	_prototypes[data.id] = data
	_source_ids[data.source_id] = data.id
	return OK

func _valid_texture_path(path: Variant) -> bool:
	return path is String and path.begins_with("res://") and path.get_extension().to_lower() == "png"

func _fail(message: String) -> Error:
	last_error = message
	return ERR_INVALID_DATA

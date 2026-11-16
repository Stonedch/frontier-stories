extends SceneTree

const Patterns = preload("res://scripts/maps/wall_patterns.gd")
const TilePrototypes = preload("res://scripts/prototypes/tile_prototype_manager.gd")
const TILESET_PATH := "res://resources/tilesets/station.tres"
const FRAME_ORIGINS := [Vector2i(0, 0), Vector2i(0, 1), Vector2i(1, 0), Vector2i(1, 1)]

func _init() -> void:
	var arguments := OS.get_cmdline_user_args()
	var manager := TilePrototypes.new()
	var atlas_only := "--atlas-only" in arguments
	if manager.load_directory(TilePrototypes.DEFAULT_DIRECTORY, not atlas_only) != OK:
		push_error(manager.last_error)
		quit(1)
		return
	if atlas_only:
		for data in manager.get_all_prototypes():
			if data.has("autotile"):
				_build_atlas(data)
	elif "--resources-only" in arguments:
		var tiles := manager.create_tileset()
		if tiles == null:
			push_error(manager.last_error)
			quit(1)
			return
		var uid := ResourceLoader.get_resource_uid(TILESET_PATH)
		assert(ResourceSaver.save(tiles, TILESET_PATH) == OK)
		if uid != ResourceUID.INVALID_ID:
			assert(ResourceSaver.set_uid(TILESET_PATH, uid) == OK)
		print("Built prototype TileSet: ", TILESET_PATH)
	else:
		push_error("Choose --atlas-only or --resources-only (import the atlas between stages)")
		quit(1)
		return
	quit()

func _build_atlas(data: Dictionary) -> void:
	var images: Dictionary[int, Image] = {}
	for state in [0, 1, 2, 5, 6]:
		var path := ProjectSettings.globalize_path(data.autotile.corner_textures[str(state)])
		images[state] = Image.load_from_file(path)
		assert(images[state] != null and images[state].get_size() == Vector2i(64, 64))
		images[state].convert(Image.FORMAT_RGBA8)
	var rows := ceili(float(Patterns.masks.size()) / Patterns.ATLAS_COLUMNS)
	var atlas := Image.create(Patterns.ATLAS_COLUMNS * Patterns.TILE_SIZE, rows * Patterns.TILE_SIZE, false, Image.FORMAT_RGBA8)
	atlas.fill(Color.TRANSPARENT)
	for mask in Patterns.masks:
		var destination := Patterns.atlas_coords(mask) * Patterns.TILE_SIZE
		for corner in range(4):
			var state := 0
			if mask & (1 << corner):
				state |= 1
			if mask & (1 << ((corner + 1) % 4)):
				state |= 2
			if state == 3:
				state = 6 if mask & (1 << (corner + 4)) else 5
			var region := Rect2i(FRAME_ORIGINS[corner] * Patterns.TILE_SIZE, Vector2i(32, 32))
			atlas.blend_rect(images[state], region, destination)
	assert(atlas.save_png(data.texture) == OK)
	print("Built wall atlas for ", data.id, ": ", data.texture)

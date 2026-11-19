class_name SpriteComponent
extends Component

var _configuration: Dictionary = {}
var texture: Texture2D
var uniform_sheet: Texture2D:
	set(value):
		if uniform_sheet != value:
			uniform_sheet = value
			_uniform_frames.clear()
var _uniform_frames: Dictionary[String, AtlasTexture] = {}
var brightness := 1.0
var _direction_textures: Dictionary[String, Texture2D] = {}
var direction: String = "south":
	set(value):
		direction = value
		if _direction_textures.has(value):
			texture = _direction_textures[value]

const DIRECTIONS := ["south", "north", "east", "west"]
const UNIFORM_FRAME_SIZE := Vector2(32, 32)
static var _frame_cache: Dictionary[String, Array] = {}

func get_uniform_texture(facing: String) -> Texture2D:
	if uniform_sheet == null:
		return null
	if not _uniform_frames.has(facing):
		var index := maxi(0, DIRECTIONS.find(facing))
		var frame := AtlasTexture.new()
		frame.atlas = uniform_sheet
		frame.region = Rect2(Vector2(index % 2, index >> 1) * UNIFORM_FRAME_SIZE, UNIFORM_FRAME_SIZE)
		frame.filter_clip = true
		_uniform_frames[facing] = frame
	return _uniform_frames[facing]

func configure(data: Dictionary) -> Error:
	for key in data:
		if key not in ["texture", "frame_size", "direction_frames", "direction", "brightness", "underlay", "overlay"]:
			return ERR_INVALID_DATA
	var brightness_value = data.get("brightness", 1.0)
	if not (brightness_value is int or brightness_value is float) or not is_finite(float(brightness_value)) or brightness_value < 0.0 or brightness_value > 1.0:
		return ERR_INVALID_DATA
	if not data.get("texture") is String:
		return ERR_INVALID_DATA
	var path: String = data.texture
	if not path.begins_with("res://") or not ResourceLoader.exists(path, "Texture2D"):
		return ERR_INVALID_DATA
	var source := load(path) as Texture2D
	if source == null:
		return ERR_INVALID_DATA
	var initial_direction = data.get("direction", "south")
	if not initial_direction is String or initial_direction not in DIRECTIONS:
		return ERR_INVALID_DATA
	var directional: Dictionary[String, Texture2D] = {}
	for layer in ["underlay", "overlay"]:
		if data.has(layer) and (not data[layer] is String or not data[layer].begins_with("res://")):
			return ERR_INVALID_DATA
	if data.has("direction_frames"):
		var size = data.get("frame_size", [32, 32])
		if not size is Array or size.size() != 2:
			return ERR_INVALID_DATA
		for value in size:
			if not _is_integer(value) or value < 1 or value > 4096:
				return ERR_INVALID_DATA
		var frame_size := Vector2i(int(size[0]), int(size[1]))
		if source.get_width() % frame_size.x != 0 or source.get_height() % frame_size.y != 0:
			return ERR_INVALID_DATA
		var columns := floori(float(source.get_width()) / frame_size.x)
		var count := columns * floori(float(source.get_height()) / frame_size.y)
		var mapping = data.direction_frames
		if not mapping is Dictionary or mapping.size() != DIRECTIONS.size():
			return ERR_INVALID_DATA
		for facing in DIRECTIONS:
			var frame = mapping.get(facing)
			if not _is_integer(frame) or frame < 0 or frame >= count:
				return ERR_INVALID_DATA
		var key := "%s:%dx%d" % [path, frame_size.x, frame_size.y]
		var underlay: String = data.get("underlay", "")
		var overlay: String = data.get("overlay", "")
		if not underlay.is_empty() or not overlay.is_empty():
			key = JSON.stringify([key, underlay, overlay])
		if not _frame_cache.has(key):
			var image := read_direction_sheet(source, underlay, overlay)
			if image == null:
				return ERR_INVALID_DATA
			var frames: Array[Texture2D] = []
			for index in range(count):
				var origin := Vector2i(index % columns, floori(float(index) / columns)) * frame_size
				frames.append(ImageTexture.create_from_image(image.get_region(Rect2i(origin, frame_size))))
			_frame_cache[key] = frames
		for facing in DIRECTIONS:
			directional[facing] = _frame_cache[key][int(mapping[facing])]
	elif data.has("frame_size") or data.has("underlay") or data.has("overlay"):
		return ERR_INVALID_DATA
	_configuration = data.duplicate(true)
	_direction_textures = directional
	brightness = float(brightness_value)
	texture = source
	direction = initial_direction
	return OK

static func read_direction_sheet(source: Texture2D, underlay: String, overlay: String) -> Image:
	var body := source.get_image()
	if body == null or (body.is_compressed() and body.decompress() != OK):
		return null
	if underlay.is_empty() and overlay.is_empty():
		return body
	body.convert(Image.FORMAT_RGBA8)
	var sheet := Image.create_empty(body.get_width(), body.get_height(), false, Image.FORMAT_RGBA8)
	for entry in [underlay, body, overlay]:
		var layer := body
		if entry is String:
			if entry.is_empty():
				continue
			if not ResourceLoader.exists(entry, "Texture2D"):
				return null
			var layer_texture := load(entry) as Texture2D
			if layer_texture == null or layer_texture.get_size() != source.get_size():
				return null
			layer = layer_texture.get_image()
			if layer == null or (layer.is_compressed() and layer.decompress() != OK):
				return null
			layer.convert(Image.FORMAT_RGBA8)
		var bounds := layer.get_used_rect()
		sheet.blend_rect(layer, bounds, bounds.position)
	return sheet

# UI portraits use a fixed facing independently of movement.
func get_direction_texture(facing: String = "south") -> Texture2D:
	return _direction_textures.get(facing, texture)

func _is_integer(value: Variant) -> bool:
	return (value is int or value is float) and is_finite(float(value)) and value == floor(float(value))

func get_configuration() -> Dictionary:
	var result := _configuration.duplicate(true)
	if not result.has("texture"):
		result["texture"] = texture.resource_path if texture != null else ""
	result["direction"] = direction
	return result

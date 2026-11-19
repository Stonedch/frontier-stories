@tool
class_name EntityMarker
extends Sprite2D

const Reader = preload("res://scripts/prototypes/prototype_reader.gd")
const LightEmitter = preload("res://scripts/components/light_emitter_component.gd")
const SpriteAppearance = preload("res://scripts/components/sprite_component.gd")

@export var squad_member: bool = false

@export var prototype_id: String = "":
	set(value):
		prototype_id = value
		if is_inside_tree() and Engine.is_editor_hint():
			refresh_preview()
@export_dir var prototypes_directory: String = "res://resources/prototypes/entities":
	set(value):
		prototypes_directory = value
		if is_inside_tree() and Engine.is_editor_hint():
			refresh_preview()
@export_tool_button("Refresh prototype preview") var refresh_action: Callable = refresh_preview

var _preview_error: String = ""
var _preview_light: Dictionary = {}

func _ready() -> void:
	texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	if Engine.is_editor_hint():
		refresh_preview()
	else:
		hide()

func refresh_preview() -> void:
	if not Engine.is_editor_hint():
		return
	texture = null
	_preview_error = ""
	_preview_light = {}
	if prototype_id.strip_edges().is_empty():
		_preview_error = "Specify a prototype ID."
	else:
		var reader := Reader.new()
		var data := reader.find(prototype_id, prototypes_directory)
		if data.is_empty():
			_preview_error = reader.last_error
		else:
			for component in data.components:
				if component.type == "LightEmitter":
					_preview_light = LightEmitter.read_settings(component)
				elif component.type == "Sprite":
					var path = component.get("texture")
					if path is String and ResourceLoader.exists(path, "Texture2D"):
						texture = load(path) as Texture2D
						var size = component.get("frame_size")
						var frames = component.get("direction_frames")
						if size is Array and size.size() == 2 and frames is Dictionary:
							var frame_size := Vector2i(int(size[0]), int(size[1]))
							if frame_size.x > 0 and frame_size.y > 0 and texture != null:
								var columns := floori(float(texture.get_width()) / frame_size.x)
								var rows := floori(float(texture.get_height()) / frame_size.y)
								var frame: int = int(frames.get(component.get("direction", "south"), 0))
								if columns > 0 and frame >= 0 and frame < columns * rows:
									if component.has("underlay") or component.has("overlay"):
										var sheet := SpriteAppearance.read_direction_sheet(texture, str(component.get("underlay", "")), str(component.get("overlay", "")))
										texture = ImageTexture.create_from_image(sheet) if sheet != null else null
									if texture == null:
										continue
									var preview := AtlasTexture.new()
									preview.atlas = texture
									preview.region = Rect2(Vector2(Vector2i(frame % columns, floori(float(frame) / columns)) * frame_size), Vector2(frame_size))
									texture = preview
			if texture == null:
				_preview_error = "Prototype '%s' has no valid Sprite texture." % prototype_id
	update_configuration_warnings()
	queue_redraw()

func get_preview_light() -> Dictionary:
	return _preview_light

func _draw() -> void:
	if Engine.is_editor_hint() and texture == null:
		draw_rect(Rect2(-16, -16, 32, 32), Color.MAGENTA, false, 2)
		draw_line(Vector2(-8, 0), Vector2(8, 0), Color.MAGENTA, 2)
		draw_line(Vector2(0, -8), Vector2(0, 8), Color.MAGENTA, 2)

func _get_configuration_warnings() -> PackedStringArray:
	var warnings := PackedStringArray()
	if not _preview_error.is_empty():
		warnings.append(_preview_error)
	if not scale.is_equal_approx(Vector2.ONE):
		warnings.append("Entity transforms support position and rotation only; use scale (1, 1).")
	return warnings

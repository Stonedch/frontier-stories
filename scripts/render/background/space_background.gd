class_name SpaceBackground
extends Node2D

const Textures = preload("background_textures.gd")
const Stars = preload("background_stars.gd")
const DriftingObjects = preload("background_drifting_objects.gd")

var _layers: Array[Dictionary] = []
var _last_view_transform := Transform2D.IDENTITY
var _last_view_rect := Rect2()
var _last_draw_time := 0.0
var _redraw_interval: float
var _background_redraw_elapsed := 0.0
var _drifting_objects: DriftingObjects

@onready var _backdrop := get_parent() as SpaceBackdrop

func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	z_index = -100
	texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
	var backdrop := _backdrop
	if backdrop == null:
		push_error("SpaceBackground requires a SpaceBackdrop parent.")
		set_process(false)
		return
	_redraw_interval = 1.0 / maxf(backdrop.redraw_rate, 1.0)
	if backdrop.base_texture != null:
		_layers.append({"texture": backdrop.base_texture, "slowness": backdrop.base_slowness})
	_layers.append({
		"texture": Textures.generate_dust_layer(),
		"slowness": backdrop.dust_slowness,
		"drift": backdrop.dust_drift,
	})
	for config in backdrop.star_layers:
		var twinkling_stars: Array[Vector2i] = []
		var layer := {
			"texture": Textures.generate_starfield(config, twinkling_stars),
			"slowness": config.get("slowness", 1.0),
			"twinkling_stars": twinkling_stars,
		}
		if config.get("binary_stars", false):
			layer.binary_stars = Textures.generate_star_centers(backdrop.binary_star_grid, backdrop.binary_star_seed)
		if config.get("pulsars", false):
			layer.pulsars = Textures.generate_star_centers(backdrop.pulsar_grid, backdrop.pulsar_seed)
		if config.get("solar_systems", false):
			layer.solar_systems = Stars.generate_solar_systems()
		_layers.append(layer)
	_drifting_objects = DriftingObjects.new()
	queue_redraw()

func _process(delta: float) -> void:
	_background_redraw_elapsed += delta
	if _background_redraw_elapsed >= _redraw_interval:
		_background_redraw_elapsed = fmod(_background_redraw_elapsed, _redraw_interval)
		if _backdrop.animation_time != _last_draw_time:
			queue_redraw()

	var view_transform := get_global_transform_with_canvas()
	var view_rect := get_viewport_rect()
	if view_transform != _last_view_transform or view_rect != _last_view_rect:
		_last_view_transform = view_transform
		_last_view_rect = view_rect
		queue_redraw()

func _draw() -> void:
	if _drifting_objects == null:
		return
	var background_time := _backdrop.animation_time
	_last_draw_time = background_time
	var screen_to_local := get_global_transform_with_canvas().affine_inverse()
	var viewport_rect := get_viewport_rect()
	var top_left := screen_to_local * viewport_rect.position
	var bounds := Rect2(top_left, Vector2.ZERO)
	bounds = bounds.expand(screen_to_local * Vector2(viewport_rect.end.x, viewport_rect.position.y))
	bounds = bounds.expand(screen_to_local * viewport_rect.end)
	bounds = bounds.expand(screen_to_local * Vector2(viewport_rect.position.x, viewport_rect.end.y))
	var view_center := screen_to_local * viewport_rect.get_center()
	for layer in _layers:
		var texture: Texture2D = layer.texture
		var tile_size := texture.get_size()
		var origin: Vector2 = view_center * layer.slowness - tile_size * 0.5
		var drift: Vector2 = layer.get("drift", Vector2.ZERO)
		origin += (drift * background_time).posmodv(tile_size)
		var start := origin + ((bounds.position - origin) / tile_size).floor() * tile_size
		var tiles := ((bounds.end - start) / tile_size).ceil() + Vector2.ONE
		draw_texture_rect(texture, Rect2(start, tiles * tile_size), true)
		if layer.has("twinkling_stars"):
			Stars.draw_twinkling_stars(self, background_time, layer.twinkling_stars, start, tile_size, bounds)
		if layer.has("binary_stars"):
			Stars.draw_binary_stars(self, background_time, layer.binary_stars, start, tile_size, bounds)
		if layer.has("pulsars"):
			Stars.draw_pulsars(self, background_time, layer.pulsars, start, tile_size, bounds)
		if layer.has("solar_systems"):
			Stars.draw_solar_systems(self, background_time, layer.solar_systems, start, tile_size, bounds)

	_drifting_objects.draw(self, bounds, background_time)

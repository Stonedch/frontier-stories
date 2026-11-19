class_name SpaceBackground
extends Node2D

# SS14 Default: slowness 1 stays with the camera, 0 stays with the world.
const STARFIELD_SIZE := Vector2i(1920, 1080)
const SHOOTING_STAR_CELL_SIZE := Vector2i(480, 360)
const BLUE_STAR_COLOR := Color("#7e86bf")
const SHOOTING_STAR_TRAIL_PIXELS := 12
const BACKGROUND_REDRAW_INTERVAL := 1.0 / 24.0
const TWINKLING_STARS_PER_TILE := 28
const TWINKLE_HIGHLIGHT := Color("#b4bfff")
const DUST_TILE_SIZE := Vector2i(1280, 720)
const DUST_CELL_SIZE := Vector2i(1280, 240)
const DUST_COLORS := [
	Color("#8271b1"),
	Color("#628f9c"),
	Color("#ad7b72"),
]
const DISTANT_PLANET_COLORS := [
	Color("#967b8f"),
	Color("#71929d"),
	Color("#a88c74"),
	Color("#777eaa"),
	Color("#a27068"),
	Color("#779580"),
	Color("#a39a70"),
]
const DISTANT_STAR_COLORS := [
	Color("#e7c391"),
	Color("#dfa48c"),
	Color("#adc3ed"),
]
const STAR_LAYERS := [
	{"slowness": 0.996625, "seed": 3472, "mask": 3551, "dim": false},
	{"slowness": 0.989375, "seed": 3909, "mask": 3551, "dim": true},
	{"slowness": 0.987265625, "seed": 4810, "mask": 3551, "dim": false},
	{"slowness": 0.984352, "seed": 4920, "mask": 6734, "dim": true},
]

var _layers: Array[Dictionary] = []
var _last_view_transform := Transform2D.IDENTITY
var _last_view_rect := Rect2()
var _background_time := 0.0
var _background_redraw_elapsed := 0.0
var _shooting_stars: Array[ShootingStar] = []

class ShootingStar:
	var start: Vector2
	var velocity: Vector2

func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	z_index = -100
	texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
	_layers.append({"texture": preload("res://assets/backgrounds/space.png"), "slowness": 0.998046875})
	_layers.append({"texture": _generate_dust_layer(), "slowness": 0.94, "drift": Vector2(5, -1)})
	for config: Dictionary in STAR_LAYERS:
		var twinkling_stars: Array[Vector2i] = []
		_layers.append({
			"texture": _generate_starfield(config, twinkling_stars),
			"slowness": config.slowness,
			"twinkling_stars": twinkling_stars,
		})
	_generate_shooting_star_paths()
	queue_redraw()

func _process(delta: float) -> void:
	_background_time += delta
	_background_redraw_elapsed += delta
	if _background_redraw_elapsed >= BACKGROUND_REDRAW_INTERVAL:
		_background_redraw_elapsed = fmod(_background_redraw_elapsed, BACKGROUND_REDRAW_INTERVAL)
		queue_redraw()

	# Camera movement, zoom, rotation and viewport resizing all change this view.
	var view_transform := get_global_transform_with_canvas()
	var view_rect := get_viewport_rect()
	if view_transform != _last_view_transform or view_rect != _last_view_rect:
		_last_view_transform = view_transform
		_last_view_rect = view_rect
		queue_redraw()

func _generate_dust_layer() -> Texture2D:
	var image := Image.create(DUST_TILE_SIZE.x, DUST_TILE_SIZE.y, false, Image.FORMAT_RGBA8)
	var rng := RandomNumberGenerator.new()
	rng.seed = 5643
	var noise := FastNoiseLite.new()
	noise.frequency = 0.065
	var cloud_index := 0
	for y in range(0, DUST_TILE_SIZE.y, DUST_CELL_SIZE.y):
		for x in range(0, DUST_TILE_SIZE.x, DUST_CELL_SIZE.x):
			var size := Vector2i(rng.randi_range(96, 172), rng.randi_range(42, 84))
			var room := DUST_CELL_SIZE - size
			var start := Vector2i(x, y) + Vector2i(rng.randi_range(8, room.x - 8),
				rng.randi_range(8, room.y - 8))
			noise.seed = rng.randi()
			_paint_dust_cloud(image, start, size, noise, DUST_COLORS[cloud_index % DUST_COLORS.size()])
			cloud_index += 1
	return ImageTexture.create_from_image(image)

func _paint_dust_cloud(image: Image, start: Vector2i, size: Vector2i, noise: FastNoiseLite,
		dust_color: Color) -> void:
	var half_size := Vector2(size) * 0.5
	for y in range(size.y):
		for x in range(size.x):
			var offset := (Vector2(x, y) - half_size) / half_size
			var envelope := maxf(0.0, 1.0 - offset.length_squared())
			var density := envelope * (0.46 + noise.get_noise_2d(x, y) * 0.95)
			var opacity := floorf(clampf((density - 0.18) * 0.37, 0.0, 0.24) / 0.04) * 0.04
			image.set_pixelv(start + Vector2i(x, y), Color(dust_color, opacity))

func _generate_shooting_star_paths() -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = 7361
	for y in range(0, STARFIELD_SIZE.y, SHOOTING_STAR_CELL_SIZE.y):
		for x in range(0, STARFIELD_SIZE.x, SHOOTING_STAR_CELL_SIZE.x):
			var star := ShootingStar.new()
			star.start = Vector2(x + rng.randf_range(0.0, SHOOTING_STAR_CELL_SIZE.x),
				y + rng.randf_range(0.0, SHOOTING_STAR_CELL_SIZE.y))
			var direction := -1.0 if rng.randf() < 0.5 else 1.0
			star.velocity = Vector2(direction * rng.randf_range(4.0, 8.0),
				rng.randf_range(1.5, 3.5))
			_shooting_stars.append(star)

func _draw() -> void:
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
		origin += (drift * _background_time).posmodv(tile_size)
		# Snap to the texture's repeat grid, including negative world coordinates.
		var start := origin + ((bounds.position - origin) / tile_size).floor() * tile_size
		var tiles := ((bounds.end - start) / tile_size).ceil() + Vector2.ONE
		draw_texture_rect(texture, Rect2(start, tiles * tile_size), true)
		if layer.has("twinkling_stars"):
			_draw_twinkling_stars(layer.twinkling_stars, start, tile_size, bounds)

	_draw_shooting_stars(bounds)

func _draw_shooting_stars(bounds: Rect2) -> void:
	var tile_size := Vector2(STARFIELD_SIZE)
	var visible_bounds := bounds.grow(SHOOTING_STAR_TRAIL_PIXELS + 1)
	for star in _shooting_stars:
		var head := (star.start + star.velocity * _background_time).posmodv(tile_size)
		var longest_axis := maxf(absf(star.velocity.x), absf(star.velocity.y))
		var pixel_step := star.velocity / longest_axis
		var first := head + ((visible_bounds.position - head) / tile_size).ceil() * tile_size
		var repeats := ((visible_bounds.end - first) / tile_size).ceil()
		for x in range(int(repeats.x)):
			for y in range(int(repeats.y)):
				_draw_shooting_star(first + Vector2(x, y) * tile_size, pixel_step)

func _draw_twinkling_stars(stars: Array[Vector2i], start: Vector2, tile_size: Vector2,
		bounds: Rect2) -> void:
	var glow_bounds := bounds.grow(1.0)
	for point in stars:
		var period := 2.4 + float(point.y % 9) * 0.35
		var phase := float(point.x) / STARFIELD_SIZE.x
		var wave := 0.5 + 0.5 * sin(TAU * (_background_time / period + phase))
		var opacity := 0.75 * wave * wave
		var glow := Color(BLUE_STAR_COLOR, 0.2 * wave * wave * wave)
		var pixel := start + Vector2(point)
		var first := pixel + ((glow_bounds.position - Vector2.ONE - pixel) / tile_size).ceil() * tile_size
		var repeats := ((glow_bounds.end - first) / tile_size).ceil()
		for x in range(int(repeats.x)):
			for y in range(int(repeats.y)):
				var position_in_tile := first + Vector2(x, y) * tile_size
				draw_rect(Rect2(position_in_tile - Vector2.ONE, Vector2(3, 3)), glow)
				draw_rect(Rect2(position_in_tile, Vector2.ONE), Color(TWINKLE_HIGHLIGHT, opacity))

func _draw_shooting_star(head: Vector2, pixel_step: Vector2) -> void:
	for index in range(SHOOTING_STAR_TRAIL_PIXELS, 0, -1):
		var pixel := (head - pixel_step * index).floor()
		var trail_opacity := 0.35 * (1.0 - float(index) / (SHOOTING_STAR_TRAIL_PIXELS + 1))
		draw_rect(Rect2(pixel, Vector2.ONE), Color(BLUE_STAR_COLOR, trail_opacity))
	draw_rect(Rect2(head.floor(), Vector2.ONE), Color(BLUE_STAR_COLOR, 0.5))

func _generate_starfield(config: Dictionary, twinkling_stars: Array[Vector2i]) -> Texture2D:
	var image := Image.create(STARFIELD_SIZE.x, STARFIELD_SIZE.y, false, Image.FORMAT_RGBA8)
	image.fill(Color.TRANSPARENT)
	_paint_distant_bodies(image, config.seed)
	if config.dim:
		_paint_stars(image, 1500, config.seed, config.mask, Color("#4b5072"), 0.0, false)
		_paint_stars(image, 250, config.seed + 2934, config.mask + 2938,
			BLUE_STAR_COLOR, 0.37, true, twinkling_stars)
		_paint_stars(image, 15, config.seed + 3748, 0, Color("#ffd363"), 0.0, true)
	else:
		_paint_stars(image, 1000, config.seed, config.mask, BLUE_STAR_COLOR, 0.37, true, twinkling_stars)
		_paint_stars(image, 30, config.seed + 6454, 0, Color("#ffd363"), 0.0, true)
	return ImageTexture.create_from_image(image)

func _paint_distant_bodies(image: Image, layer_seed: int) -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = layer_seed + 9173
	var margin := 16
	for index in range(5):
		var center := Vector2i(rng.randi_range(margin, image.get_width() - margin - 1),
			rng.randi_range(margin, image.get_height() - margin - 1))
		if index == 0:
			var color: Color = DISTANT_STAR_COLORS[rng.randi_range(0, DISTANT_STAR_COLORS.size() - 1)]
			image.fill_rect(Rect2i(center - Vector2i(4, 0), Vector2i(9, 1)), Color(color, 0.24))
			image.fill_rect(Rect2i(center - Vector2i(0, 4), Vector2i(1, 9)), Color(color, 0.24))
			image.fill_rect(Rect2i(center - Vector2i(2, 2), Vector2i(5, 5)), Color(color, 0.16))
			image.fill_rect(Rect2i(center - Vector2i.ONE, Vector2i(3, 3)), Color(color, 0.65))
			image.set_pixelv(center, color)
		else:
			var color: Color = DISTANT_PLANET_COLORS[rng.randi_range(0, DISTANT_PLANET_COLORS.size() - 1)]
			var banded := index == 2 or index == 3
			var ringed := index == 4 and rng.randf() < 0.65
			_paint_distant_planet(image, center, rng.randi_range(4, 8), color, banded, ringed)

func _paint_distant_planet(image: Image, center: Vector2i, radius: int, color: Color,
		banded: bool, ringed: bool) -> void:
	if ringed:
		_paint_distant_planet_ring(image, center, radius, color, false)
	for y in range(-radius, radius + 1):
		for x in range(-radius, radius + 1):
			var surface := Vector2(x, y) / radius
			var depth := 1.0 - surface.length_squared()
			if depth < 0.0:
				continue
			var light := clampf(sqrt(depth) * 0.75 - surface.x * 0.56 - surface.y * 0.22, 0.0, 1.0)
			var shade := 0.45 + floorf(light * 4.0) * 0.13
			if banded:
				shade *= 0.82 + 0.18 * cos(y * 1.6 + x * 0.28)
			var pixel := Color(color.r * shade, color.g * shade, color.b * shade, 0.92)
			image.set_pixelv(center + Vector2i(x, y), pixel)
	if ringed:
		_paint_distant_planet_ring(image, center, radius, color, true)

func _paint_distant_planet_ring(image: Image, center: Vector2i, radius: int, color: Color,
		foreground: bool) -> void:
	var axes := Vector2(1.7, 0.46) * radius
	var extent := ceili(axes.x)
	for y in range(-radius, radius + 1):
		for x in range(-extent, extent + 1):
			var offset := Vector2(x, y).rotated(0.3)
			var distance := (offset / axes).length()
			if distance >= 0.73 and distance <= 1.0 and (offset.y >= 0.0) == foreground:
				image.set_pixelv(center + Vector2i(x, y), Color(color.lightened(0.15), 0.55))

func _paint_stars(image: Image, count: int, star_seed: int, mask_seed: int,
		color: Color, threshold: float, glow: bool, twinkling_stars: Array[Vector2i] = []) -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = star_seed
	var noise := FastNoiseLite.new()
	noise.seed = mask_seed
	noise.frequency = 0.01
	noise.fractal_type = FastNoiseLite.FRACTAL_FBM
	noise.fractal_octaves = 4
	noise.fractal_gain = 0.5
	noise.fractal_lacunarity = 1.5
	var remaining := count
	var twinkle_stride := ceili(float(count) / TWINKLING_STARS_PER_TILE)
	# A bounded rejection sampler clusters stars using a noise mask, like SS14.
	for attempt in range(count * 64):
		if remaining == 0:
			break
		var point := Vector2i(rng.randi_range(0, STARFIELD_SIZE.x - 1),
			rng.randi_range(0, STARFIELD_SIZE.y - 1))
		if mask_seed != 0:
			var density := (noise.get_noise_2d(point.x, point.y) + 1.0) * 0.5
			density = pow(clampf((density - threshold) / (1.0 - threshold), 0.0, 1.0), 1.0 / 0.35)
			if rng.randf() > density:
				continue
		remaining -= 1
		var brightness := rng.randf_range(0.2, 1.0)
		if threshold > 0.0 and remaining % twinkle_stride == 0:
			twinkling_stars.append(point)
		if glow:
			var edge := Color(color.r * 0.35, color.g * 0.35, color.b * 0.35, brightness * 0.6)
			for x in range(-1, 2):
				for y in range(-1, 2):
					var wrapped := Vector2i(posmod(point.x + x, STARFIELD_SIZE.x),
						posmod(point.y + y, STARFIELD_SIZE.y))
					image.set_pixelv(wrapped, image.get_pixelv(wrapped).blend(edge))
		var star := Color(color.r * brightness, color.g * brightness, color.b * brightness, brightness)
		image.set_pixelv(point, image.get_pixelv(point).blend(star))

class_name SpaceBackground
extends Node2D

# SS14 Default: slowness 1 stays with the camera, 0 stays with the world.
const STARFIELD_SIZE := Vector2i(1920, 1080)
const SHOOTING_STAR_DURATION := 2.6
const BLUE_STAR_COLOR := Color("#7e86bf")
const SHOOTING_STAR_TRAIL_PIXELS := 12
const TWINKLE_UPDATE_INTERVAL := 1.0 / 24.0
const TWINKLING_STARS_PER_TILE := 28
const TWINKLE_HIGHLIGHT := Color("#b4bfff")
const DUST_SIZE := Vector2i(144, 64)
const DUST_DURATION := 10.0
const DUST_PARALLAX := 0.94
const STAR_LAYERS := [
	{"slowness": 0.996625, "seed": 3472, "mask": 3551, "dim": false},
	{"slowness": 0.989375, "seed": 3909, "mask": 3551, "dim": true},
	{"slowness": 0.987265625, "seed": 4810, "mask": 3551, "dim": false},
	{"slowness": 0.984352, "seed": 4920, "mask": 6734, "dim": true},
]

var _layers: Array[Dictionary] = []
var _last_view_transform := Transform2D.IDENTITY
var _last_view_rect := Rect2()
var _twinkle_time := 0.0
var _twinkle_redraw_elapsed := 0.0
var _dust_texture: Texture2D
var _dust_delay := 6.0
var _dust_remaining := 0.0
var _dust_origin := Vector2.ZERO
var _dust_drift := Vector2.ZERO
var _next_shooting_star: float
var _shooting_star_remaining := 0.0
var _shooting_stars: Array[ShootingStar] = []

class ShootingStar:
	var start: Vector2
	var travel: Vector2

func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	z_index = -100
	texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
	_layers.append({"texture": preload("res://assets/backgrounds/space.png"), "slowness": 0.998046875})
	for config: Dictionary in STAR_LAYERS:
		var twinkling_stars: Array[Vector2i] = []
		_layers.append({
			"texture": _generate_starfield(config, twinkling_stars),
			"slowness": config.slowness,
			"twinkling_stars": twinkling_stars,
		})
	_next_shooting_star = randf_range(5.0, 10.0)
	queue_redraw()

func _process(delta: float) -> void:
	_twinkle_time += delta
	_twinkle_redraw_elapsed += delta
	if _twinkle_redraw_elapsed >= TWINKLE_UPDATE_INTERVAL:
		_twinkle_redraw_elapsed = fmod(_twinkle_redraw_elapsed, TWINKLE_UPDATE_INTERVAL)
		queue_redraw()

	# Camera movement, zoom, rotation and viewport resizing all change this view.
	var view_transform := get_global_transform_with_canvas()
	var view_rect := get_viewport_rect()
	if view_transform != _last_view_transform or view_rect != _last_view_rect:
		_last_view_transform = view_transform
		_last_view_rect = view_rect
		queue_redraw()

	if _shooting_star_remaining > 0.0:
		_shooting_star_remaining = maxf(0.0, _shooting_star_remaining - delta)
		queue_redraw()
	else:
		_next_shooting_star -= delta
		if _next_shooting_star <= 0.0:
			_start_shooting_stars()

	if _dust_remaining > 0.0:
		_dust_remaining = maxf(0.0, _dust_remaining - delta)
	else:
		_dust_delay -= delta
		if _dust_delay <= 0.0:
			_start_dust_cloud()

func _start_dust_cloud() -> void:
	var view_rect := get_viewport_rect()
	var screen_to_local := get_global_transform_with_canvas().affine_inverse()
	var offset := Vector2(randf_range(0.18, 0.72), randf_range(0.18, 0.78)) * view_rect.size
	var center := screen_to_local * (view_rect.position + offset)
	var view_center := screen_to_local * view_rect.get_center()
	_dust_origin = center - view_center * DUST_PARALLAX
	_dust_drift = Vector2(70.0, randf_range(-24.0, 24.0))
	_dust_texture = _generate_dust_texture()
	_dust_remaining = DUST_DURATION
	_dust_delay = randf_range(14.0, 24.0)

func _generate_dust_texture() -> Texture2D:
	var image := Image.create(DUST_SIZE.x, DUST_SIZE.y, false, Image.FORMAT_RGBA8)
	var noise := FastNoiseLite.new()
	noise.seed = randi()
	noise.frequency = 0.065
	var half_size := Vector2(DUST_SIZE) * 0.5
	var dust_color := Color("#8271b1")
	for y in range(DUST_SIZE.y):
		for x in range(DUST_SIZE.x):
			var offset := (Vector2(x, y) - half_size) / half_size
			var envelope := maxf(0.0, 1.0 - offset.length_squared())
			var density := envelope * (0.46 + noise.get_noise_2d(x, y) * 0.95)
			var opacity := floorf(clampf((density - 0.18) * 0.37, 0.0, 0.24) / 0.04) * 0.04
			image.set_pixel(x, y, Color(dust_color, opacity))
	return ImageTexture.create_from_image(image)

func _start_shooting_stars() -> void:
	var view_rect := get_viewport_rect()
	var screen_to_local := get_global_transform_with_canvas().affine_inverse()
	_shooting_stars.clear()
	for index in range(randi_range(1, 3)):
		var direction := -1.0 if randf() < 0.5 else 1.0
		var start_x := randf_range(0.12, 0.62)
		var start := Vector2(start_x if direction > 0.0 else 1.0 - start_x,
			randf_range(0.12, 0.60))
		var travel := Vector2(direction * randf_range(0.20, 0.32), randf_range(0.14, 0.25))
		var star := ShootingStar.new()
		star.start = screen_to_local * (view_rect.position + start * view_rect.size)
		star.travel = screen_to_local.basis_xform(travel * view_rect.size)
		_shooting_stars.append(star)
	_shooting_star_remaining = SHOOTING_STAR_DURATION
	_next_shooting_star = randf_range(5.0, 10.0)
	queue_redraw()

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
		# Snap to the texture's repeat grid, including negative world coordinates.
		var start := origin + ((bounds.position - origin) / tile_size).floor() * tile_size
		var tiles := ((bounds.end - start) / tile_size).ceil() + Vector2.ONE
		draw_texture_rect(texture, Rect2(start, tiles * tile_size), true)
		if layer.has("twinkling_stars"):
			_draw_twinkling_stars(layer.twinkling_stars, start, tile_size, bounds)
		elif _dust_remaining > 0.0:
			var progress := 1.0 - _dust_remaining / DUST_DURATION
			var opacity := smoothstep(0.0, 0.25, progress) * (1.0 - smoothstep(0.6, 1.0, progress))
			var center := _dust_origin + view_center * DUST_PARALLAX + _dust_drift * progress
			var size := Vector2(DUST_SIZE)
			draw_texture_rect(_dust_texture, Rect2((center - size * 0.5).floor(), size),
				false, Color(Color.WHITE, opacity))

	if _shooting_star_remaining > 0.0:
		var progress := 1.0 - _shooting_star_remaining / SHOOTING_STAR_DURATION
		var fade_in := smoothstep(0.0, 0.15, progress)
		var fade_out := 1.0 - smoothstep(0.55, 1.0, progress)
		var opacity := 0.5 * fade_in * fade_out
		for star in _shooting_stars:
			_draw_shooting_star(star, progress, opacity)

func _draw_twinkling_stars(stars: Array[Vector2i], start: Vector2, tile_size: Vector2,
		bounds: Rect2) -> void:
	var glow_bounds := bounds.grow(1.0)
	for point in stars:
		var period := 2.4 + float(point.y % 9) * 0.35
		var phase := float(point.x) / STARFIELD_SIZE.x
		var wave := 0.5 + 0.5 * sin(TAU * (_twinkle_time / period + phase))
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

func _draw_shooting_star(star: ShootingStar, progress: float, opacity: float) -> void:
	if opacity <= 0.0 or star.travel.is_zero_approx():
		return
	var travel := star.travel
	var head := star.start + travel * progress
	var longest_axis := maxf(absf(travel.x), absf(travel.y))
	var pixel_step := travel / longest_axis
	var trail_pixels := mini(SHOOTING_STAR_TRAIL_PIXELS, floori(longest_axis * progress))
	for index in range(trail_pixels, 0, -1):
		var pixel := (head - pixel_step * index).floor()
		var trail_opacity := opacity * 0.7 * (1.0 - float(index) / (SHOOTING_STAR_TRAIL_PIXELS + 1))
		draw_rect(Rect2(pixel, Vector2.ONE), Color(BLUE_STAR_COLOR, trail_opacity))
	draw_rect(Rect2(head.floor(), Vector2.ONE), Color(BLUE_STAR_COLOR, opacity))

func _generate_starfield(config: Dictionary, twinkling_stars: Array[Vector2i]) -> Texture2D:
	var image := Image.create(STARFIELD_SIZE.x, STARFIELD_SIZE.y, false, Image.FORMAT_RGBA8)
	image.fill(Color.TRANSPARENT)
	if config.dim:
		_paint_stars(image, 1500, config.seed, config.mask, Color("#4b5072"), 0.0, false)
		_paint_stars(image, 250, config.seed + 2934, config.mask + 2938,
			BLUE_STAR_COLOR, 0.37, true, twinkling_stars)
		_paint_stars(image, 15, config.seed + 3748, 0, Color("#ffd363"), 0.0, true)
	else:
		_paint_stars(image, 1000, config.seed, config.mask, BLUE_STAR_COLOR, 0.37, true, twinkling_stars)
		_paint_stars(image, 30, config.seed + 6454, 0, Color("#ffd363"), 0.0, true)
	return ImageTexture.create_from_image(image)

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

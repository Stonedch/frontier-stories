class_name SpaceBackground
extends Node2D

# SS14 Default: slowness 1 stays with the camera, 0 stays with the world.
const STARFIELD_SIZE := Vector2i(1920, 1080)
const SHOOTING_STAR_CELL_SIZE := Vector2i(480, 180)
const SATELLITES_PER_TILE := 6
const BINARY_STAR_GRID := Vector2i(4, 4)
const PULSAR_BEAM_PIXELS := 8
const PULSAR_COLOR := Color("#a7cbf4")
const SOLAR_SYSTEM_DRAW_MARGIN := 110.0
const ASTEROID_GROUP_SIZE := Vector2i(104, 58)
const ASTEROID_GROUPS_PER_TILE := 6
const ASTEROID_BELT_SIZE := Vector2i(264, 72)
const DRIFTING_STATION_SIZE := Vector2i(64, 44)
const SHUTTLE_SIZE := Vector2i(22, 11)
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
	{"slowness": 0.996625, "seed": 3472, "mask": 3551, "dim": false, "galaxies": true, "pulsars": true},
	{"slowness": 0.989375, "seed": 3909, "mask": 3551, "dim": true, "solar_systems": true},
	{"slowness": 0.987265625, "seed": 4810, "mask": 3551, "dim": false},
	{"slowness": 0.984352, "seed": 4920, "mask": 6734, "dim": true, "binary_stars": true},
]

var _layers: Array[Dictionary] = []
var _last_view_transform := Transform2D.IDENTITY
var _last_view_rect := Rect2()
var _background_time := 0.0
var _background_redraw_elapsed := 0.0
var _shooting_stars: Array[DriftingObject] = []
var _satellites: Array[DriftingObject] = []
var _asteroid_groups: Array[DriftingObject] = []
var _asteroid_belts: Array[DriftingObject] = []
var _drifting_stations: Array[DriftingObject] = []
var _shuttles: Array[DriftingObject] = []

class DriftingObject:
	var start: Vector2
	var velocity: Vector2

class TexturedDriftingObject extends DriftingObject:
	var texture: Texture2D

class OrbitingPlanet:
	var texture: Texture2D
	var orbit_radius: float
	var period: float
	var phase: float

class BackgroundSolarSystem:
	var center: Vector2
	var tilt: float
	var inclination: float
	var stars: Array[Color] = []
	var planets: Array[OrbitingPlanet] = []

func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	z_index = -100
	texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
	_layers.append({"texture": preload("res://assets/backgrounds/space.png"), "slowness": 0.998046875})
	_layers.append({"texture": _generate_dust_layer(), "slowness": 0.94, "drift": Vector2(5, -1)})
	for config: Dictionary in STAR_LAYERS:
		var twinkling_stars: Array[Vector2i] = []
		var layer := {
			"texture": _generate_starfield(config, twinkling_stars),
			"slowness": config.slowness,
			"twinkling_stars": twinkling_stars,
		}
		if config.get("binary_stars", false):
			layer.binary_stars = _generate_star_centers(BINARY_STAR_GRID, 19373)
		if config.get("pulsars", false):
			layer.pulsars = _generate_star_centers(Vector2i(2, 1), 52741)
		if config.get("solar_systems", false):
			layer.solar_systems = _generate_solar_systems()
		_layers.append(layer)
	_generate_shooting_star_paths()
	_generate_satellite_paths()
	_generate_asteroid_groups()
	_generate_asteroid_belt()
	_generate_spacecraft()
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
			var star := DriftingObject.new()
			star.start = Vector2(x + rng.randf_range(0.0, SHOOTING_STAR_CELL_SIZE.x),
				y + rng.randf_range(0.0, SHOOTING_STAR_CELL_SIZE.y))
			var direction := -1.0 if rng.randf() < 0.5 else 1.0
			star.velocity = Vector2(direction * rng.randf_range(4.0, 8.0),
				rng.randf_range(1.5, 3.5))
			_shooting_stars.append(star)

func _generate_satellite_paths() -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = 62417
	for row in range(SATELLITES_PER_TILE):
		var satellite := DriftingObject.new()
		satellite.start = Vector2(rng.randf_range(0.0, STARFIELD_SIZE.x),
			(row + rng.randf_range(0.1, 0.9)) * STARFIELD_SIZE.y / SATELLITES_PER_TILE)
		var direction := -1.0 if rng.randf() < 0.5 else 1.0
		satellite.velocity = Vector2(direction * rng.randf_range(3.0, 6.0),
			rng.randf_range(-1.7, 1.7))
		_satellites.append(satellite)

func _generate_asteroid_groups() -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = 25319
	for row in range(ASTEROID_GROUPS_PER_TILE):
		var group := TexturedDriftingObject.new()
		group.start = Vector2(rng.randf_range(0.0, STARFIELD_SIZE.x),
			(row + rng.randf_range(0.15, 0.85)) * STARFIELD_SIZE.y / ASTEROID_GROUPS_PER_TILE)
		var direction := -1.0 if rng.randf() < 0.5 else 1.0
		group.velocity = Vector2(direction * rng.randf_range(5.0, 9.0),
			rng.randf_range(-2.5, 2.5))
		var image := Image.create(ASTEROID_GROUP_SIZE.x, ASTEROID_GROUP_SIZE.y, false,
			Image.FORMAT_RGBA8)
		for index in range(rng.randi_range(3, 5)):
			var center := Vector2i(14 + index * 19 + rng.randi_range(-2, 2),
				rng.randi_range(12, ASTEROID_GROUP_SIZE.y - 13))
			_paint_asteroid(image, center, rng.randi_range(3, 7), rng.randf_range(0.0, TAU))
		if row % 3 == 0:
			_paint_space_wreck(image, Vector2i(49, 5))
		group.texture = ImageTexture.create_from_image(image)
		_asteroid_groups.append(group)

func _paint_space_wreck(image: Image, center: Vector2i) -> void:
	image.fill_rect(Rect2i(center + Vector2i(-7, -1), Vector2i(6, 3)), Color("#485577"))
	image.fill_rect(Rect2i(center + Vector2i(-6, -1), Vector2i(1, 3)), Color("#7684a2"))
	image.fill_rect(Rect2i(center + Vector2i(-3, 0), Vector2i(8, 1)), Color("#777582"))
	image.fill_rect(Rect2i(center + Vector2i(0, -2), Vector2i(4, 5)), Color("#696371"))
	image.set_pixelv(center + Vector2i(1, -2), Color("#a89189"))
	image.set_pixelv(center + Vector2i(4, 1), Color("#494451"))

func _generate_asteroid_belt() -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = 17563
	var belt := TexturedDriftingObject.new()
	belt.start = Vector2(rng.randf_range(0.0, STARFIELD_SIZE.x),
		rng.randf_range(0.0, STARFIELD_SIZE.y))
	belt.velocity = Vector2(-4.0, 1.0)
	var image := Image.create(ASTEROID_BELT_SIZE.x, ASTEROID_BELT_SIZE.y, false, Image.FORMAT_RGBA8)
	for index in range(28):
		var x := 11 + index * 9 + rng.randi_range(-3, 3)
		var y := roundi(55.0 - x * 0.15) + rng.randi_range(-13, 13)
		_paint_asteroid(image, Vector2i(x, y), rng.randi_range(1, 3), rng.randf_range(0.0, TAU))
	belt.texture = ImageTexture.create_from_image(image)
	_asteroid_belts.append(belt)

func _generate_spacecraft() -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = 63823
	var station_centers := _generate_star_centers(Vector2i(2, 1), 43931)
	for index in range(station_centers.size()):
		var station := TexturedDriftingObject.new()
		station.start = station_centers[index]
		station.velocity = Vector2(rng.randf_range(-3.4, -2.2), rng.randf_range(0.3, 0.9))
		station.texture = _generate_station_texture(index == 0)
		_drifting_stations.append(station)

	var shuttle_centers := _generate_star_centers(Vector2i(2, 2), 57109)
	for index in range(shuttle_centers.size()):
		var shuttle := TexturedDriftingObject.new()
		shuttle.start = shuttle_centers[index]
		var direction := -1.0 if index % 2 == 0 else 1.0
		shuttle.velocity = Vector2(direction * rng.randf_range(17.0, 24.0), rng.randf_range(-2.0, 2.0))
		shuttle.texture = _generate_shuttle_texture(direction < 0.0)
		_shuttles.append(shuttle)

func _generate_station_texture(ringed: bool) -> Texture2D:
	var image := Image.create(DRIFTING_STATION_SIZE.x, DRIFTING_STATION_SIZE.y, false, Image.FORMAT_RGBA8)
	if ringed:
		_paint_ring_station(image)
	else:
		_paint_docking_station(image)
	return ImageTexture.create_from_image(image)

func _paint_ring_station(image: Image) -> void:
	var center := Vector2i(32, 22)
	var axes := Vector2(28, 18)
	image.fill_rect(Rect2i(7, 20, 50, 5), Color("#404653"))
	image.fill_rect(Rect2i(29, 7, 6, 30), Color("#404653"))
	for y in range(-18, 19):
		for x in range(-28, 29):
			var offset := Vector2(x, y)
			var rim := (offset / axes).length()
			if rim < 0.74 or rim > 1.0:
				continue
			var hull := Color("#67747f") if y < 0 else Color("#49545f")
			if rim >= 0.91 and y < 0:
				hull = Color("#8e9a9d")
			image.set_pixelv(center + Vector2i(x, y), hull)
	for index in range(16):
		var angle := TAU * (index + 0.5) / 16.0
		var window := center + Vector2i((Vector2.from_angle(angle) * axes * 0.85).round())
		image.set_pixelv(window, Color("#a6c6bb"))
	image.fill_rect(Rect2i(24, 18, 16, 9), Color("#596575"))
	image.fill_rect(Rect2i(28, 15, 8, 15), Color("#73828b"))
	image.fill_rect(Rect2i(29, 20, 6, 3), Color("#293743"))
	image.fill_rect(Rect2i(30, 20, 3, 1), Color("#a6c6bb"))

func _paint_docking_station(image: Image) -> void:
	var shadow := Color("#484655")
	var hull := Color("#736975")
	var edge := Color("#9a8990")
	image.fill_rect(Rect2i(8, 15, 40, 15), shadow)
	image.fill_rect(Rect2i(13, 11, 32, 22), hull)
	image.fill_rect(Rect2i(20, 7, 17, 29), hull)
	image.fill_rect(Rect2i(22, 5, 12, 4), edge)
	image.fill_rect(Rect2i(15, 12, 28, 2), edge)
	image.fill_rect(Rect2i(4, 19, 12, 7), hull)
	image.fill_rect(Rect2i(37, 20, 17, 6), shadow)
	image.fill_rect(Rect2i(51, 12, 6, 24), hull)
	image.fill_rect(Rect2i(55, 12, 6, 5), edge)
	image.fill_rect(Rect2i(55, 31, 6, 5), edge)
	image.fill_rect(Rect2i(50, 19, 9, 9), edge)
	image.fill_rect(Rect2i(16, 19, 18, 5), Color("#343441"))
	for x in [18, 22, 26, 30]:
		image.fill_rect(Rect2i(x, 20, 2, 1), Color("#bf9a76"))
	image.fill_rect(Rect2i(22, 30, 11, 2), shadow)
	image.set_pixel(59, 14, Color("#c9846b"))
	image.set_pixel(59, 33, Color("#c9846b"))

func _generate_shuttle_texture(faces_left: bool) -> Texture2D:
	var image := Image.create(SHUTTLE_SIZE.x, SHUTTLE_SIZE.y, false, Image.FORMAT_RGBA8)
	image.fill_rect(Rect2i(7, 1, 6, 9), Color("#424653"))
	image.fill_rect(Rect2i(5, 3, 13, 5), Color("#737584"))
	image.fill_rect(Rect2i(17, 4, 4, 3), Color("#737584"))
	image.fill_rect(Rect2i(8, 3, 8, 1), Color("#9e9bab"))
	image.fill_rect(Rect2i(13, 4, 4, 1), Color("#82a5b4"))
	image.fill_rect(Rect2i(4, 4, 2, 3), Color("#555568"))
	image.fill_rect(Rect2i(2, 5, 3, 1), Color("#85a7d4"))
	image.set_pixel(1, 5, Color("#556b9d"))
	if faces_left:
		image.flip_x()
	return ImageTexture.create_from_image(image)

func _paint_asteroid(image: Image, center: Vector2i, radius: int, tilt: float) -> void:
	var extent := radius + 2
	for y in range(-extent, extent + 1):
		for x in range(-extent, extent + 1):
			var offset := Vector2(x, y).rotated(tilt) / Vector2(radius, radius * 0.78)
			var angle := offset.angle()
			var edge := 0.89 + 0.17 * cos(angle * 3.0) + 0.12 * sin(angle * 5.0)
			var distance := offset.length()
			if distance > edge:
				continue
			var light := clampf(0.36 - float(x + y) / radius * 0.33, 0.0, 1.0)
			var grit := 0.08 if posmod(x * 3 + y * 5, 7) == 0 else 0.0
			var shade := floorf(clampf(light + grit, 0.0, 1.0) * 5.0) / 5.0
			var color := Color("#242333").lerp(Color("#93808b"), shade)
			image.set_pixelv(center + Vector2i(x, y), color)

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
		if layer.has("binary_stars"):
			_draw_binary_stars(layer.binary_stars, start, tile_size, bounds)
		if layer.has("pulsars"):
			_draw_pulsars(layer.pulsars, start, tile_size, bounds)
		if layer.has("solar_systems"):
			_draw_solar_systems(layer.solar_systems, start, tile_size, bounds)

	_draw_drifting_objects(_shooting_stars, bounds.grow(SHOOTING_STAR_TRAIL_PIXELS + 1),
		_draw_shooting_star)
	_draw_drifting_objects(_satellites, bounds.grow(9.0), _draw_satellite)
	_draw_drifting_objects(_asteroid_groups, bounds.grow(ASTEROID_GROUP_SIZE.x * 0.5),
		_draw_textured_object)
	_draw_drifting_objects(_asteroid_belts, bounds.grow(ASTEROID_BELT_SIZE.x * 0.5),
		_draw_textured_object)
	_draw_drifting_objects(_drifting_stations, bounds.grow(DRIFTING_STATION_SIZE.x * 0.5),
		_draw_textured_object)
	_draw_drifting_objects(_shuttles, bounds.grow(SHUTTLE_SIZE.x * 0.5),
		_draw_textured_object)

func _draw_drifting_objects(objects: Array[DriftingObject], bounds: Rect2, draw_object: Callable) -> void:
	var tile_size := Vector2(STARFIELD_SIZE)
	for object in objects:
		var center := (object.start + object.velocity * _background_time).posmodv(tile_size)
		var first := center + ((bounds.position - center) / tile_size).ceil() * tile_size
		var repeats := ((bounds.end - first) / tile_size).ceil()
		for x in range(int(repeats.x)):
			for y in range(int(repeats.y)):
				draw_object.call(first + Vector2(x, y) * tile_size, object)

func _generate_solar_systems() -> Array[BackgroundSolarSystem]:
	var rng := RandomNumberGenerator.new()
	rng.seed = 95267
	var centers := _generate_star_centers(Vector2i(3, 1), 32861)
	var systems: Array[BackgroundSolarSystem] = []
	for index in range(centers.size()):
		var system := BackgroundSolarSystem.new()
		system.center = centers[index]
		system.tilt = rng.randf_range(-0.6, 0.6)
		system.inclination = rng.randf_range(0.48, 0.72)
		for star_index in range(index + 1):
			system.stars.append(DISTANT_STAR_COLORS[(index + star_index) % DISTANT_STAR_COLORS.size()])
		for planet_index in range(rng.randi_range(5, 9)):
			var planet := OrbitingPlanet.new()
			var radius := rng.randi_range(2, 4)
			var size := radius * 2 + 1
			var image := Image.create(size, size, false, Image.FORMAT_RGBA8)
			var color: Color = DISTANT_PLANET_COLORS[rng.randi_range(0, DISTANT_PLANET_COLORS.size() - 1)]
			_paint_distant_planet(image, Vector2i(radius, radius), radius, color, planet_index % 3 == 1, false)
			planet.texture = ImageTexture.create_from_image(image)
			planet.orbit_radius = 24.0 + planet_index * 9.0
			planet.period = 14.0 + planet_index * 4.5 + rng.randf_range(0.0, 4.0)
			planet.phase = rng.randf_range(0.0, TAU)
			system.planets.append(planet)
		systems.append(system)
	return systems

func _draw_solar_systems(systems: Array[BackgroundSolarSystem], start: Vector2, tile_size: Vector2,
		bounds: Rect2) -> void:
	var visible_bounds := bounds.grow(SOLAR_SYSTEM_DRAW_MARGIN)
	for system in systems:
		var center := start + system.center
		var first := center + ((visible_bounds.position - center) / tile_size).ceil() * tile_size
		var repeats := ((visible_bounds.end - first) / tile_size).ceil()
		for x in range(int(repeats.x)):
			for y in range(int(repeats.y)):
				_draw_solar_system(first + Vector2(x, y) * tile_size, system)

func _draw_solar_system(center: Vector2, system: BackgroundSolarSystem) -> void:
	for planet in system.planets:
		var angle := TAU * fposmod(_background_time, planet.period) / planet.period + planet.phase
		var orbit := Vector2(cos(angle), sin(angle) * system.inclination) * planet.orbit_radius
		var position := center + orbit.rotated(system.tilt)
		draw_texture(planet.texture, (position - planet.texture.get_size() * 0.5).floor())

	var star_count := system.stars.size()
	for index in range(star_count):
		var angle := TAU * (fposmod(_background_time, 18.0) / 18.0 + float(index) / star_count)
		var cluster_radius := 0.0 if star_count == 1 else 7.0
		var star_center := center + Vector2(cos(angle), sin(angle) * 0.62) * cluster_radius
		var pixel := star_center.floor()
		var color := system.stars[index]
		draw_rect(Rect2(pixel - Vector2(3, 3), Vector2(7, 7)), Color(color, 0.15))
		draw_rect(Rect2(pixel - Vector2(2, 1), Vector2(5, 3)), Color(color, 0.75))
		draw_rect(Rect2(pixel - Vector2(1, 2), Vector2(3, 5)), Color(color, 0.75))
		draw_rect(Rect2(pixel, Vector2.ONE), color.lightened(0.28))

func _draw_textured_object(center: Vector2, object: TexturedDriftingObject) -> void:
	draw_texture(object.texture, (center - object.texture.get_size() * 0.5).floor())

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

func _draw_shooting_star(head: Vector2, star: DriftingObject) -> void:
	var longest_axis := maxf(absf(star.velocity.x), absf(star.velocity.y))
	var pixel_step := star.velocity / longest_axis
	for index in range(SHOOTING_STAR_TRAIL_PIXELS, 0, -1):
		var pixel := (head - pixel_step * index).floor()
		var trail_opacity := 0.35 * (1.0 - float(index) / (SHOOTING_STAR_TRAIL_PIXELS + 1))
		draw_rect(Rect2(pixel, Vector2.ONE), Color(BLUE_STAR_COLOR, trail_opacity))
	draw_rect(Rect2(head.floor(), Vector2.ONE), Color(BLUE_STAR_COLOR, 0.5))

func _generate_star_centers(grid: Vector2i, placement_seed: int) -> Array[Vector2]:
	var rng := RandomNumberGenerator.new()
	rng.seed = placement_seed
	var centers: Array[Vector2] = []
	var cell_size := Vector2(STARFIELD_SIZE) / Vector2(grid)
	for y in range(grid.y):
		for x in range(grid.x):
			var jitter := Vector2(rng.randf_range(0.18, 0.82), rng.randf_range(0.18, 0.82))
			centers.append((Vector2(x, y) + jitter) * cell_size)
	return centers

func _draw_binary_stars(centers: Array[Vector2], start: Vector2, tile_size: Vector2,
		bounds: Rect2) -> void:
	var visible_bounds := bounds.grow(8.0)
	for index in range(centers.size()):
		var period := (13.0 + (index % 8) * 1.3) * 0.5
		var angle := TAU * _background_time / period + index * 2.4
		var orbit := Vector2(cos(angle), sin(angle) * 0.65) * (3.0 + index % 3)
		var center := start + centers[index]
		var first := center + ((visible_bounds.position - center) / tile_size).ceil() * tile_size
		var repeats := ((visible_bounds.end - first) / tile_size).ceil()
		for x in range(int(repeats.x)):
			for y in range(int(repeats.y)):
				var position_in_tile := first + Vector2(x, y) * tile_size
				var primary := (position_in_tile + orbit * 0.75).floor()
				var secondary := (position_in_tile - orbit * 1.25).floor()
				draw_rect(Rect2(primary - Vector2.ONE, Vector2(3, 3)), Color("#d29a70", 0.19))
				draw_rect(Rect2(primary, Vector2.ONE), Color("#edc892", 0.95))
				draw_rect(Rect2(secondary, Vector2.ONE), Color("#a3baf4", 0.80))

func _draw_pulsars(centers: Array[Vector2], start: Vector2, tile_size: Vector2,
		bounds: Rect2) -> void:
	var visible_bounds := bounds.grow(PULSAR_BEAM_PIXELS + 1)
	for index in range(centers.size()):
		var angle := TAU * _background_time / (9.0 + index * 2.7) + index * 1.2
		var direction := Vector2.from_angle(angle)
		var pixel_step := direction / maxf(absf(direction.x), absf(direction.y))
		var pulse := 0.5 + 0.5 * cos(angle * 2.0)
		var center := start + centers[index]
		var first := center + ((visible_bounds.position - center) / tile_size).ceil() * tile_size
		var repeats := ((visible_bounds.end - first) / tile_size).ceil()
		for x in range(int(repeats.x)):
			for y in range(int(repeats.y)):
				_draw_pulsar(first + Vector2(x, y) * tile_size, pixel_step, pulse)

func _draw_pulsar(center: Vector2, pixel_step: Vector2, pulse: float) -> void:
	var beam_opacity := lerpf(0.24, 0.64, pulse)
	for index in range(1, PULSAR_BEAM_PIXELS + 1):
		var offset := pixel_step * index
		var fade := 1.0 - float(index) / (PULSAR_BEAM_PIXELS + 1)
		var color := Color(PULSAR_COLOR, beam_opacity * fade)
		draw_rect(Rect2((center + offset).floor(), Vector2.ONE), color)
		draw_rect(Rect2((center - offset).floor(), Vector2.ONE), color)
	var pixel := center.floor()
	draw_rect(Rect2(pixel - Vector2.ONE, Vector2(3, 3)), Color(PULSAR_COLOR, 0.22))
	draw_rect(Rect2(pixel, Vector2.ONE), Color("#d6ebff", 0.9))

func _draw_satellite(center: Vector2, satellite: DriftingObject) -> void:
	var pixel := center.floor()
	draw_rect(Rect2(pixel + Vector2(-7, 0), Vector2(15, 1)), Color("#485565"))
	for wing_x in [-7, 3]:
		var wing := pixel + Vector2(wing_x, -1)
		draw_rect(Rect2(wing, Vector2(5, 3)), Color("#303f60"))
		draw_rect(Rect2(wing, Vector2(5, 1)), Color("#566585"))
		draw_rect(Rect2(wing + Vector2(2, 1), Vector2.ONE), Color("#566585"))
	draw_rect(Rect2(pixel + Vector2(-2, -2), Vector2(5, 5)), Color("#73747f"))
	draw_rect(Rect2(pixel + Vector2(-2, -2), Vector2(5, 1)), Color("#a3a0a1"))
	draw_rect(Rect2(pixel + Vector2(0, -4), Vector2(1, 2)), Color("#73747f"))
	var flash := fposmod(_background_time + satellite.start.x * 0.02, 1.6) < 0.18
	var light := Color("#f4ad88") if flash else Color("#654b56")
	draw_rect(Rect2(pixel + Vector2(1, 0), Vector2.ONE), light)

func _generate_starfield(config: Dictionary, twinkling_stars: Array[Vector2i]) -> Texture2D:
	var image := Image.create(STARFIELD_SIZE.x, STARFIELD_SIZE.y, false, Image.FORMAT_RGBA8)
	image.fill(Color.TRANSPARENT)
	if config.get("galaxies", false):
		_paint_distant_galaxies(image)
		_paint_asteroid_ring(image, Vector2i(397, 313), 28, -0.44, 35837)
		_paint_asteroid_ring(image, Vector2i(1451, 783), 33, 0.68, 65129)
	_paint_distant_bodies(image, config.seed)
	if config.dim:
		_paint_stars(image, 1500, config.seed, config.mask, Color("#4b5072"), 0.0, false)
		_paint_stars(image, 250, config.seed + 2934, config.mask + 2938,
			BLUE_STAR_COLOR, 0.37, true, twinkling_stars)
		_paint_stars(image, 15, config.seed + 3748, 0, Color("#ffd363"), 0.0, true)
		_paint_black_hole(image, config.seed)
		_paint_black_hole(image, config.seed + 131)
	else:
		_paint_stars(image, 1000, config.seed, config.mask, BLUE_STAR_COLOR, 0.37, true, twinkling_stars)
		_paint_stars(image, 30, config.seed + 6454, 0, Color("#ffd363"), 0.0, true)
	return ImageTexture.create_from_image(image)

func _paint_distant_galaxies(image: Image) -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = 38273
	var colors := [Color("#8e85bc"), Color("#759faf"), Color("#a27c9e"), Color("#a48f83")]
	var cell_size := Vector2(STARFIELD_SIZE) / Vector2(4, 2)
	for index in range(8):
		var cell := Vector2(index % 4, floori(index / 4.0))
		var offset := Vector2(rng.randf_range(0.16, 0.84), rng.randf_range(0.16, 0.84))
		var center := Vector2i((cell + offset) * cell_size)
		var radius := rng.randi_range(12, 18)
		var tilt := rng.randf_range(-PI, PI)
		_paint_spiral_galaxy(image, center, radius, tilt, colors[index % colors.size()])

func _paint_spiral_galaxy(image: Image, center: Vector2i, radius: int, tilt: float,
		tint: Color) -> void:
	for y in range(-radius, radius + 1):
		for x in range(-radius, radius + 1):
			var offset := Vector2(x, y).rotated(tilt) / Vector2(radius, radius * 0.57)
			var distance := offset.length()
			if distance >= 1.0:
				continue
			var spiral := 0.5 + 0.5 * cos(2.0 * (offset.angle() - distance * 4.5))
			var arms := smoothstep(0.55, 0.96, spiral) * (1.0 - distance)
			var core := 1.0 - smoothstep(0.0, 0.31, distance)
			var opacity := floorf((arms * 0.45 + core * 0.48) * 12.0) / 12.0
			var color := tint.lerp(Color("#d6c2b2"), core * 0.55)
			image.set_pixelv(center + Vector2i(x, y), Color(color, opacity))

func _paint_asteroid_ring(image: Image, center: Vector2i, radius: int, tilt: float,
		placement_seed: int) -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = placement_seed
	var axes := Vector2(radius, radius * 0.58)
	var count := 24
	for index in range(count):
		var angle := TAU * (index + rng.randf_range(-0.25, 0.25)) / count
		var offset := (Vector2.from_angle(angle) * axes * rng.randf_range(0.85, 1.15)).rotated(tilt)
		_paint_asteroid(image, center + Vector2i(offset.round()), rng.randi_range(1, 3), angle)

func _paint_black_hole(image: Image, layer_seed: int) -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = layer_seed + 24719
	var extent := 16
	var center := Vector2i(rng.randi_range(extent, image.get_width() - extent - 1),
		rng.randi_range(extent, image.get_height() - extent - 1))
	var radius := rng.randf_range(4.8, 6.2)
	var tilt := rng.randf_range(-0.32, 0.32)
	var outer_color := Color("#925879")
	var inner_color := Color("#e9ac7b")
	for y in range(-extent, extent + 1):
		for x in range(-extent, extent + 1):
			var offset := Vector2(x, y).rotated(tilt) / radius
			var shadow_distance := offset.length()
			var disk_distance := (offset / Vector2(2.35, 0.6)).length()
			var point := center + Vector2i(x, y)
			if disk_distance >= 0.45 and disk_distance <= 1.0 and (
					offset.y > 0.0 or shadow_distance >= 1.0):
				var heat := 1.0 - smoothstep(0.48, 0.90, disk_distance)
				var disk_color := outer_color.lerp(inner_color, heat)
				image.set_pixelv(point, Color(disk_color, lerpf(0.55, 0.95, heat)))
			elif shadow_distance < 1.0:
				image.set_pixelv(point, Color("#090812"))
			elif shadow_distance < 1.18 and offset.y < 0.0:
				image.set_pixelv(point, Color(inner_color, 0.68))

func _paint_distant_bodies(image: Image, layer_seed: int) -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = layer_seed + 9173
	var margin := 16
	for index in range(10):
		var center := Vector2i(rng.randi_range(margin, image.get_width() - margin - 1),
			rng.randi_range(margin, image.get_height() - margin - 1))
		var body_type := index % 5
		if body_type == 0:
			var color: Color = DISTANT_STAR_COLORS[rng.randi_range(0, DISTANT_STAR_COLORS.size() - 1)]
			image.fill_rect(Rect2i(center - Vector2i(4, 0), Vector2i(9, 1)), Color(color, 0.24))
			image.fill_rect(Rect2i(center - Vector2i(0, 4), Vector2i(1, 9)), Color(color, 0.24))
			image.fill_rect(Rect2i(center - Vector2i(2, 2), Vector2i(5, 5)), Color(color, 0.16))
			image.fill_rect(Rect2i(center - Vector2i.ONE, Vector2i(3, 3)), Color(color, 0.65))
			image.set_pixelv(center, color)
		else:
			var color: Color = DISTANT_PLANET_COLORS[rng.randi_range(0, DISTANT_PLANET_COLORS.size() - 1)]
			var banded := body_type == 2 or body_type == 3
			var ringed := body_type == 4 and rng.randf() < 0.65
			var radius := rng.randi_range(4, 8)
			if body_type == 1:
				_paint_crescent_planet(image, center, radius, color)
			else:
				_paint_distant_planet(image, center, radius, color, banded, ringed)

func _paint_crescent_planet(image: Image, center: Vector2i, radius: int, color: Color) -> void:
	for y in range(-radius, radius + 1):
		for x in range(-radius, radius + 1):
			var surface := Vector2(x, y) / radius
			if surface.length_squared() > 1.0:
				continue
			var lit_edge := (surface - Vector2(0.5, -0.22)).length()
			var light := smoothstep(1.03, 1.36, lit_edge)
			image.set_pixelv(center + Vector2i(x, y), Color("#151520").lerp(color, light))
	if radius >= 6:
		var moon := center + Vector2i(radius + 3, -floori(radius * 0.5))
		image.set_pixelv(moon, Color("#9496a8"))
		image.set_pixelv(moon + Vector2i.RIGHT, Color("#424557"))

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

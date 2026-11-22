extends RefCounted

const Textures = preload("background_textures.gd")
const PULSAR_BEAM_PIXELS := 8
const PULSAR_COLOR := Color("#a7cbf4")
const SOLAR_SYSTEM_DRAW_MARGIN := 110.0
const TWINKLE_HIGHLIGHT := Color("#b4bfff")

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

static func generate_solar_systems() -> Array[BackgroundSolarSystem]:
	var rng := RandomNumberGenerator.new()
	rng.seed = 95267
	var centers := Textures.generate_star_centers(Vector2i(3, 1), 32861)
	var systems: Array[BackgroundSolarSystem] = []
	for index in range(centers.size()):
		var system := BackgroundSolarSystem.new()
		system.center = centers[index]
		system.tilt = rng.randf_range(-0.6, 0.6)
		system.inclination = rng.randf_range(0.48, 0.72)
		for star_index in range(index + 1):
			system.stars.append(Textures.DISTANT_STAR_COLORS[(index + star_index) % Textures.DISTANT_STAR_COLORS.size()])
		for planet_index in range(rng.randi_range(5, 9)):
			var planet := OrbitingPlanet.new()
			var radius := rng.randi_range(2, 4)
			var size := radius * 2 + 1
			var image := Image.create(size, size, false, Image.FORMAT_RGBA8)
			var color: Color = Textures.DISTANT_PLANET_COLORS[rng.randi_range(0, Textures.DISTANT_PLANET_COLORS.size() - 1)]
			Textures.paint_distant_planet(image, Vector2i(radius, radius), radius, color, planet_index % 3 == 1, false)
			planet.texture = ImageTexture.create_from_image(image)
			planet.orbit_radius = 24.0 + planet_index * 9.0
			planet.period = 14.0 + planet_index * 4.5 + rng.randf_range(0.0, 4.0)
			planet.phase = rng.randf_range(0.0, TAU)
			system.planets.append(planet)
		systems.append(system)
	return systems

static func draw_solar_systems(canvas: Node2D, time: float,
		systems: Array[BackgroundSolarSystem], start: Vector2, tile_size: Vector2,
		bounds: Rect2) -> void:
	var visible_bounds := bounds.grow(SOLAR_SYSTEM_DRAW_MARGIN)
	for system in systems:
		var center := start + system.center
		var first := center + ((visible_bounds.position - center) / tile_size).ceil() * tile_size
		var repeats := ((visible_bounds.end - first) / tile_size).ceil()
		for x in range(int(repeats.x)):
			for y in range(int(repeats.y)):
				_draw_solar_system(canvas, time, first + Vector2(x, y) * tile_size, system)

static func _draw_solar_system(canvas: Node2D, time: float, center: Vector2, system: BackgroundSolarSystem) -> void:
	for planet in system.planets:
		var angle := TAU * fposmod(time, planet.period) / planet.period + planet.phase
		var orbit := Vector2(cos(angle), sin(angle) * system.inclination) * planet.orbit_radius
		var position := center + orbit.rotated(system.tilt)
		canvas.draw_texture(planet.texture, (position - planet.texture.get_size() * 0.5).floor())

	var star_count := system.stars.size()
	for index in range(star_count):
		var angle := TAU * (fposmod(time, 18.0) / 18.0 + float(index) / star_count)
		var cluster_radius := 0.0 if star_count == 1 else 7.0
		var star_center := center + Vector2(cos(angle), sin(angle) * 0.62) * cluster_radius
		var pixel := star_center.floor()
		var color := system.stars[index]
		canvas.draw_rect(Rect2(pixel - Vector2(3, 3), Vector2(7, 7)), Color(color, 0.15))
		canvas.draw_rect(Rect2(pixel - Vector2(2, 1), Vector2(5, 3)), Color(color, 0.75))
		canvas.draw_rect(Rect2(pixel - Vector2(1, 2), Vector2(3, 5)), Color(color, 0.75))
		canvas.draw_rect(Rect2(pixel, Vector2.ONE), color.lightened(0.28))

static func draw_twinkling_stars(canvas: Node2D, time: float,
		stars: Array[Vector2i], start: Vector2, tile_size: Vector2,
		bounds: Rect2) -> void:
	var glow_bounds := bounds.grow(1.0)
	for point in stars:
		var period := 2.4 + float(point.y % 9) * 0.35
		var phase := float(point.x) / Textures.STARFIELD_SIZE.x
		var wave := 0.5 + 0.5 * sin(TAU * (time / period + phase))
		var opacity := 0.75 * wave * wave
		var glow := Color(Textures.BLUE_STAR_COLOR, 0.2 * wave * wave * wave)
		var pixel := start + Vector2(point)
		var first := pixel + ((glow_bounds.position - Vector2.ONE - pixel) / tile_size).ceil() * tile_size
		var repeats := ((glow_bounds.end - first) / tile_size).ceil()
		for x in range(int(repeats.x)):
			for y in range(int(repeats.y)):
				var position_in_tile := first + Vector2(x, y) * tile_size
				canvas.draw_rect(Rect2(position_in_tile - Vector2.ONE, Vector2(3, 3)), glow)
				canvas.draw_rect(Rect2(position_in_tile, Vector2.ONE), Color(TWINKLE_HIGHLIGHT, opacity))

static func draw_binary_stars(canvas: Node2D, time: float,
		centers: Array[Vector2], start: Vector2, tile_size: Vector2,
		bounds: Rect2) -> void:
	var visible_bounds := bounds.grow(8.0)
	for index in range(centers.size()):
		var period := (13.0 + (index % 8) * 1.3) * 0.5
		var angle := TAU * time / period + index * 2.4
		var orbit := Vector2(cos(angle), sin(angle) * 0.65) * (3.0 + index % 3)
		var center := start + centers[index]
		var first := center + ((visible_bounds.position - center) / tile_size).ceil() * tile_size
		var repeats := ((visible_bounds.end - first) / tile_size).ceil()
		for x in range(int(repeats.x)):
			for y in range(int(repeats.y)):
				var position_in_tile := first + Vector2(x, y) * tile_size
				var primary := (position_in_tile + orbit * 0.75).floor()
				var secondary := (position_in_tile - orbit * 1.25).floor()
				canvas.draw_rect(Rect2(primary - Vector2.ONE, Vector2(3, 3)), Color("#d29a70", 0.19))
				canvas.draw_rect(Rect2(primary, Vector2.ONE), Color("#edc892", 0.95))
				canvas.draw_rect(Rect2(secondary, Vector2.ONE), Color("#a3baf4", 0.80))

static func draw_pulsars(canvas: Node2D, time: float,
		centers: Array[Vector2], start: Vector2, tile_size: Vector2,
		bounds: Rect2) -> void:
	var visible_bounds := bounds.grow(PULSAR_BEAM_PIXELS + 1)
	for index in range(centers.size()):
		var angle := TAU * time / (9.0 + index * 2.7) + index * 1.2
		var direction := Vector2.from_angle(angle)
		var pixel_step := direction / maxf(absf(direction.x), absf(direction.y))
		var pulse := 0.5 + 0.5 * cos(angle * 2.0)
		var center := start + centers[index]
		var first := center + ((visible_bounds.position - center) / tile_size).ceil() * tile_size
		var repeats := ((visible_bounds.end - first) / tile_size).ceil()
		for x in range(int(repeats.x)):
			for y in range(int(repeats.y)):
				_draw_pulsar(canvas, first + Vector2(x, y) * tile_size, pixel_step, pulse)

static func _draw_pulsar(canvas: Node2D, center: Vector2, pixel_step: Vector2, pulse: float) -> void:
	var beam_opacity := lerpf(0.24, 0.64, pulse)
	for index in range(1, PULSAR_BEAM_PIXELS + 1):
		var offset := pixel_step * index
		var fade := 1.0 - float(index) / (PULSAR_BEAM_PIXELS + 1)
		var color := Color(PULSAR_COLOR, beam_opacity * fade)
		canvas.draw_rect(Rect2((center + offset).floor(), Vector2.ONE), color)
		canvas.draw_rect(Rect2((center - offset).floor(), Vector2.ONE), color)
	var pixel := center.floor()
	canvas.draw_rect(Rect2(pixel - Vector2.ONE, Vector2(3, 3)), Color(PULSAR_COLOR, 0.22))
	canvas.draw_rect(Rect2(pixel, Vector2.ONE), Color("#d6ebff", 0.9))

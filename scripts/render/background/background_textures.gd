extends RefCounted

const STARFIELD_SIZE := Vector2i(1920, 1080)
const BLUE_STAR_COLOR := Color("#7e86bf")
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
const DUST_TILE_SIZE := Vector2i(1280, 720)
const DUST_CELL_SIZE := Vector2i(1280, 240)
const DUST_COLORS := [
	Color("#8271b1"),
	Color("#628f9c"),
	Color("#ad7b72"),
]
const TWINKLING_STARS_PER_TILE := 28

static func generate_dust_layer() -> Texture2D:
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

static func _paint_dust_cloud(image: Image, start: Vector2i, size: Vector2i, noise: FastNoiseLite,
		dust_color: Color) -> void:
	var half_size := Vector2(size) * 0.5
	for y in range(size.y):
		for x in range(size.x):
			var offset := (Vector2(x, y) - half_size) / half_size
			var envelope := maxf(0.0, 1.0 - offset.length_squared())
			var density := envelope * (0.46 + noise.get_noise_2d(x, y) * 0.95)
			var opacity := floorf(clampf((density - 0.18) * 0.37, 0.0, 0.24) / 0.04) * 0.04
			image.set_pixelv(start + Vector2i(x, y), Color(dust_color, opacity))

static func generate_starfield(config: Dictionary, twinkling_stars: Array[Vector2i]) -> Texture2D:
	var layer_seed: int = config.get("seed", 0)
	var mask: int = config.get("mask", 0)
	var image := Image.create(STARFIELD_SIZE.x, STARFIELD_SIZE.y, false, Image.FORMAT_RGBA8)
	image.fill(Color.TRANSPARENT)
	if config.get("galaxies", false):
		_paint_distant_galaxies(image)
		_paint_asteroid_ring(image, Vector2i(397, 313), 28, -0.44, 35837)
		_paint_asteroid_ring(image, Vector2i(1451, 783), 33, 0.68, 65129)
	_paint_distant_bodies(image, layer_seed)
	if config.get("dim", false):
		_paint_stars(image, 1500, layer_seed, mask, Color("#4b5072"), 0.0, false)
		_paint_stars(image, 250, layer_seed + 2934, mask + 2938,
			BLUE_STAR_COLOR, 0.37, true, twinkling_stars)
		_paint_stars(image, 15, layer_seed + 3748, 0, Color("#ffd363"), 0.0, true)
		_paint_black_hole(image, layer_seed)
		_paint_black_hole(image, layer_seed + 131)
	else:
		_paint_stars(image, 1000, layer_seed, mask, BLUE_STAR_COLOR, 0.37, true, twinkling_stars)
		_paint_stars(image, 30, layer_seed + 6454, 0, Color("#ffd363"), 0.0, true)
	return ImageTexture.create_from_image(image)

static func _paint_distant_galaxies(image: Image) -> void:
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

static func _paint_spiral_galaxy(image: Image, center: Vector2i, radius: int, tilt: float,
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

static func _paint_asteroid_ring(image: Image, center: Vector2i, radius: int, tilt: float,
		placement_seed: int) -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = placement_seed
	var axes := Vector2(radius, radius * 0.58)
	var count := 24
	for index in range(count):
		var angle := TAU * (index + rng.randf_range(-0.25, 0.25)) / count
		var offset := (Vector2.from_angle(angle) * axes * rng.randf_range(0.85, 1.15)).rotated(tilt)
		paint_asteroid(image, center + Vector2i(offset.round()), rng.randi_range(1, 3), angle)

static func paint_asteroid(image: Image, center: Vector2i, radius: int, tilt: float) -> void:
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

static func _paint_black_hole(image: Image, layer_seed: int) -> void:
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

static func _paint_distant_bodies(image: Image, layer_seed: int) -> void:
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
				paint_distant_planet(image, center, radius, color, banded, ringed)

static func _paint_crescent_planet(image: Image, center: Vector2i, radius: int, color: Color) -> void:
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

static func paint_distant_planet(image: Image, center: Vector2i, radius: int, color: Color,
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

static func _paint_distant_planet_ring(image: Image, center: Vector2i, radius: int, color: Color,
		foreground: bool) -> void:
	var axes := Vector2(1.7, 0.46) * radius
	var extent := ceili(axes.x)
	for y in range(-radius, radius + 1):
		for x in range(-extent, extent + 1):
			var offset := Vector2(x, y).rotated(0.3)
			var distance := (offset / axes).length()
			if distance >= 0.73 and distance <= 1.0 and (offset.y >= 0.0) == foreground:
				image.set_pixelv(center + Vector2i(x, y), Color(color.lightened(0.15), 0.55))

static func _paint_stars(image: Image, count: int, star_seed: int, mask_seed: int,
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

static func generate_star_centers(grid: Vector2i, placement_seed: int) -> Array[Vector2]:
	var rng := RandomNumberGenerator.new()
	rng.seed = placement_seed
	var centers: Array[Vector2] = []
	var cell_size := Vector2(STARFIELD_SIZE) / Vector2(grid)
	for y in range(grid.y):
		for x in range(grid.x):
			var jitter := Vector2(rng.randf_range(0.18, 0.82), rng.randf_range(0.18, 0.82))
			centers.append((Vector2(x, y) + jitter) * cell_size)
	return centers

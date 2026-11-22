extends RefCounted

const Textures = preload("background_textures.gd")
const SHOOTING_STAR_CELL_SIZE := Vector2i(480, 180)
const SATELLITES_PER_TILE := 6
const ASTEROID_GROUP_SIZE := Vector2i(104, 58)
const ASTEROID_GROUPS_PER_TILE := 6
const ASTEROID_BELT_SIZE := Vector2i(264, 72)
const SHUTTLE_SIZE := Vector2i(22, 11)
const SHOOTING_STAR_TRAIL_PIXELS := 12

var _shooting_stars: Array[DriftingObject] = []
var _satellites: Array[DriftingObject] = []
var _asteroid_groups: Array[DriftingObject] = []
var _asteroid_belts: Array[DriftingObject] = []
var _shuttles: Array[DriftingObject] = []

class DriftingObject:
	var start: Vector2
	var velocity: Vector2

class TexturedDriftingObject extends DriftingObject:
	var texture: Texture2D

func _init() -> void:
	_generate_shooting_star_paths()
	_generate_satellite_paths()
	_generate_asteroid_groups()
	_generate_asteroid_belt()
	_generate_shuttles()

func draw(canvas: Node2D, bounds: Rect2, time: float) -> void:
	_draw_drifting_objects(time, _shooting_stars, bounds.grow(SHOOTING_STAR_TRAIL_PIXELS + 1),
		_draw_shooting_star.bind(canvas))
	_draw_drifting_objects(time, _satellites, bounds.grow(9.0), _draw_satellite.bind(canvas, time))
	_draw_drifting_objects(time, _asteroid_groups, bounds.grow(ASTEROID_GROUP_SIZE.x * 0.5),
		_draw_textured_object.bind(canvas))
	_draw_drifting_objects(time, _asteroid_belts, bounds.grow(ASTEROID_BELT_SIZE.x * 0.5),
		_draw_textured_object.bind(canvas))
	_draw_drifting_objects(time, _shuttles, bounds.grow(SHUTTLE_SIZE.x * 0.5),
		_draw_textured_object.bind(canvas))

func _generate_shooting_star_paths() -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = 7361
	for y in range(0, Textures.STARFIELD_SIZE.y, SHOOTING_STAR_CELL_SIZE.y):
		for x in range(0, Textures.STARFIELD_SIZE.x, SHOOTING_STAR_CELL_SIZE.x):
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
		satellite.start = Vector2(rng.randf_range(0.0, Textures.STARFIELD_SIZE.x),
			(row + rng.randf_range(0.1, 0.9)) * Textures.STARFIELD_SIZE.y / SATELLITES_PER_TILE)
		var direction := -1.0 if rng.randf() < 0.5 else 1.0
		satellite.velocity = Vector2(direction * rng.randf_range(3.0, 6.0),
			rng.randf_range(-1.7, 1.7))
		_satellites.append(satellite)

func _generate_asteroid_groups() -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = 25319
	for row in range(ASTEROID_GROUPS_PER_TILE):
		var group := TexturedDriftingObject.new()
		group.start = Vector2(rng.randf_range(0.0, Textures.STARFIELD_SIZE.x),
			(row + rng.randf_range(0.15, 0.85)) * Textures.STARFIELD_SIZE.y / ASTEROID_GROUPS_PER_TILE)
		var direction := -1.0 if rng.randf() < 0.5 else 1.0
		group.velocity = Vector2(direction * rng.randf_range(5.0, 9.0),
			rng.randf_range(-2.5, 2.5))
		var image := Image.create(ASTEROID_GROUP_SIZE.x, ASTEROID_GROUP_SIZE.y, false,
			Image.FORMAT_RGBA8)
		for index in range(rng.randi_range(3, 5)):
			var center := Vector2i(14 + index * 19 + rng.randi_range(-2, 2),
				rng.randi_range(12, ASTEROID_GROUP_SIZE.y - 13))
			Textures.paint_asteroid(image, center, rng.randi_range(3, 7), rng.randf_range(0.0, TAU))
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
	belt.start = Vector2(rng.randf_range(0.0, Textures.STARFIELD_SIZE.x),
		rng.randf_range(0.0, Textures.STARFIELD_SIZE.y))
	belt.velocity = Vector2(-4.0, 1.0)
	var image := Image.create(ASTEROID_BELT_SIZE.x, ASTEROID_BELT_SIZE.y, false, Image.FORMAT_RGBA8)
	for index in range(28):
		var x := 11 + index * 9 + rng.randi_range(-3, 3)
		var y := roundi(55.0 - x * 0.15) + rng.randi_range(-13, 13)
		Textures.paint_asteroid(image, Vector2i(x, y), rng.randi_range(1, 3), rng.randf_range(0.0, TAU))
	belt.texture = ImageTexture.create_from_image(image)
	_asteroid_belts.append(belt)

func _generate_shuttles() -> void:
	var rng := RandomNumberGenerator.new()
	rng.seed = 63823
	var shuttle_centers := Textures.generate_star_centers(Vector2i(2, 2), 57109)
	for index in range(shuttle_centers.size()):
		var shuttle := TexturedDriftingObject.new()
		shuttle.start = shuttle_centers[index]
		var direction := -1.0 if index % 2 == 0 else 1.0
		shuttle.velocity = Vector2(direction * rng.randf_range(17.0, 24.0), rng.randf_range(-2.0, 2.0))
		shuttle.texture = _generate_shuttle_texture(direction < 0.0)
		_shuttles.append(shuttle)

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

func _draw_drifting_objects(time: float, objects: Array[DriftingObject], bounds: Rect2, draw_object: Callable) -> void:
	var tile_size := Vector2(Textures.STARFIELD_SIZE)
	for object in objects:
		var center := (object.start + object.velocity * time).posmodv(tile_size)
		var first := center + ((bounds.position - center) / tile_size).ceil() * tile_size
		var repeats := ((bounds.end - first) / tile_size).ceil()
		for x in range(int(repeats.x)):
			for y in range(int(repeats.y)):
				draw_object.call(first + Vector2(x, y) * tile_size, object)

func _draw_textured_object(center: Vector2, object: TexturedDriftingObject, canvas: Node2D) -> void:
	canvas.draw_texture(object.texture, (center - object.texture.get_size() * 0.5).floor())

func _draw_shooting_star(head: Vector2, star: DriftingObject, canvas: Node2D) -> void:
	var longest_axis := maxf(absf(star.velocity.x), absf(star.velocity.y))
	var pixel_step := star.velocity / longest_axis
	for index in range(SHOOTING_STAR_TRAIL_PIXELS, 0, -1):
		var pixel := (head - pixel_step * index).floor()
		var trail_opacity := 0.35 * (1.0 - float(index) / (SHOOTING_STAR_TRAIL_PIXELS + 1))
		canvas.draw_rect(Rect2(pixel, Vector2.ONE), Color(Textures.BLUE_STAR_COLOR, trail_opacity))
	canvas.draw_rect(Rect2(head.floor(), Vector2.ONE), Color(Textures.BLUE_STAR_COLOR, 0.5))

func _draw_satellite(center: Vector2, satellite: DriftingObject, canvas: Node2D, time: float) -> void:
	var pixel := center.floor()
	canvas.draw_rect(Rect2(pixel + Vector2(-7, 0), Vector2(15, 1)), Color("#485565"))
	for wing_x in [-7, 3]:
		var wing := pixel + Vector2(wing_x, -1)
		canvas.draw_rect(Rect2(wing, Vector2(5, 3)), Color("#303f60"))
		canvas.draw_rect(Rect2(wing, Vector2(5, 1)), Color("#566585"))
		canvas.draw_rect(Rect2(wing + Vector2(2, 1), Vector2.ONE), Color("#566585"))
	canvas.draw_rect(Rect2(pixel + Vector2(-2, -2), Vector2(5, 5)), Color("#73747f"))
	canvas.draw_rect(Rect2(pixel + Vector2(-2, -2), Vector2(5, 1)), Color("#a3a0a1"))
	canvas.draw_rect(Rect2(pixel + Vector2(0, -4), Vector2(1, 2)), Color("#73747f"))
	var flash := fposmod(time + satellite.start.x * 0.02, 1.6) < 0.18
	var light := Color("#f4ad88") if flash else Color("#654b56")
	canvas.draw_rect(Rect2(pixel + Vector2(1, 0), Vector2.ONE), light)

class_name SquadPortraitRenderer
extends RefCounted

enum Facing { SOUTH, NORTH, EAST, WEST }

const BODY_TEXTURES := {
	&"human": preload("res://assets/sprites/mobs/human/directions.png"),
	&"reptilian": preload("res://assets/sprites/mobs/reptilian/directions.png"),
	&"vox": preload("res://assets/sprites/mobs/vox/directions.png"),
}
const REPTILIAN_TAIL_BACK := preload("res://assets/sprites/mobs/reptilian/tail_smooth_behind.png")
const REPTILIAN_TAIL_FRONT := preload("res://assets/sprites/mobs/reptilian/tail_smooth_front.png")
const REPTILIAN_TAIL_HIGHLIGHT := Color("fcfcfd")
const PASSENGER_UNIFORM := preload("res://assets/sprites/items/clothing/passenger_jumpsuit/equipped.png")
# The south-facing frame comes first in each imported four-direction sheet.
const FRONT_FRAME := Rect2i(0, 0, 32, 32)

static func portrait(species: StringName, appearance: AppearanceComponent, facing := Facing.SOUTH, wears_uniform := false) -> ImageTexture:
	var frame := _body_image(species, appearance, facing)
	if wears_uniform:
		var region := Rect2i(Vector2i(facing % 2, facing >> 1) * FRONT_FRAME.size, FRONT_FRAME.size)
		frame.blend_rect(PASSENGER_UNIFORM.get_image(), region, Vector2i.ZERO)
	return ImageTexture.create_from_image(frame)

static func preview_portrait(species: StringName, appearance: AppearanceComponent) -> ImageTexture:
	var frame := _body_image(species, appearance, Facing.SOUTH)
	var scaled_size := Vector2i((Vector2(FRONT_FRAME.size) * appearance.body_scale()).round())
	frame.resize(scaled_size.x, scaled_size.y, Image.INTERPOLATE_NEAREST)
	# Keep the canvas fixed so the portrait control does not scale the body back to fit.
	var canvas_size := Vector2i(Vector2(FRONT_FRAME.size) * (AppearanceComponent.MAX_BODY_SIZE / 100.0))
	var canvas := Image.create_empty(canvas_size.x, canvas_size.y, false, Image.FORMAT_RGBA8)
	var offset := Vector2i(Vector2(canvas_size - scaled_size) / 2.0)
	canvas.blit_rect(frame, Rect2i(Vector2i.ZERO, scaled_size), offset)
	return ImageTexture.create_from_image(canvas)

static func _body_image(species: StringName, appearance: AppearanceComponent, facing: Facing) -> Image:
	var region := Rect2i(Vector2i(facing % 2, facing >> 1) * FRONT_FRAME.size, FRONT_FRAME.size)
	var sheet: Texture2D = BODY_TEXTURES[species]
	var frame := sheet.get_image().get_region(region)
	_recolor(frame, species, appearance)
	if species != &"reptilian":
		return frame

	var back := REPTILIAN_TAIL_BACK.get_image().get_region(region)
	var front := REPTILIAN_TAIL_FRONT.get_image().get_region(region)
	_recolor(back, species, appearance, true)
	_recolor(front, species, appearance, true)
	back.blend_rect(frame, FRONT_FRAME, Vector2i.ZERO)
	back.blend_rect(front, FRONT_FRAME, Vector2i.ZERO)
	return back

static func _recolor(frame: Image, species: StringName, appearance: AppearanceComponent, is_tail: bool = false) -> void:
	var default_skin: Color = AppearanceComponent.SKIN_DEFAULTS[species]
	var default_eye: Color = AppearanceComponent.EYE_DEFAULTS[species]
	if appearance.skin_color == default_skin and (is_tail or appearance.eye_color == default_eye):
		return
	var skin_highlight := REPTILIAN_TAIL_HIGHLIGHT if is_tail else default_skin
	for y in range(frame.get_height()):
		for x in range(frame.get_width()):
			var pixel := frame.get_pixel(x, y)
			if is_zero_approx(pixel.a):
				continue
			if not is_tail and pixel.is_equal_approx(default_eye):
				frame.set_pixel(x, y, Color(appearance.eye_color, pixel.a))
			elif appearance.skin_color != default_skin and (is_tail or _is_skin(pixel, species)):
				var shade := clampf(pixel.get_luminance() / skin_highlight.get_luminance(), 0.0, 1.0)
				frame.set_pixel(x, y, Color(appearance.skin_color.darkened(1.0 - shade), pixel.a))

static func _is_skin(pixel: Color, species: StringName) -> bool:
	match species:
		&"human":
			return pixel.r > pixel.g and pixel.g > pixel.b
		&"reptilian":
			return pixel.r8 == pixel.g8 and pixel.g8 == pixel.b8 and pixel.r8 <= 182
		&"vox":
			return pixel.g > pixel.r and pixel.r > pixel.b
	return false

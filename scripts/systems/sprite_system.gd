class_name SpriteSystem
extends System

const Sprite = preload("res://scripts/components/sprite_component.gd")
const Transform = preload("res://scripts/components/transform_component.gd")

var ambient_color := Color.WHITE
var light_sampler: Callable

var _root: Node2D
var _sprites: Dictionary[int, Sprite2D] = {}

func _init(manager: EntityManager, render_root: Node2D) -> void:
	super(manager)
	_root = render_root

func update(_delta: float) -> void:
	var active: Dictionary[int, bool] = {}
	for entity in entities.get_entities_with(Sprite):
		var transform := entity.get_component(Transform) as Transform
		var appearance := entity.get_component(Sprite) as Sprite
		if transform == null or appearance.texture == null:
			continue
		active[entity.id] = true
		if not _sprites.has(entity.id):
			var new_sprite := Sprite2D.new()
			new_sprite.name = "Entity_%d" % entity.id
			new_sprite.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
			new_sprite.z_index = 1
			_root.add_child(new_sprite)
			_sprites[entity.id] = new_sprite
		var sprite := _sprites[entity.id]
		sprite.texture = appearance.texture
		sprite.self_modulate = Color(appearance.brightness, appearance.brightness, appearance.brightness)
		sprite.position = transform.position
		sprite.rotation_degrees = transform.rotation
		sprite.modulate = light_sampler.call(sprite.global_position) if light_sampler.is_valid() else ambient_color
		_update_uniform(sprite, appearance)
	for id in _sprites.keys():
		if not active.has(id):
			_remove_sprite(id)

func _update_uniform(sprite: Sprite2D, appearance: Sprite) -> void:
	var uniform := sprite.get_node_or_null("Uniform") as Sprite2D
	if appearance.uniform_sheet == null:
		if uniform != null:
			uniform.free()
		return
	if uniform == null:
		uniform = Sprite2D.new()
		uniform.name = "Uniform"
		sprite.add_child(uniform)
	uniform.texture = appearance.get_uniform_texture(appearance.direction)
	uniform.self_modulate = sprite.self_modulate

func shutdown() -> void:
	for id in _sprites.keys():
		_remove_sprite(id)

func get_sprite(entity_id: int) -> Sprite2D:
	return _sprites.get(entity_id)

func _remove_sprite(id: int) -> void:
	var sprite := _sprites[id]
	if is_instance_valid(sprite):
		sprite.free()
	_sprites.erase(id)

func pick_entity(world_position: Vector2, required_component: Script = null) -> Entity:
	var selected: Sprite2D
	var result: Entity
	for id in _sprites:
		var entity := entities.get_entity(id)
		if entity == null or (required_component != null and not entity.has_component(required_component)):
			continue
		var sprite := _sprites[id]
		if not is_instance_valid(sprite) or not sprite.is_visible_in_tree() or sprite.modulate.a <= 0.0:
			continue
		var point := sprite.to_local(world_position)
		if not sprite.get_rect().has_point(point) or not sprite.is_pixel_opaque(point):
			continue
		if selected != null and (sprite.z_index < selected.z_index or (sprite.z_index == selected.z_index and sprite.get_index() < selected.get_index())):
			continue
		selected = sprite
		result = entity
	return result

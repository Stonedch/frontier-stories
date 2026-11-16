class_name SpriteSystem
extends System

const Sprite = preload("res://scripts/components/sprite_component.gd")
const Transform = preload("res://scripts/components/transform_component.gd")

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
		sprite.position = transform.position
		sprite.rotation = transform.rotation
	for id in _sprites.keys():
		if not active.has(id):
			_remove_sprite(id)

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

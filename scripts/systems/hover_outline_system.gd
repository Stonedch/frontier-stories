class_name HoverOutlineSystem
extends System

const Outline = preload("res://scripts/components/hover_outline_component.gd")
const Renderer = preload("res://scripts/systems/sprite_system.gd")
const OUTLINE_SHADER = preload("res://resources/shaders/hover_outline.gdshader")

var _root: Node2D
var _renderer: Renderer
var _hovered_sprite: Sprite2D
var _previous_material: Material
var _material: ShaderMaterial

func _init(manager: EntityManager, render_root: Node2D, renderer: Renderer) -> void:
	super(manager)
	_root = render_root
	_renderer = renderer
	_material = ShaderMaterial.new()
	_material.shader = OUTLINE_SHADER

func update(_delta: float) -> void:
	if not is_instance_valid(_root) or not _root.is_inside_tree():
		_clear_hover()
		return
	var viewport := _root.get_viewport()
	if not viewport.get_visible_rect().has_point(viewport.get_mouse_position()) or viewport.gui_get_hovered_control() != null:
		_clear_hover()
		return
	update_hover(_root.get_global_mouse_position())

func update_hover(world_position: Vector2) -> void:
	var selected: Sprite2D
	var outline: Outline
	for entity in entities.get_entities_with(Outline):
		var sprite := _renderer.get_sprite(entity.id)
		if not is_instance_valid(sprite) or not sprite.is_visible_in_tree() or sprite.modulate.a <= 0.0:
			continue
		var point := sprite.to_local(world_position)
		if not sprite.get_rect().has_point(point) or not sprite.is_pixel_opaque(point):
			continue
		if selected != null:
			if sprite.z_index < selected.z_index or (sprite.z_index == selected.z_index and sprite.get_index() < selected.get_index()):
				continue
		selected = sprite
		outline = entity.get_component(Outline) as Outline
	if selected != _hovered_sprite:
		_clear_hover()
		if selected != null:
			_hovered_sprite = selected
			_previous_material = selected.material
			selected.material = _material
	if outline != null:
		_material.set_shader_parameter("outline_color", outline.color)
		_material.set_shader_parameter("outline_width", outline.width)

func shutdown() -> void:
	_clear_hover()

func _clear_hover() -> void:
	if is_instance_valid(_hovered_sprite) and _hovered_sprite.material == _material:
		_hovered_sprite.material = _previous_material
	_hovered_sprite = null
	_previous_material = null

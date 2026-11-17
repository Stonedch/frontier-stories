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
	var entity := _renderer.pick_entity(world_position, Outline)
	var selected := _renderer.get_sprite(entity.id) if entity != null else null
	var outline := entity.get_component(Outline) as Outline if entity != null else null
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

@tool
extends Node2D

const BreachLighting = preload("res://scripts/maps/breach_lighting.gd")
const Marker = preload("res://scripts/maps/entity_marker.gd")

@export var preview_lighting := true:
	set(value):
		preview_lighting = value
		if Engine.is_editor_hint() and is_inside_tree():
			_refresh_preview.call_deferred()

var _lighting: BreachLighting

func _ready() -> void:
	if Engine.is_editor_hint():
		_refresh_preview.call_deferred()

func _refresh_preview() -> void:
	if not is_inside_tree():
		return
	if not preview_lighting:
		if is_instance_valid(_lighting):
			_lighting.clear_preview_materials()
			_lighting.queue_free()
			_lighting = null
		return
	if not is_instance_valid(_lighting):
		_lighting = BreachLighting.new(modulate, null, self)
		_lighting.set_preview_marker_provider(_get_markers)
		add_child(_lighting, false, Node.INTERNAL_MODE_BACK)
		_lighting.set_layers(get_node_or_null(^"Floor") as TileMapLayer,
			get_node_or_null(^"Walls") as TileMapLayer)

func _get_markers() -> Array[Marker]:
	var markers: Array[Marker] = []
	_collect_markers(self, markers)
	return markers

func _collect_markers(node: Node, markers: Array[Marker]) -> void:
	if node is Marker:
		markers.append(node)
	for child in node.get_children():
		_collect_markers(child, markers)

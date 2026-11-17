class_name DebugOverlay
extends VBoxContainer

const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const Maps = preload("res://scripts/maps/map_controller.gd")
const Camera = preload("res://scripts/render/entity_camera.gd")
const Transform = preload("res://scripts/components/transform_component.gd")

@export var ecs: ECS
@export var maps: Maps
@export var camera: Camera

# Independent, mouse-transparent monitors, following SS14's F3 overlay layout.
const UPDATE_INTERVAL := 0.2
const PANEL_BLUE := Color(0.26, 0.41, 1.0, 0.54)
const PANEL_GREEN := Color(0.14, 0.53, 0.15, 0.54)
const PANEL_PURPLE := Color(0.49, 0.25, 1.0, 0.54)

class FrameGraph extends Control:
	const SAMPLE_COUNT := 120
	const TARGET_MS := 1000.0 / 60.0
	var samples := PackedFloat32Array()
	var next_sample := 0
	var sample_count := 0

	func _init() -> void:
		mouse_filter = Control.MOUSE_FILTER_IGNORE
		custom_minimum_size = Vector2(360, 54)
		samples.resize(SAMPLE_COUNT)

	func record(milliseconds: float) -> void:
		samples[next_sample] = milliseconds
		next_sample = (next_sample + 1) % SAMPLE_COUNT
		sample_count = mini(sample_count + 1, SAMPLE_COUNT)
		queue_redraw()

	func _draw() -> void:
		draw_rect(Rect2(Vector2.ZERO, size), Color(0.02, 0.03, 0.05, 0.8))
		var maximum := TARGET_MS * 2.0
		for value in samples:
			maximum = maxf(maximum, value)
		var bar_width := size.x / SAMPLE_COUNT
		for index in range(sample_count):
			var slot := (next_sample - sample_count + index + SAMPLE_COUNT) % SAMPLE_COUNT
			var value := samples[slot]
			var height := value / maximum * size.y
			var color := Color.LIME_GREEN
			if value > TARGET_MS * 2.0:
				color = Color.TOMATO
			elif value > TARGET_MS * 1.05:
				color = Color.YELLOW
			var x := (SAMPLE_COUNT - sample_count + index) * bar_width
			draw_rect(Rect2(x, size.y - height, maxf(1.0, bar_width - 1.0), height), color)
		var target_y := size.y - TARGET_MS / maximum * size.y
		draw_line(Vector2(0, target_y), Vector2(size.x, target_y), Color(1, 1, 1, 0.5))

var _tick_count := 0
var _simulation_time := 0.0
var _started_at := 0
var _previous_frame := 0
var _until_refresh := 0.0
var _frame_ms := 0.0
var _labels: Dictionary[String, Label] = {}
var _panels: Dictionary[String, Control] = {}
var _frame_graph: FrameGraph

func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_theme_constant_override("separation", 2)
	add_theme_font_size_override("font_size", 13)
	add_theme_color_override("font_shadow_color", Color.BLACK)
	add_theme_constant_override("shadow_offset_x", 1)
	add_theme_constant_override("shadow_offset_y", 1)
	_started_at = Time.get_ticks_usec()
	_add_monitor("fps", Color(0, 0, 0, 0.65))
	_add_monitor("coords", PANEL_BLUE)
	_add_monitor("time", PANEL_GREEN)
	_add_monitor("frames", Color(0, 0, 0, 0.65))
	_frame_graph = FrameGraph.new()
	_panels["frames"].get_child(0).add_child(_frame_graph)
	_add_monitor("memory", PANEL_PURPLE)
	_add_monitor("render", PANEL_BLUE)
	_add_monitor("world", PANEL_GREEN)
	_add_monitor("input", PANEL_BLUE)
	_add_monitor("system", PANEL_GREEN)
	_labels["system"].text = "Godot %s | %s\n%s" % [
		Engine.get_version_info().get("string", ""), OS.get_name(), OS.get_processor_name()
	]
	visible = false
	set_process(false)

func _add_monitor(id: String, color: Color) -> void:
	var panel := PanelContainer.new()
	panel.name = id.to_pascal_case()
	panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	panel.size_flags_horizontal = Control.SIZE_SHRINK_BEGIN
	var style := StyleBoxFlat.new()
	style.bg_color = color
	style.content_margin_left = 5
	style.content_margin_right = 5
	style.content_margin_top = 3
	style.content_margin_bottom = 3
	panel.add_theme_stylebox_override("panel", style)
	var contents := VBoxContainer.new()
	contents.mouse_filter = Control.MOUSE_FILTER_IGNORE
	contents.add_theme_constant_override("separation", 2)
	var label := Label.new()
	label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	contents.add_child(label)
	panel.add_child(contents)
	add_child(panel)
	_labels[id] = label
	_panels[id] = panel

func _input(event: InputEvent) -> void:
	if GameSettings.is_rebinding():
		return
	if event.is_action_pressed("toggle_debug_monitors") and not event.is_echo():
		set_overlay_visible(not visible)
		get_viewport().set_input_as_handled()

func set_overlay_visible(enabled: bool) -> void:
	visible = enabled
	set_process(enabled)
	if enabled:
		_previous_frame = Time.get_ticks_usec()
		_until_refresh = 0.0
		_refresh_monitors()

# Allows game tools to control individual monitors without rebuilding the overlay.
func set_monitor(id: String, enabled: bool) -> void:
	if _panels.has(id):
		_panels[id].visible = enabled

func _physics_process(delta: float) -> void:
	if not get_tree().paused:
		_tick_count += 1
		_simulation_time += delta

func _process(delta: float) -> void:
	if not is_visible_in_tree():
		return
	var now := Time.get_ticks_usec()
	_frame_ms = (now - _previous_frame) / 1000.0
	_previous_frame = now
	if _panels["frames"].visible:
		_frame_graph.record(_frame_ms)
	_until_refresh -= delta
	if _until_refresh <= 0.0:
		_refresh_monitors()
		_until_refresh = UPDATE_INTERVAL

func _refresh_monitors() -> void:
	_set_text("fps", "FPS: %d | Frame: %.2f ms | %s: hide" % [
		Engine.get_frames_per_second(), _frame_ms, GameSettings.binding_text("toggle_debug_monitors")
	])
	_refresh_coordinates()
	_set_text("time", "Paused: %s | Tick: %d | Tick rate: %d Hz\nSim: %.2f s | Real: %.2f s | Frame: %d" % [
		get_tree().paused, _tick_count, Engine.physics_ticks_per_second,
		_simulation_time, (Time.get_ticks_usec() - _started_at) / 1000000.0,
		Engine.get_process_frames()
	])
	_set_text("frames", "Frame time (120 frames) | line: 16.67 ms / 60 FPS")
	_set_text("memory", "Memory: %s | Peak: %s\nObjects: %d | Resources: %d | Nodes: %d" % [
		_memory_text(Performance.get_monitor(Performance.MEMORY_STATIC)),
		_memory_text(OS.get_static_memory_peak_usage()),
		Performance.get_monitor(Performance.OBJECT_COUNT),
		Performance.get_monitor(Performance.OBJECT_RESOURCE_COUNT),
		Performance.get_monitor(Performance.OBJECT_NODE_COUNT)
	])
	_set_text("render", "Renderer: %s | Draw calls: %d\nObjects drawn: %d | Primitives: %d" % [
		RenderingServer.get_current_rendering_method(),
		Performance.get_monitor(Performance.RENDER_TOTAL_DRAW_CALLS_IN_FRAME),
		Performance.get_monitor(Performance.RENDER_TOTAL_OBJECTS_IN_FRAME),
		Performance.get_monitor(Performance.RENDER_TOTAL_PRIMITIVES_IN_FRAME)
	])
	var layers := _map_layers()
	var cells := 0
	for layer in layers:
		cells += layer.get_used_cells().size()
	var map := maps.get_map() if is_instance_valid(maps) else null
	_set_text("world", "Entities: %d | Systems: %d | Map: %s\nTile layers: %d | Cells: %d\nProcess: %.2f ms | Physics: %.2f ms" % [
		ecs.entities.get_entity_size() if is_instance_valid(ecs) else 0,
		ecs.systems.size() if is_instance_valid(ecs) else 0,
		map.name if is_instance_valid(map) else "none", layers.size(), cells,
		Performance.get_monitor(Performance.TIME_PROCESS) * 1000.0,
		Performance.get_monitor(Performance.TIME_PHYSICS_PROCESS) * 1000.0
	])
	var actions := PackedStringArray()
	for action in InputMap.get_actions():
		if not action.begins_with("ui_") and Input.is_action_pressed(action):
			actions.append(action)
	_set_text("input", "Input: %s" % (", ".join(actions) if not actions.is_empty() else "none"))

func _refresh_coordinates() -> void:
	if not _panels["coords"].visible:
		return
	var mouse_screen := get_viewport().get_mouse_position()
	var mouse_world := get_viewport().get_canvas_transform().affine_inverse() * mouse_screen
	var text := "Positioning Debug\nScreen: %s | Mouse: %s\nMouse world: %s\nTile: %s" % [
		get_viewport_rect().size, mouse_screen, _format_position(mouse_world), _tile_text(mouse_world)
	]
	var entity: Entity
	if is_instance_valid(ecs) and is_instance_valid(camera):
		entity = ecs.entities.get_entity(camera.target_entity_id)
	var transform := entity.get_component(Transform) as Transform if entity != null else null
	if transform != null and is_instance_valid(ecs.render_root):
		var world := ecs.render_root.to_global(transform.position)
		var screen := ecs.render_root.get_global_transform_with_canvas() * transform.position
		text += "\nTarget: %s (#%d) | Rotation: %.1f deg\n  World: %s | Tile: %s\n  Screen: %s" % [
			entity.get_display_name(), entity.id, rad_to_deg(transform.rotation),
			_format_position(world), _tile_text(world), _format_position(screen)
		]
	else:
		text += "\nTarget: no attached entity"
	_set_text("coords", text)

func _map_layers() -> Array[TileMapLayer]:
	var result: Array[TileMapLayer] = []
	var map := maps.get_map() if is_instance_valid(maps) else null
	if is_instance_valid(map):
		_collect_layers(map, result)
	return result

func _collect_layers(node: Node, result: Array[TileMapLayer]) -> void:
	if node is TileMapLayer and node.enabled and node.tile_set != null:
		result.append(node)
	for child in node.get_children():
		_collect_layers(child, result)

func _tile_text(world: Vector2) -> String:
	var entries := PackedStringArray()
	for layer in _map_layers():
		var cell := layer.local_to_map(layer.to_local(world))
		var data := layer.get_cell_tile_data(cell)
		if data == null:
			continue
		var prototype_id := ""
		if layer.tile_set.get_custom_data_layer_by_name("prototype_id") >= 0:
			prototype_id = str(data.get_custom_data("prototype_id"))
		entries.append("%s %s %s" % [layer.name, cell, prototype_id])
	return " | ".join(entries) if not entries.is_empty() else "empty / outside map"

func _set_text(id: String, value: String) -> void:
	if _panels[id].visible:
		_labels[id].text = value

func _memory_text(bytes: float) -> String:
	return "%.2f MiB" % (bytes / 1048576.0) if bytes > 0 else "n/a"

func _format_position(value: Vector2) -> String:
	return "(%.1f, %.1f)" % [value.x, value.y]

func set_console_bottom(bottom: float) -> void:
	offset_top = bottom + 8.0

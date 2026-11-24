extends RefCounted

const WORLD_LIMIT := 30_000.0
const SECTORS_PER_AXIS := 16
const STATION_CLEARANCE := 12
const DEBRIS_CLEARANCE := 4
const SHUTTLE_CHANCE := 0.12
const LOOT_MIN_SHARE := 0.25
const LOOT_MAX_SHARE := 0.50
const SHUTTLE_LOOT_MULTIPLIER := 1.0 / 3.0
const LAMP_LOOT_CHANCE := 0.05
const WORK_SLICE_USEC := 6000
const NEIGHBORS: Array[Vector2i] = [Vector2i.UP, Vector2i.DOWN, Vector2i.LEFT, Vector2i.RIGHT]

const SHUTTLE_SCENES: Array[PackedScene] = [
	preload("res://scenes/game/maps/wrecks/shuttles/courier.tscn"),
	preload("res://scenes/game/maps/wrecks/shuttles/evacuation_shuttle.tscn"),
	preload("res://scenes/game/maps/wrecks/shuttles/freighter.tscn"),
	preload("res://scenes/game/maps/wrecks/shuttles/survey_shuttle.tscn"),
	preload("res://scenes/game/maps/wrecks/shuttles/utility_tug.tscn"),
]
const DEBRIS_SCENES: Array[PackedScene] = [
	preload("res://scenes/game/maps/wrecks/debris/bent_spine.tscn"),
	preload("res://scenes/game/maps/wrecks/debris/broken_catwalk.tscn"),
	preload("res://scenes/game/maps/wrecks/debris/crescent.tscn"),
	preload("res://scenes/game/maps/wrecks/debris/deck_corner.tscn"),
	preload("res://scenes/game/maps/wrecks/debris/forked_deck.tscn"),
	preload("res://scenes/game/maps/wrecks/debris/jagged_slab.tscn"),
	preload("res://scenes/game/maps/wrecks/debris/offset_plates.tscn"),
	preload("res://scenes/game/maps/wrecks/debris/pierced_panel.tscn"),
	preload("res://scenes/game/maps/wrecks/debris/split_platform.tscn"),
	preload("res://scenes/game/maps/wrecks/debris/torn_wing.tscn"),
]

static func index_fragments(floor_layer: TileMapLayer, station_bounds: Rect2i,
		shuttle_anchors: Array[Vector2i], progress := Callable()) -> Dictionary[Vector2i, StationTileLayer.Fragment]:
	var candidates: Array[Vector2i] = []
	var remaining: Dictionary[Vector2i, bool] = {}
	for cell in floor_layer.get_used_cells():
		if not station_bounds.has_point(cell):
			candidates.append(cell)
			remaining[cell] = true
	# Tile serialization need not preserve iteration order.
	candidates.sort_custom(func(a: Vector2i, b: Vector2i) -> bool:
		return a.x < b.x if a.y == b.y else a.y < b.y)
	var by_cell: Dictionary[Vector2i, StationTileLayer.Fragment] = {}
	var number := 0
	var deadline := Time.get_ticks_usec() + WORK_SLICE_USEC
	for start in candidates:
		if not remaining.erase(start):
			continue
		var cells: Array[Vector2i] = [start]
		var index := 0
		while index < cells.size():
			for offset in NEIGHBORS:
				var neighbor := cells[index] + offset
				if remaining.erase(neighbor):
					cells.append(neighbor)
			index += 1
		number += 1
		var fragment := StationTileLayer.Fragment.new(number, cells)
		for cell in cells:
			by_cell[cell] = fragment
		if progress.is_valid() and Time.get_ticks_usec() >= deadline:
			progress.call(float(by_cell.size()) / candidates.size())
			await floor_layer.get_tree().process_frame
			deadline = Time.get_ticks_usec() + WORK_SLICE_USEC
	for anchor in shuttle_anchors:
		if by_cell.has(anchor):
			by_cell[anchor].is_shuttle = true
	return by_cell

static func populate(floor_layer: TileMapLayer, walls: TileMapLayer, entities: EntityContainer,
		progress := Callable()) -> Array[Vector2i]:
	var rng := RandomNumberGenerator.new()
	rng.randomize()
	var shuttle_anchors: Array[Vector2i] = []
	var shuttles := _instantiate_templates(SHUTTLE_SCENES)
	var debris := _instantiate_templates(DEBRIS_SCENES)

	var station_bounds := floor_layer.get_used_rect()
	for cell in walls.get_used_cells():
		var world_position := walls.to_global(walls.map_to_local(cell))
		station_bounds = station_bounds.expand(floor_layer.local_to_map(floor_layer.to_local(world_position)))
	var exclusion_zone := station_bounds.grow(STATION_CLEARANCE)
	var limit := Vector2(WORLD_LIMIT, WORLD_LIMIT)
	var first := floor_layer.local_to_map(floor_layer.to_local(-limit)) + Vector2i.ONE
	var end := floor_layer.local_to_map(floor_layer.to_local(limit))
	var sector_size := Vector2(end - first) / SECTORS_PER_AXIS
	var deadline := Time.get_ticks_usec() + WORK_SLICE_USEC
	for y in range(SECTORS_PER_AXIS):
		for x in range(SECTORS_PER_AXIS):
			var index := Vector2(x, y)
			var sector := Rect2i(first + Vector2i(index * sector_size), Vector2i.ZERO)
			sector.end = first + Vector2i((index + Vector2.ONE) * sector_size)
			var templates := shuttles if rng.randf() < SHUTTLE_CHANCE else debris
			var template := templates[rng.randi_range(0, templates.size() - 1)]
			_populate_sector(floor_layer, walls, entities, rng, sector, exclusion_zone, template, shuttle_anchors)
			if progress.is_valid() and Time.get_ticks_usec() >= deadline:
				var completed := y * SECTORS_PER_AXIS + x + 1
				progress.call(float(completed) / (SECTORS_PER_AXIS * SECTORS_PER_AXIS))
				await floor_layer.get_tree().process_frame
				deadline = Time.get_ticks_usec() + WORK_SLICE_USEC
	for template in shuttles + debris:
		template.free()
	return shuttle_anchors

static func _instantiate_templates(scenes: Array[PackedScene]) -> Array[Node]:
	var templates: Array[Node] = []
	for scene in scenes:
		templates.append(scene.instantiate())
	return templates

static func _populate_sector(floor_layer: TileMapLayer, walls: TileMapLayer, entities: EntityContainer, rng: RandomNumberGenerator,
		sector: Rect2i, exclusion_zone: Rect2i, template: Node, shuttle_anchors: Array[Vector2i]) -> void:
	var template_floor := template.get_node("Floor") as TileMapLayer
	var template_walls := template.get_node_or_null("Walls") as TileMapLayer
	var layout_bounds := template_floor.get_used_rect()
	if not layout_bounds.has_area():
		return
	if template_walls != null:
		layout_bounds = layout_bounds.merge(template_walls.get_used_rect())

	var axis := NEIGHBORS[rng.randi_range(0, NEIGHBORS.size() - 1)]
	var corner := _rotate(layout_bounds.position, axis)
	var opposite := _rotate(layout_bounds.end - Vector2i.ONE, axis)
	var footprint := Rect2i(corner.min(opposite), (corner - opposite).abs() + Vector2i.ONE)
	var margin := Vector2i(DEBRIS_CLEARANCE, DEBRIS_CLEARANCE)
	var first := sector.position - footprint.position + margin
	var last := sector.end - footprint.end - margin
	if first.x > last.x or first.y > last.y:
		return
	for _attempt in range(8):
		var origin := Vector2i(rng.randi_range(first.x, last.x), rng.randi_range(first.y, last.y))
		if Rect2i(origin + footprint.position, footprint.size).intersects(exclusion_zone):
			continue
		_stamp_tiles(template_floor, floor_layer, floor_layer, origin, axis)
		if template_walls != null:
			_stamp_tiles(template_walls, walls, floor_layer, origin, axis)
			var anchor := Vector2i.ZERO
			if template_floor.get_cell_source_id(anchor) < 0:
				anchor = template_floor.get_used_cells()[0]
			shuttle_anchors.append(origin + _rotate(anchor, axis))
		_scatter_loot(template_floor, template_walls, floor_layer, entities, origin, axis, rng)
		return

static func _scatter_loot(template_floor: TileMapLayer, template_walls: TileMapLayer, floor_layer: TileMapLayer,
		entities: EntityContainer, origin: Vector2i, axis: Vector2i, rng: RandomNumberGenerator) -> void:
	var floor_cells := template_floor.get_used_cells()
	var free_cells: Array[Vector2i] = []
	for cell in floor_cells:
		if template_walls == null or template_walls.get_cell_source_id(cell) < 0:
			free_cells.append(cell)
	var loot_multiplier := SHUTTLE_LOOT_MULTIPLIER if template_walls != null else 1.0
	var maximum := mini(floori(floor_cells.size() * LOOT_MAX_SHARE * loot_multiplier), free_cells.size())
	var minimum := mini(ceili(floor_cells.size() * LOOT_MIN_SHARE * loot_multiplier), maximum)
	var count := rng.randi_range(minimum, maximum)
	var loot := ItemCatalog.ITEMS.keys()
	var has_lamp := false
	for index in range(count):
		# Select each occupied tile once without shuffling the unused tail.
		var chosen := rng.randi_range(index, free_cells.size() - 1)
		var cell := origin + _rotate(free_cells[chosen], axis)
		free_cells[chosen] = free_cells[index]
		var position := floor_layer.to_global(floor_layer.map_to_local(cell))
		# Lamps can take an extra slot once the minimum pickup count is met.
		if index >= minimum and not has_lamp and rng.randf() < LAMP_LOOT_CHANCE:
			entities.add_persisted_entity(WorldEntityState.Kind.LAMP, {
				"position": position, "color": LightComponent.DEFAULT_COLOR, "radius": LightComponent.DEFAULT_RADIUS,
				"intensity": LightComponent.DEFAULT_INTENSITY, "visible": true,
			})
			has_lamp = true
		else:
			var item_id: StringName = loot[rng.randi_range(0, loot.size() - 1)]
			entities.add_persisted_entity(WorldEntityState.Kind.ITEM, {"id": item_id, "position": position})

static func _rotate(cell: Vector2i, axis: Vector2i) -> Vector2i:
	return axis * cell.x + Vector2i(-axis.y, axis.x) * cell.y

static func _stamp_tiles(source: TileMapLayer, target: TileMapLayer, floor_layer: TileMapLayer,
		origin: Vector2i, axis: Vector2i) -> void:
	for cell in source.get_used_cells():
		var target_cell := origin + _rotate(cell, axis)
		if target != floor_layer:
			var world_position := floor_layer.to_global(floor_layer.map_to_local(target_cell))
			target_cell = target.local_to_map(target.to_local(world_position))
		target.set_cell(target_cell, source.get_cell_source_id(cell), source.get_cell_atlas_coords(cell),
			source.get_cell_alternative_tile(cell))

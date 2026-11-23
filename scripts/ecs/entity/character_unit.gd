class_name CharacterUnit
extends Entity

const Facing := SquadPortraitRenderer.Facing

var _facing := Facing.SOUTH
var _direction_textures: Dictionary[int, Texture2D] = {}
var _wears_uniform := false

var personal_data: PersonalDataComponent:
	get:
		return get_component(PersonalDataComponent) as PersonalDataComponent

var species_data: SpeciesComponent:
	get:
		return get_component(SpeciesComponent) as SpeciesComponent

var appearance: AppearanceComponent:
	get:
		return get_component(AppearanceComponent) as AppearanceComponent

var voice: VoiceComponent:
	get:
		return get_component(VoiceComponent) as VoiceComponent

var perks: PerksComponent:
	get:
		return get_component(PerksComponent) as PerksComponent

var stats: UnitStatsComponent:
	get:
		return get_component(UnitStatsComponent) as UnitStatsComponent

var inventory: InventoryComponent:
	get:
		return get_component(InventoryComponent) as InventoryComponent

func _on_inventory_changed() -> void:
	var wears_uniform := inventory.get_slot_item(&"uniform") == &"passenger_jumpsuit"
	if wears_uniform != _wears_uniform:
		_wears_uniform = wears_uniform
		refresh_appearance()

func get_display_name() -> String:
	var display_name := personal_data.display_name()
	return display_name if not display_name.is_empty() else str(name)

func set_species(species: StringName) -> void:
	var data := species_data
	if data.species == species:
		return
	data.species = species
	appearance.reset_colors(species)

func refresh_appearance() -> void:
	_direction_textures.clear()
	$Sprite.scale = appearance.body_scale()
	_refresh_sprite()

func face_motion(world_motion: Vector2) -> void:
	var motion := world_motion.rotated(-global_rotation)
	var facing: Facing
	if absf(motion.x) > absf(motion.y):
		facing = Facing.EAST if motion.x > 0.0 else Facing.WEST
	else:
		facing = Facing.SOUTH if motion.y > 0.0 else Facing.NORTH
	if facing != _facing:
		_facing = facing
		_refresh_sprite()

func _refresh_sprite() -> void:
	if not _direction_textures.has(_facing):
		_direction_textures[_facing] = SquadPortraitRenderer.portrait(species_data.species, appearance, _facing, _wears_uniform)
	$Sprite.texture = _direction_textures[_facing]

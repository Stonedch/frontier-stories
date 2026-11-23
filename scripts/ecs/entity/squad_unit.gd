class_name SquadUnit
extends Entity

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

func get_display_name() -> String:
	var display_name := personal_data.display_name()
	return display_name if not display_name.is_empty() else str(name)

func set_species(species: StringName) -> void:
	var data := species_data
	if data.species == species:
		return
	data.species = species
	appearance.reset_colors(species)

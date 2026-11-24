class_name IdleSpeechSystem
extends System

signal unit_spoke(unit: CharacterUnit, phrase: String)

const PHRASE_COUNT := 20
const SPEECH_DURATION := 4.0

func update(delta: float, entities: EntityContainer) -> void:
	if delta <= 0.0:
		return
	for entity in entities.get_simulated_entities_with(IdleSpeechComponent):
		var unit := entity as CharacterUnit
		if unit == null:
			continue
		var speech := unit.get_component(IdleSpeechComponent) as IdleSpeechComponent
		if speech.time_remaining < 0.0:
			speech.time_remaining = randf_range(8.0, 16.0)
		speech.time_remaining -= delta
		if speech.time_remaining > 0.0:
			continue
		if speech.speaking:
			speech.speaking = false
			speech.time_remaining = randf_range(8.0, 16.0)
		else:
			_speak(unit, speech)

func _speak(unit: CharacterUnit, speech: IdleSpeechComponent) -> void:
	var previous := speech.last_phrase
	speech.last_phrase = randi_range(0, PHRASE_COUNT - 1) if previous < 0 else (
		(previous + randi_range(1, PHRASE_COUNT - 1)) % PHRASE_COUNT)
	speech.speaking = true
	speech.time_remaining = SPEECH_DURATION
	unit_spoke.emit(unit, "unit.speech.%02d" % (speech.last_phrase + 1))

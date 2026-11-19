extends RefCounted

# Inspired by Monolith's letter-based speech synthesis.
const SAMPLE_RATE := 24000
const TABLE_SIZE := 128
const MAX_SAMPLES := SAMPLE_RATE * 4
const MAX_CHARACTERS := 64
const MAX_CACHED_LINES := 64
const PITCHES := [176.0, 196.0, 217.0, 187.0]
const VOWELS := {
	"a": Vector3(730, 1250, 2550), "а": Vector3(730, 1250, 2550),
	"e": Vector3(480, 2000, 2680), "е": Vector3(440, 2240, 2840),
	"i": Vector3(310, 2310, 3000), "и": Vector3(290, 2390, 3100),
	"o": Vector3(490, 890, 2580), "о": Vector3(490, 890, 2580),
	"u": Vector3(330, 810, 2220), "у": Vector3(330, 810, 2220),
	"y": Vector3(380, 1640, 2530), "ы": Vector3(370, 1470, 2500),
	"э": Vector3(550, 1820, 2660), "ё": Vector3(455, 1160, 2800),
	"ю": Vector3(325, 1130, 2680), "я": Vector3(680, 1580, 2790),
}

var _wave_tables: Dictionary[Vector4, PackedFloat32Array] = {}
var _streams: Dictionary[String, AudioStreamWAV] = {}

func render(text: String, voice_id: int) -> AudioStreamWAV:
	var voice := posmod(voice_id, PITCHES.size())
	var key := "%d:%s" % [voice, text]
	if _streams.has(key):
		return _streams[key]

	var pitch: float = PITCHES[voice]
	var characters := text.substr(0, MAX_CHARACTERS).replace("...", "…")
	var rng := RandomNumberGenerator.new()
	rng.seed = hash(key)
	var samples := PackedFloat32Array()
	samples.resize(MAX_SAMPLES)
	var written := 0
	var last_sound := 0
	var ending := characters.strip_edges().right(1)
	for index in range(characters.length()):
		if written >= MAX_SAMPLES:
			break
		var original := characters[index]
		var letter := original.to_lower()
		var sound := _describe(letter)
		var seconds: float = sound.w if sound.w > 0.0 else _pause_length(letter)
		var length := mini(roundi(seconds * SAMPLE_RATE), MAX_SAMPLES - written)
		if length <= 0:
			continue
		if sound.w > 0.0:
			var formants := Vector3(sound.x, sound.y, sound.z)
			if index + 1 < characters.length() and not VOWELS.has(letter):
				var following := characters[index + 1].to_lower()
				if "ьеиёюя".contains(following):
					formants.y += 180.0
			var progress := float(index) / maxi(characters.length() - 1, 1)
			var contour := 1.04 - 0.13 * progress
			if ending == "?":
				contour += 0.32 * progress * progress
			elif ending == "!":
				contour += 0.10
			if original == original.to_upper() and original != letter:
				contour *= 1.05
			_render_letter(samples, written, length, letter, formants,
				pitch, pitch * contour * rng.randf_range(0.95, 1.05), rng)
			last_sound = written + length
		written += length

	if last_sound == 0:
		return null
	var pcm := PackedByteArray()
	pcm.resize(last_sound * 2)
	for index in range(last_sound):
		pcm.encode_s16(index * 2, roundi(clampf(samples[index], -1.0, 1.0) * 32767.0))
	var stream := AudioStreamWAV.new()
	stream.format = AudioStreamWAV.FORMAT_16_BITS
	stream.mix_rate = SAMPLE_RATE
	stream.data = pcm
	if _streams.size() >= MAX_CACHED_LINES:
		_streams.erase(_streams.keys()[0])
	_streams[key] = stream
	return stream

func _describe(letter: String) -> Vector4:
	if VOWELS.has(letter):
		var vowel: Vector3 = VOWELS[letter]
		return Vector4(vowel.x, vowel.y, vowel.z, 0.052)
	if "mnмн".contains(letter):
		return Vector4(275, 1400, 2500, 0.044)
	if "lrwйлр".contains(letter):
		return Vector4(390, 1550, 2530, 0.042)
	if letter == "щ":
		return Vector4(390, 2070, 2920, 0.054)
	if "sfhvzсфхвзшжщ".contains(letter):
		return Vector4(450, 1600, 2570, 0.045)
	if "bcdgjkpqtxбгдкптцч".contains(letter):
		return Vector4(520, 1350 + letter.unicode_at(0) % 4 * 180, 2620, 0.038)
	if "0123456789".contains(letter):
		return Vector4(480, 1150 + letter.to_int() * 105, 2600, 0.051)
	return Vector4.ZERO

func _pause_length(character: String) -> float:
	match character:
		".", "?", "!", "…":
			return 0.17
		",", ";", ":":
			return 0.10
		" ", "\n", "\t", "-", "—":
			return 0.023
		"ь":
			return 0.009
		"ъ":
			return 0.018
	return 0.0

func _render_letter(samples: PackedFloat32Array, start: int, length: int, letter: String,
		formants: Vector3, base_pitch: float, pitch: float, rng: RandomNumberGenerator) -> void:
	var table := _get_wave_table(formants, base_pitch)
	var fricative := "sfhvzсфхвзшжщцчx".contains(letter)
	var stop := "bcdgjkpqtxбгдкптцч".contains(letter)
	var unvoiced := "sfhkptqxсфхшщкптцч".contains(letter)
	var noise_band := 0.30 if "шжщч".contains(letter) else 0.42
	var phase := 0.0
	var upper_noise := 0.0
	var lower_noise := 0.0
	for index in range(length):
		var progress := float(index) / length
		var envelope := smoothstep(0.0, 1.0, minf(index / 80.0, (length - index - 1) / 105.0))
		var table_position := phase * TABLE_SIZE
		var sample_index := int(table_position)
		var wave := lerpf(table[sample_index], table[(sample_index + 1) % TABLE_SIZE],
			table_position - sample_index)
		var phoneme := wave * (0.25 + 0.18 * sin(PI * progress))
		var mix := phoneme
		var onset_end := 0.66 if fricative else 0.28
		if (fricative or stop) and progress < onset_end:
			upper_noise = lerpf(upper_noise, rng.randf_range(-1.0, 1.0), noise_band)
			lower_noise = lerpf(lower_noise, upper_noise, 0.10)
			var blend := 1.0 - smoothstep(onset_end * 0.55, onset_end, progress)
			var gain := 0.15 if fricative else 0.18
			var consonant := phoneme * (0.2 if unvoiced else 0.55) + (upper_noise - lower_noise) * gain
			mix = lerpf(phoneme, consonant, blend)
		samples[start + index] = mix * envelope
		phase = fposmod(phase + pitch * (1.03 - 0.06 * progress) / SAMPLE_RATE, 1.0)

func _get_wave_table(formants: Vector3, pitch: float) -> PackedFloat32Array:
	var key := Vector4(formants.x, formants.y, formants.z, pitch)
	if _wave_tables.has(key):
		return _wave_tables[key]
	var table := PackedFloat32Array()
	table.resize(TABLE_SIZE)
	for harmonic in range(1, 20):
		var frequency := pitch * harmonic
		var weight := (0.07 + _resonance(frequency, formants.x, 135.0)
			+ 0.72 * _resonance(frequency, formants.y, 240.0)
			+ 0.35 * _resonance(frequency, formants.z, 370.0)) / sqrt(float(harmonic))
		for index in range(TABLE_SIZE):
			table[index] += sin(TAU * harmonic * index / TABLE_SIZE) * weight
	var peak := 0.001
	for sample in table:
		peak = maxf(peak, absf(sample))
	for index in range(TABLE_SIZE):
		table[index] /= peak
	_wave_tables[key] = table
	return table

func _resonance(frequency: float, center: float, bandwidth: float) -> float:
	var distance := (frequency - center) / bandwidth
	return exp(-distance * distance)

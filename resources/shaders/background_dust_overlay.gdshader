shader_type canvas_item;
render_mode unshaded;

uniform float animation_time = 0.0;

float dust_hash(vec2 cell) {
	return fract(sin(dot(cell, vec2(127.1, 311.7))) * 43758.5453);
}

float dust_noise(vec2 position) {
	vec2 cell = floor(position);
	vec2 offset = fract(position);
	vec2 weight = offset * offset * (3.0 - 2.0 * offset);
	float top = mix(dust_hash(cell), dust_hash(cell + vec2(1.0, 0.0)), weight.x);
	float bottom = mix(dust_hash(cell + vec2(0.0, 1.0)),
		dust_hash(cell + vec2(1.0)), weight.x);
	return mix(top, bottom, weight.y);
}

void fragment() {
	vec2 pixel = floor(FRAGCOORD.xy / 4.0) * 4.0 * SCREEN_PIXEL_SIZE;
	vec2 drift = animation_time * vec2(0.035, -0.018);
	vec2 position = pixel * vec2(5.0, 3.0) - drift;
	float clouds = dust_noise(position) * 0.75 + dust_noise(position * 3.1) * 0.25;
	float tint = dust_noise(position * 0.8 + vec2(7.0, 3.0));
	vec3 blue = vec3(0.045, 0.075, 0.11);
	vec3 violet = vec3(0.095, 0.06, 0.13);
	vec3 rose = vec3(0.13, 0.07, 0.085);
	vec3 color = mix(blue, violet, smoothstep(0.20, 0.58, tint));
	color = mix(color, rose, smoothstep(0.52, 0.84, tint));
	float shade = floor(clouds * 6.0) / 6.0;
	float opacity = 0.5 * mix(0.73, 0.87, clouds);
	COLOR = vec4(color * mix(0.6, 1.2, shade), opacity);
}

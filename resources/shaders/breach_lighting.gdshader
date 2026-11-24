shader_type canvas_item;

uniform sampler2D light_map : filter_linear, repeat_disable;
uniform sampler2D lamp_map : filter_linear, repeat_disable;
uniform vec2 world_to_floor_x;
uniform vec2 world_to_floor_y;
uniform vec2 world_to_floor_offset;
uniform vec2 light_map_origin;
uniform vec2 light_map_size = vec2(1.0);
uniform vec2 lamp_map_origin;
uniform vec2 lamp_map_size = vec2(1.0);
uniform vec3 exposed_color;
uniform vec3 ambient_color;
uniform float blocks_per_tile;
uniform float brightness_steps;

varying vec2 light_grid_position;

void vertex() {
	vec2 world = (MODEL_MATRIX * vec4(VERTEX, 0.0, 1.0)).xy;
	vec2 floor_position = vec2(dot(world_to_floor_x, world), dot(world_to_floor_y, world));
	light_grid_position = floor_position + world_to_floor_offset;
}

void fragment() {
	vec3 tile_color = COLOR.rgb;
	COLOR.rgb = tile_color * ambient_color;
	vec2 block_center = (floor(light_grid_position * blocks_per_tile) + vec2(0.5)) / blocks_per_tile;
	vec2 light_map_uv = (block_center - light_map_origin) / light_map_size;
	if (all(greaterThanEqual(light_map_uv, vec2(0.0))) && all(lessThan(light_map_uv, vec2(1.0)))) {
		float exposure = texture(light_map, light_map_uv).r;
		exposure = floor(exposure * brightness_steps + 0.5) / brightness_steps;
		COLOR.rgb = mix(COLOR.rgb, tile_color * exposed_color, exposure);
	}
	vec2 lamp_uv = (block_center - lamp_map_origin) / lamp_map_size;
	if (all(greaterThanEqual(lamp_uv, vec2(0.0))) && all(lessThan(lamp_uv, vec2(1.0)))) {
		vec4 lamp = texture(lamp_map, lamp_uv);
		if (lamp.a > 0.0) {
			float strength = floor(lamp.a * brightness_steps + 0.5) / brightness_steps;
			vec3 lit = mix(ambient_color, lamp.rgb / lamp.a, strength);
			COLOR.rgb = max(COLOR.rgb, tile_color * lit);
		}
	}
}

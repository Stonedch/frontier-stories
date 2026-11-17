shader_type canvas_item;

uniform vec4 outline_color : source_color = vec4(0.94, 0.93, 0.86, 0.85);
uniform int outline_width : hint_range(1, 4) = 1;
varying vec4 sprite_modulate;

void vertex() {
	sprite_modulate = COLOR;
	// Include space outside the original texture, including at its outermost pixels.
	VERTEX += (UV * 2.0 - 1.0) * float(outline_width);
}

float inside_texture(vec2 uv) {
	if (any(lessThan(uv, vec2(0.0))) || any(greaterThanEqual(uv, vec2(1.0)))) {
		return 0.0;
	}
	return 1.0;
}

void fragment() {
	vec2 size = vec2(1.0) / TEXTURE_PIXEL_SIZE;
	vec2 uv = (UV * (size + 2.0 * float(outline_width)) - float(outline_width)) / size;
	vec4 pixel = texture(TEXTURE, uv) * inside_texture(uv);
	float neighbor_alpha = 0.0;
	for (int y = -4; y <= 4; y++) {
		for (int x = -4; x <= 4; x++) {
			if (abs(x) <= outline_width && abs(y) <= outline_width) {
				vec2 neighbor_uv = uv + vec2(float(x), float(y)) * TEXTURE_PIXEL_SIZE;
				neighbor_alpha = max(neighbor_alpha,
					texture(TEXTURE, neighbor_uv).a * inside_texture(neighbor_uv));
			}
		}
	}
	float border_alpha = neighbor_alpha * outline_color.a * (1.0 - pixel.a);
	float alpha = pixel.a + border_alpha;
	vec3 rgb = alpha > 0.0 ? (pixel.rgb * pixel.a + outline_color.rgb * border_alpha) / alpha : vec3(0.0);
	COLOR = vec4(rgb, alpha) * sprite_modulate;
}

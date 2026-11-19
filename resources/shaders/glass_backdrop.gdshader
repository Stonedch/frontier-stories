shader_type canvas_item;
render_mode unshaded;

uniform sampler2D space_background : hint_screen_texture, filter_linear, repeat_disable;

void fragment() {
	vec2 sample_step = SCREEN_PIXEL_SIZE * 1.6;
	vec2 horizontal = vec2(sample_step.x, 0.0);
	vec2 vertical = vec2(0.0, sample_step.y);
	vec3 blurred = texture(space_background, SCREEN_UV).rgb * 0.36;
	blurred += (texture(space_background, SCREEN_UV + horizontal).rgb
		+ texture(space_background, SCREEN_UV - horizontal).rgb
		+ texture(space_background, SCREEN_UV + vertical).rgb
		+ texture(space_background, SCREEN_UV - vertical).rgb) * 0.12;
	blurred += (texture(space_background, SCREEN_UV + horizontal + vertical).rgb
		+ texture(space_background, SCREEN_UV + horizontal - vertical).rgb
		+ texture(space_background, SCREEN_UV - horizontal + vertical).rgb
		+ texture(space_background, SCREEN_UV - horizontal - vertical).rgb) * 0.04;
	COLOR = vec4(blurred, 1.0);
}

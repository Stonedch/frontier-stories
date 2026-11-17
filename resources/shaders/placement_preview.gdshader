shader_type canvas_item;
render_mode unshaded;

uniform vec4 preview_color : source_color = vec4(0.25, 1.0, 0.35, 0.65);

void fragment() {
	vec4 pixel = texture(TEXTURE, UV);
	COLOR = vec4(mix(pixel.rgb, preview_color.rgb, 0.7), pixel.a * preview_color.a);
}

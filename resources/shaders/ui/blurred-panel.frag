#ifdef GL_ES
precision mediump float;
#endif

uniform sampler2D u_texture;
uniform vec2 u_step;
uniform vec2 u_panelBounds;
varying vec2 v_uv;

void main() {
    if (v_uv.x < u_panelBounds.x || v_uv.x > u_panelBounds.y) {
        gl_FragColor = texture2D(u_texture, v_uv);
        return;
    }

    vec3 blurred = vec3(0.0);
    for (int y = -2; y <= 2; y++) {
        for (int x = -2; x <= 2; x++) {
            vec2 offset = vec2(float(x), float(y));
            float weight = (3.0 - abs(offset.x)) * (3.0 - abs(offset.y));
            blurred += texture2D(u_texture, v_uv + offset * u_step).rgb * weight;
        }
    }
    vec3 tint = vec3(0.025, 0.035, 0.065);
    gl_FragColor = vec4(mix(blurred / 81.0, tint, 0.38), 1.0);
}

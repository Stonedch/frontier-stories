#ifdef GL_ES
precision highp float;
#endif

varying vec2 v_uv;
uniform sampler2D u_image;
uniform sampler2D u_glow;
uniform int u_pass;
uniform vec2 u_step;
uniform float u_threshold;
uniform float u_intensity;
uniform vec3 u_vignette;
uniform vec4 u_grade;
uniform vec3 u_grain;

vec3 grade(vec3 color) {
    float luma = dot(color, vec3(0.2126, 0.7152, 0.0722));
    color = mix(vec3(luma), color, u_grade.y);
    // Keep black at zero and preserve saturated highlights.
    color *= 1.0 + (u_grade.x - 1.0) * (2.0 * luma - 1.0);
    float shadows = 1.0 - smoothstep(0.0, 0.55, luma);
    float warmth = 0.25 * u_grade.z - shadows * u_grade.w;
    return color * vec3(1.0 + warmth, 1.0, 1.0 - warmth);
}

float grain(vec2 pixel) {
    vec3 p = fract(vec3(floor(pixel / u_grain.y), u_grain.z) * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z) * 2.0 - 1.0;
}

vec3 highlight(vec2 uv) {
    vec3 color = texture2D(u_image, uv).rgb;
    float peak = max(color.r, max(color.g, color.b));
    return color * smoothstep(u_threshold, u_threshold + 0.2, peak);
}

void main() {
    vec3 color;
    if (u_pass == 0) {
        // Threshold each pixel before downsampling so tiny highlights survive.
        vec2 other = vec2(u_step.x, -u_step.y);
        color = 0.25 * (highlight(v_uv + u_step) + highlight(v_uv - u_step)
                      + highlight(v_uv + other) + highlight(v_uv - other));
    } else if (u_pass == 1) {
        color = texture2D(u_image, v_uv).rgb * 0.227027;
        color += 0.316216 * (texture2D(u_image, v_uv + 1.384615 * u_step).rgb
                           + texture2D(u_image, v_uv - 1.384615 * u_step).rgb);
        color += 0.070270 * (texture2D(u_image, v_uv + 3.230769 * u_step).rgb
                           + texture2D(u_image, v_uv - 3.230769 * u_step).rgb);
    } else {
        color = texture2D(u_image, v_uv).rgb;
        if (u_intensity > 0.0) color += texture2D(u_glow, v_uv).rgb * u_intensity;
        color = grade(color);
        float radius = length(v_uv - 0.5) * 1.414214;
        color *= 1.0 - u_vignette.z * smoothstep(u_vignette.x, u_vignette.y, radius);
        if (u_grain.x > 0.0) color += vec3(grain(gl_FragCoord.xy) * u_grain.x);
    }
    gl_FragColor = vec4(color, 1.0);
}

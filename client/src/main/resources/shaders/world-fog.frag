#ifdef GL_ES
precision highp float;
#endif

varying vec2 v_uv;
uniform vec2 u_center;
uniform vec2 u_size;
uniform float u_limit;
uniform float u_depth;
uniform float u_time;

float hash(vec2 p) {
    vec3 q = fract(p.xyx * vec3(0.1031, 0.1030, 0.0973));
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float mist(vec2 p) {
    vec2 cell = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(cell), hash(cell + vec2(1.0, 0.0)), f.x),
               mix(hash(cell + vec2(0.0, 1.0)), hash(cell + 1.0), f.x), f.y);
}

void main() {
    vec2 p = (floor((u_center + (v_uv - 0.5) * u_size) / 4.0) + 0.5) * 4.0;
    vec2 d = abs(p) - u_limit;
    float edge = max(d.x, d.y);
    if (edge < -u_depth) discard;

    vec2 drift = u_time * vec2(0.055, -0.035);
    float cloud = mist(p / 72.0 + drift);
    float detail = mist(p / 19.0 - drift * 1.7);
    float wave = sin((p.x + p.y) * 0.033 + u_time * 0.42 + cloud * 3.0);
    float offset = 0.22 * wave + 0.42 * (cloud - 0.5) + 0.18 * (detail - 0.5);
    float depth = edge / u_depth + offset;
    float density = smoothstep(-0.45, 0.54, depth);
    float opacity = floor(density * 8.0 + 0.5) / 8.0;
    float light = floor((0.7 * cloud + 0.3 * detail) * 6.0) / 6.0;
    vec3 color = mix(vec3(0.025, 0.022, 0.032), vec3(0.22, 0.205, 0.235), light);
    color *= 1.0 - 0.74 * smoothstep(0.0, 1.6, depth);
    gl_FragColor = vec4(color, opacity);
}

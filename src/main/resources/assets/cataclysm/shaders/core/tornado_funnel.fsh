#version 330 core

uniform vec4 ColorModulator;
uniform float IsWaterspout;

in vec2 texCoord0;
in vec4 vertexColor;
in float heightFactor;

out vec4 fragColor;

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = fract(sin(dot(i, vec2(127.1, 311.7))) * 43758.5453);
    float b = fract(sin(dot(i + vec2(1.0, 0.0), vec2(127.1, 311.7))) * 43758.5453);
    float c = fract(sin(dot(i + vec2(0.0, 1.0), vec2(127.1, 311.7))) * 43758.5453);
    float d = fract(sin(dot(i + vec2(1.0, 1.0), vec2(127.1, 311.7))) * 43758.5453);
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

void main() {
    float fbm = 0.55 * noise(texCoord0 * 8.0) + 0.30 * noise(texCoord0 * 16.0) + 0.15 * noise(texCoord0 * 32.0);
    vec3 landColor = mix(vec3(0.26, 0.24, 0.22), vec3(0.45, 0.49, 0.50), heightFactor);
    vec3 waterColor = mix(vec3(0.48, 0.65, 0.72), vec3(0.76, 0.86, 0.90), heightFactor);
    vec3 baseCol = mix(landColor, waterColor, IsWaterspout);
    float alpha = clamp((0.38 + fbm * 0.52) * vertexColor.a, 0.0, 0.92);
    fragColor = vec4(baseCol * (0.75 + fbm * 0.45), alpha) * ColorModulator;
}

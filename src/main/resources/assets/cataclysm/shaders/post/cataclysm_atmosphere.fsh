#version 330 core

uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
uniform float Time;
uniform float StormDarkness;
uniform float AshDensity;
uniform float FrostAmount;
uniform float HeatHaze;
uniform float ShockwaveRadius;
uniform vec2 ShockwaveCenter;
uniform vec3 SkyTint;

in vec2 texCoord;
out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

void main() {
    vec2 uv = texCoord;

    // 1. Expanding supersonic shockwave radial UV refraction
    if (ShockwaveRadius > 0.0) {
        vec2 delta = uv - ShockwaveCenter;
        float dist = length(delta);
        float ring = exp(-pow((dist - ShockwaveRadius) * 26.0, 2.0));
        uv += normalize(delta + vec2(1e-5)) * ring * 0.018;
    }

    // 2. Convective heat shimmer (wildfire / volcano)
    if (HeatHaze > 0.0) {
        float wave = sin(uv.y * 95.0 + Time * 9.0) * cos(uv.x * 40.0 + Time * 5.0);
        uv.x += wave * 0.0022 * HeatHaze;
    }

    vec3 color = texture(DiffuseSampler, clamp(uv, 0.001, 0.999)).rgb;

    // 3. Bruised storm / wildfire / ash sky color grading
    color = mix(color, color * SkyTint, clamp(StormDarkness * 0.55 + AshDensity * 0.35, 0.0, 0.8));

    // 4. Cinematic film grain in extreme darkness
    float grain = (hash21(uv * OutSize + Time) - 0.5) * 0.025 * (StormDarkness + AshDensity);
    color += vec3(grain);

    // 5. Blizzard frost / hypothermia edge vignette
    float edge = smoothstep(0.32, 0.85, length(texCoord - vec2(0.5)));
    if (FrostAmount > 0.0) {
        color = mix(color, vec3(0.84, 0.92, 1.0), edge * FrostAmount * 0.72);
    }

    // 6. Subtle ACES filmic tone mapping clamp
    color = (color * (2.51 * color + 0.03)) / (color * (2.43 * color + 0.59) + 0.14);
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}

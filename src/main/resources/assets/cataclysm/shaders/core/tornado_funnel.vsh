#version 330 core

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float Time;
uniform float Intensity;

out vec2 texCoord0;
out vec4 vertexColor;
out float heightFactor;

void main() {
    vec3 pos = Position;
    heightFactor = clamp(pos.y / 96.0, 0.0, 1.0);

    // Helical vortex wobble & wind shear lean
    float swayX = sin(Time * 2.4 + heightFactor * 5.0) * (1.8 + 3.2 * Intensity) * heightFactor;
    float swayZ = cos(Time * 1.9 + heightFactor * 4.5) * (1.6 + 2.8 * Intensity) * heightFactor;
    pos.x += swayX;
    pos.z += swayZ;

    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);
    texCoord0 = UV0 + vec2(Time * (1.2 + Intensity * 1.8), -Time * 0.25);
    vertexColor = Color;
}

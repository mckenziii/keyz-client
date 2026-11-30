#version 150

layout(std140) uniform MotionBlurData {
    vec4 params0; // x=width, y=height, z=blendFactor, w=tickDelta
    vec4 params1;
};

out vec2 texCoord;
out float blendFactor;

void main() {
    vec2 positions[6] = vec2[](
    vec2(-1.0, -1.0),
    vec2(1.0, -1.0),
    vec2(1.0, 1.0),
    vec2(-1.0, -1.0),
    vec2(1.0, 1.0),
    vec2(-1.0, 1.0)
    );

    vec2 uv[6] = vec2[](
    vec2(0.0, 0.0),
    vec2(1.0, 0.0),
    vec2(1.0, 1.0),
    vec2(0.0, 0.0),
    vec2(1.0, 1.0),
    vec2(0.0, 1.0)
    );

    gl_Position = vec4(positions[gl_VertexID], 0.0, 1.0);
    texCoord = uv[gl_VertexID];
    blendFactor = clamp(params0.z, 0.0, 0.98);
}

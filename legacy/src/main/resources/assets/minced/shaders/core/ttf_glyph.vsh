#version 150

layout(std140) uniform FontData {
    vec4 screenData;
    vec4 atlasData;
    ivec4 charCount;
    vec4 chars[1024];
};

out vec2 texCoord;
out vec4 fragColor;

void main() {
    int charIndex = gl_VertexID / 6;
    int vertexIndex = gl_VertexID % 6;

    vec4 posSize = chars[charIndex * 4];
    vec4 uvCoords = chars[charIndex * 4 + 1];
    vec4 color = chars[charIndex * 4 + 2];

    vec2 positions[6] = vec2[](
        vec2(0.0, 0.0),
        vec2(1.0, 0.0),
        vec2(1.0, 1.0),
        vec2(0.0, 0.0),
        vec2(1.0, 1.0),
        vec2(0.0, 1.0)
    );

    vec2 pos = positions[vertexIndex];
    vec2 screenPos = posSize.xy + pos * posSize.zw;

    vec2 ndcPos = (screenPos / screenData.xy) * 2.0 - 1.0;
    ndcPos.y = -ndcPos.y;

    gl_Position = vec4(ndcPos, 0.0, 1.0);

    texCoord = vec2(
        mix(uvCoords.x, uvCoords.z, pos.x),
        mix(uvCoords.y, uvCoords.w, pos.y)
    );

    fragColor = color;
}

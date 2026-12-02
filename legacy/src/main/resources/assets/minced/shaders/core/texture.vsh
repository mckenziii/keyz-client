#version 150

layout(std140) uniform TextureData {
    vec2 screenSize;      // screen width, height
    float smoothness;     // texture smoothness
    float guiScale;       // GUI scale
    vec4 rect;            // x, y, width, height
    vec4 uvCoords;        // u0, v0, u1, v1
    vec4 radii;           // corner radii
    vec4 rotationData;    // rotation angle in radians
    vec4 colors[4];       // corner colors
};

out vec2 fragCoord;
out vec2 pixelCoord;
out vec2 texCoord;
out vec2 rectSize;
out vec4 cornerRadii;
out vec4 fragColors[4];
out float fragSmoothness;

void main() {
    int vertexIndex = gl_VertexID % 6;

    vec2 positions[6] = vec2[](
        vec2(0.0, 0.0),
        vec2(1.0, 0.0),
        vec2(1.0, 1.0),
        vec2(0.0, 0.0),
        vec2(1.0, 1.0),
        vec2(0.0, 1.0)
    );

    vec2 pos = positions[vertexIndex];

    float rotation = rotationData.x;
    vec2 center = rect.xy + rect.zw * 0.5;
    vec2 localPos = (pos - 0.5) * rect.zw;

    float cosR = cos(rotation);
    float sinR = sin(rotation);
    vec2 rotatedPos = vec2(
        localPos.x * cosR - localPos.y * sinR,
        localPos.x * sinR + localPos.y * cosR
    );

    vec2 screenPos = center + rotatedPos;
    vec2 ndcPos = (screenPos / screenSize) * 2.0 - 1.0;
    ndcPos.y = -ndcPos.y;

    gl_Position = vec4(ndcPos, 0.0, 1.0);

    fragCoord = pos;
    pixelCoord = pos * rect.zw;
    rectSize = rect.zw;
    cornerRadii = radii;
    fragSmoothness = smoothness;

    texCoord = vec2(
        mix(uvCoords.x, uvCoords.z, pos.x),
        mix(uvCoords.y, uvCoords.w, pos.y)
    );

    for (int i = 0; i < 4; i++) {
        fragColors[i] = colors[i];
    }
}
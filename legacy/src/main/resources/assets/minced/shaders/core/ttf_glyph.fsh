#version 150

in vec2 texCoord;
in vec4 fragColor;

out vec4 finalColor;

uniform sampler2D Sampler0;

void main() {
    vec4 texel = texture(Sampler0, texCoord);
    vec4 color = texel * fragColor;

    if (color.a < 0.004) {
        discard;
    }

    finalColor = color;
}

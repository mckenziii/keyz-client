#version 150

in vec2 texCoord;
in float blendFactor;

out vec4 fragColor;

uniform sampler2D CurrentSampler;
uniform sampler2D PrevSampler;

void main() {
    vec4 currentColor = texture(CurrentSampler, texCoord);
    vec4 previousColor = texture(PrevSampler, texCoord);

    float blend = clamp(blendFactor, 0.0, 0.98);
    vec3 color = mix(currentColor.rgb, previousColor.rgb, blend);

    fragColor = vec4(color, currentColor.a);
}

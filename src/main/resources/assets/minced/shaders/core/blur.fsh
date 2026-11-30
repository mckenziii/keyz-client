#version 150

in vec2 fragCoord;
in vec2 pixelCoord;
in vec2 texCoord;
in vec2 rectSize;
in vec4 cornerRadii;
in float guiScale;
in float blurRadius;
in vec2 texelSize;
in vec4 tintColor;
in vec2 resolution;

out vec4 fragColor;

uniform sampler2D Sampler0;

float cornerRadiusAt(vec2 p, vec4 r) {
    if (p.x >= 0.0) {
        return (p.y >= 0.0) ? r.z : r.y;
    }
    return (p.y >= 0.0) ? r.w : r.x;
}

float roundedBoxSDF(vec2 p, vec2 b, vec4 r) {
    float cr = cornerRadiusAt(p, r);
    vec2 q = abs(p) - b + vec2(cr);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - cr;
}

vec4 gaussianBlur(vec2 uv, float radius) {
    vec4 col = vec4(0.0);
    float total = 0.0;

    float sigma = max(radius * 0.5, 0.1);
    float twoSigma2 = 2.0 * sigma * sigma;

    int samples = int(ceil(radius));
    samples = clamp(samples, 1, 10);

    for (int x = -samples; x <= samples; x++) {
        for (int y = -samples; y <= samples; y++) {
            float d = float(x * x + y * y);
            float weight = exp(-d / twoSigma2);

            vec2 offset = vec2(float(x), float(y)) * texelSize;
            vec2 sampleUV = uv + offset;

            sampleUV = clamp(sampleUV, vec2(0.001), vec2(0.999));

            col += texture(Sampler0, sampleUV) * weight;
            total += weight;
        }
    }

    return col / total;
}

float sdfAlpha(vec2 p, vec2 halfSize, vec4 radii) {
    float dist = roundedBoxSDF(p, halfSize, radii);
    float aa = max(fwidth(dist), 1.0 / guiScale);
    return 1.0 - smoothstep(-aa, aa, dist);
}

void main() {
    vec2 halfSize = rectSize * 0.5;
    vec2 center = pixelCoord - halfSize;

    float maxRadius = min(halfSize.x, halfSize.y);
    vec4 radii = clamp(cornerRadii, vec4(0.0), vec4(maxRadius));

    vec4 r = vec4(radii.x, radii.y, radii.z, radii.w);

    vec2 dx = dFdx(center) * 0.25;
    vec2 dy = dFdy(center) * 0.25;

    float alpha = 0.0;
    alpha += sdfAlpha(center + dx + dy, halfSize, r);
    alpha += sdfAlpha(center - dx + dy, halfSize, r);
    alpha += sdfAlpha(center + dx - dy, halfSize, r);
    alpha += sdfAlpha(center - dx - dy, halfSize, r);
    alpha *= 0.25;

    if (alpha < 0.01) {
        discard;
    }

    vec4 blurred = gaussianBlur(texCoord, blurRadius);
    vec3 finalColor = mix(blurred.rgb, tintColor.rgb, tintColor.a);

    fragColor = vec4(finalColor, alpha);
}

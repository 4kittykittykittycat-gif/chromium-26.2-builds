#version 330

// Bokeh depth of field: sharp at the focus distance, blurred elsewhere, with bright points opening into
// soft discs. Disc gather along a golden-angle spiral; each tap's own blur size keeps in-focus things from
// smearing over the background.
// ColorModulator: x = focus distance (blocks), y = max blur radius (pixels), z = strength (0..1), w = depth is 0..1
// ModelOffset:    x = bokeh highlight boost
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;   // inverse projection
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

in vec2 texCoord;
out vec4 fragColor;

const int TAPS = 72;
const float GOLDEN = 2.39996323;

vec3 viewPos(vec2 uv, float d) {
    float z = ColorModulator.w > 0.5 ? d : d * 2.0 - 1.0;
    vec4 p = ModelViewMat * vec4(uv * 2.0 - 1.0, z, 1.0);
    return p.xyz / p.w;
}

/** Blur radius in pixels at this point. */
float coc(vec2 uv) {
    float d = texture(DepthSampler, uv).r;
    float dist = d <= 0.0 ? 1e4 : length(viewPos(uv, d));
    if (dist < 0.9) return 0.0; // your hand and held item stay sharp
    float focus = ColorModulator.x;
    float c = abs(dist - focus) / (focus * 0.55 + 1.2);
    return clamp(c, 0.0, 1.0) * ColorModulator.y;
}

void main() {
    vec4 src = texture(InSampler, texCoord);
    float centre = coc(texCoord);
    if (centre < 0.6 || ColorModulator.z <= 0.0) {
        fragColor = vec4(src.rgb, 1.0);
        return;
    }
    vec2 px = 1.0 / vec2(textureSize(InSampler, 0));
    vec3 sum = vec3(0.0);
    float total = 0.0;
    for (int i = 0; i < TAPS; i++) {
        float r = sqrt((float(i) + 0.5) / float(TAPS)) * centre;
        float a = float(i) * GOLDEN;
        vec2 uv = texCoord + vec2(cos(a), sin(a)) * r * px;
        vec3 s = texture(InSampler, uv).rgb;
        float sc = coc(uv);
        // A sharp sample only contributes if it is right next to us.
        float w = smoothstep(r - 2.0, r, sc + 1.0);
        // Bright points dominate their disc: that's what makes bokeh balls.
        float lum = dot(s, vec3(0.299, 0.587, 0.114));
        w *= 1.0 + ModelOffset.x * pow(max(lum - 0.45, 0.0) * 2.2, 2.0);
        sum += s * w;
        total += w;
    }
    vec3 blurred = total > 0.0 ? sum / total : src.rgb;
    fragColor = vec4(mix(src.rgb, blurred, ColorModulator.z), 1.0);
}

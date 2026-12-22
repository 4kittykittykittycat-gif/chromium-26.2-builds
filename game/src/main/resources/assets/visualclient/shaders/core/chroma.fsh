#version 330

// Chroma: the world is grey except within a radius of the camera, whose edge wobbles organically.
// ColorModulator: x = radius (blocks), y = edge softness, z = how grey the outside is (0..1), w = depth is 0..1
// ModelOffset:    x = time (seconds)
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;   // inverse projection
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;     // inverse view rotation
};

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

in vec2 texCoord;
out vec4 fragColor;

vec3 viewPos(vec2 uv, float d) {
    float z = ColorModulator.w > 0.5 ? d : d * 2.0 - 1.0;
    vec4 p = ModelViewMat * vec4(uv * 2.0 - 1.0, z, 1.0);
    return p.xyz / p.w;
}

float hash(vec3 p) {
    p = fract(p * 0.3183099 + 0.1);
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float noise(vec3 x) {
    vec3 i = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i + vec3(0, 0, 0)), hash(i + vec3(1, 0, 0)), f.x),
                   mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x),
                   mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

void main() {
    vec4 src = texture(InSampler, texCoord);
    float d = texture(DepthSampler, texCoord).r;
    bool sky = d <= 0.0;
    vec3 vp = viewPos(texCoord, sky ? 1e-5 : d);
    float dist = sky ? 1e6 : length(vp);
    vec3 dir = normalize((TextureMat * vec4(vp, 0.0)).xyz);

    // Organic edge: the colour front ripples a little and drifts.
    float wobble = (noise(dir * 4.0 + vec3(ModelOffset.x * 0.15)) * 2.0 - 1.0) * 0.6
                 + (noise(dir * 11.0 - vec3(ModelOffset.x * 0.3)) * 2.0 - 1.0) * 0.25;
    float radius = ColorModulator.x + wobble * ColorModulator.y;
    float colour = 1.0 - smoothstep(radius - ColorModulator.y, radius, dist);

    float lum = dot(src.rgb, vec3(0.299, 0.587, 0.114));
    // A soft, cool grey (slightly lavender), like an old photo of the same place.
    vec3 grey = vec3(lum) * vec3(0.97, 0.96, 1.06);
    vec3 outColor = mix(src.rgb, grey, ColorModulator.z * (1.0 - colour));
    fragColor = vec4(outColor, 1.0);
}

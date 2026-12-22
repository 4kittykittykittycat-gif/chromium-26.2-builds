#version 330

// Cyberspace: a holographic grid dome over the sky, then the world turns black and is redrawn as glowing
// wireframe along every block edge, while streaks of light shoot across the sky.
// ColorModulator: x = world transition (0..1), y = time (s), z = dome grid (0..1), w = depth is 0..1
// ModelOffset:    camera position (wrapped) so block edges line up with the world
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

const vec3 LINE = vec3(0.86, 0.84, 1.0);

vec3 viewPos(vec2 uv, float d) {
    float z = ColorModulator.w > 0.5 ? d : d * 2.0 - 1.0;
    vec4 p = ModelViewMat * vec4(uv * 2.0 - 1.0, z, 1.0);
    return p.xyz / p.w;
}

float hash1(float n) {
    return fract(sin(n * 127.1) * 43758.5453);
}

/** Streaks of light crossing the sky, in (azimuth, elevation) space. */
vec3 streaks(vec2 p, float t) {
    vec3 acc = vec3(0.0);
    for (int i = 0; i < 16; i++) {
        float fi = float(i);
        float period = 2.6 + hash1(fi + 1.3) * 3.5;
        float phase = fract(t / period + hash1(fi + 7.7));
        // Mostly sideways, some steep, like data streams.
        float steep = step(0.72, hash1(fi + 3.1));
        float ang = mix(mix(-0.35, 0.35, hash1(fi + 5.9)), mix(1.2, 1.9, hash1(fi + 2.2)), steep) + (hash1(fi + 9.4) > 0.5 ? 3.14159 : 0.0);
        vec2 dir = vec2(cos(ang), sin(ang));
        vec2 start = vec2(hash1(fi + 11.0) * 6.2832 - 3.1416, mix(0.04, 1.05, hash1(fi + 13.0)));
        float travel = 1.9;
        vec2 head = start + dir * travel * phase;
        float len = 0.28 + 0.2 * hash1(fi + 17.0);
        vec2 tail = head - dir * len;
        vec2 q = p;
        // Wrap azimuth so streaks near the seam still draw.
        q.x += 6.2832 * floor((head.x - q.x) / 6.2832 + 0.5);
        vec2 ab = head - tail;
        float s = clamp(dot(q - tail, ab) / dot(ab, ab), 0.0, 1.0);
        float dist = length(q - (tail + ab * s));
        float width = 0.0016 + 0.0024 * s;
        float fade = sin(3.14159 * phase);
        float body = exp(-dist * dist / (width * width)) * s * s;
        float h = length(q - head);
        float glow = exp(-h * h / 0.00004) * 1.6 + exp(-h * h / 0.0009) * 0.25;
        acc += LINE * (body * 0.9 + glow) * fade;
    }
    return acc;
}

void main() {
    vec4 src = texture(InSampler, texCoord);
    float d = texture(DepthSampler, texCoord).r;
    bool sky = d <= 0.0;
    vec3 vp = viewPos(texCoord, sky ? 1e-5 : d);
    vec3 wdir = normalize((TextureMat * vec4(vp, 0.0)).xyz);
    float world = ColorModulator.x;
    vec3 outColor;

    if (sky) {
        // Sky fades to a deep violet-black with the original sky faintly showing through.
        vec3 dark = vec3(0.016, 0.012, 0.04) + src.rgb * 0.1;
        outColor = mix(src.rgb, dark, world);
        float el = asin(clamp(wdir.y, -1.0, 1.0));
        float az = atan(wdir.z, wdir.x);
        // Holographic dome: latitude and longitude lines every 12 degrees.
        float step12 = radians(12.0);
        float le = abs(fract(el / step12 + 0.5) - 0.5) * step12;
        float la = abs(fract(az / step12 + 0.5) - 0.5) * step12 * cos(el);
        float lw = max(fwidth(el), fwidth(az) * cos(el)) * 1.1 + 0.0004;
        float grid = max(1.0 - smoothstep(0.0, lw, le), 1.0 - smoothstep(0.0, lw, la));
        outColor += LINE * grid * mix(0.45, 0.22, world) * ColorModulator.z;
        outColor += streaks(vec2(az, el), ColorModulator.y) * world;
        // Faint stars in the void.
        float star = step(0.9985, fract(sin(dot(floor(wdir * 600.0), vec3(12.9898, 78.233, 37.719))) * 43758.5453));
        outColor += vec3(star) * 0.5 * world;
    } else {
        vec3 wp = (TextureMat * vec4(vp, 0.0)).xyz + ModelOffset;
        vec3 f = abs(fract(wp - 0.5) - 0.5); // distance to the nearest block boundary on each axis
        float mn = min(f.x, min(f.y, f.z));
        float mx = max(f.x, max(f.y, f.z));
        float mid = f.x + f.y + f.z - mn - mx;
        // How much world one pixel covers; where lines get denser than pixels, fade them out instead of shimmering.
        float footprint = length(fwidth(wp));
        float w = min(fwidth(mid), 0.05) * 1.2 + 0.006;
        float edge = 1.0 - smoothstep(0.0, w, mid);
        float corner = 1.0 - smoothstep(0.0, w * 2.5, mx);
        float dist = length(vp);
        float fade = 1.0 - smoothstep(24.0, 80.0, dist);
        float clarity = 1.0 - smoothstep(0.06, 0.22, footprint);
        // Silhouettes from depth jumps, so mobs and players get a glowing outline of their own.
        vec2 px = 1.0 / vec2(textureSize(DepthSampler, 0));
        float sil = 0.0;
        for (int i = 0; i < 4; i++) {
            vec2 o = vec2(i == 0 ? px.x : i == 1 ? -px.x : 0.0, i == 2 ? px.y : i == 3 ? -px.y : 0.0) * 1.5;
            float dn = texture(DepthSampler, texCoord + o).r;
            float ln = dn <= 0.0 ? 1e4 : length(viewPos(texCoord + o, dn));
            sil = max(sil, smoothstep(0.08, 0.2, (ln - dist) / dist));
        }
        vec3 dark = vec3(0.012, 0.01, 0.028) + src.rgb * 0.05;
        vec3 lines = LINE * ((edge * 0.8 + corner * 0.7) * clarity * (0.35 + 0.65 * fade) + sil * 0.9 * (0.4 + 0.6 * fade));
        outColor = mix(src.rgb, dark + lines, world);
    }
    fragColor = vec4(outColor, 1.0);
}

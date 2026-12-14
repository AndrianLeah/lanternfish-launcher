precision highp float;
uniform vec2 uRes;
uniform float uTime;
uniform vec3 uC1;
uniform vec3 uC2;
uniform vec3 uC3;
uniform vec2 uFocus;
uniform float uPulse;
uniform float uGain;
float hash(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
float noise(vec2 p) {
  vec2 i = floor(p), f = fract(p); vec2 u = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}
float fbm(vec2 p) { float v = 0.0, a = 0.5; for (int i = 0; i < 4; i++) { v += a * noise(p); p = p * 2.03 + vec2(17.1, 9.2); a *= 0.5; } return v; }
vec3 finish(vec3 c) { return 1.0 - exp(-c * 1.4); }

// One layer of twinkling stars; rad is the star's core radius in pixels.
vec3 starLayer(vec2 p, float scale, float speed, float seed, float rad) {
  p = p * scale + vec2(uTime * speed * 0.35, uTime * speed);
  vec2 id = floor(p); vec2 f = fract(p) - 0.5;
  float h = hash(id + seed);
  vec2 off = vec2(hash(id + seed + 3.1), hash(id + seed + 8.7)) - 0.5;
  float dpx = length(f - off * 0.7) * uRes.y / scale;
  float tw = 0.55 + 0.45 * sin(uTime * (0.8 + h * 2.5) + h * 60.0);
  float on = step(0.72, h);
  float core = exp(-dpx * dpx / (rad * rad));
  float halo = exp(-dpx * dpx / (rad * rad * 40.0)) * 0.14;
  vec3 tint = mix(vec3(1.0), mix(uC1, uC2, step(0.9, h)), 0.6);
  return tint * (core + halo) * tw * on;
}
vec3 stars(vec2 p) {
  return starLayer(p, 9.0, 0.010, 1.0, 1.0) * 0.6 + starLayer(p, 5.0, 0.020, 7.0, 1.4) * 0.85 + starLayer(p, 3.0, 0.035, 13.0, 1.9);
}

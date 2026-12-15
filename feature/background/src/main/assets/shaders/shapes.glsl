// The Material shapes of the app icons, for the backgrounds made of them. uShapes has a row per shape: the distance of its
// edge from the centre in 512 directions, 16 bits in two channels, with the next direction's in the other two.
uniform sampler2D uShapes;
uniform float uFrom;   // the last app's shape, and this one's
uniform float uTo;
uniform float uSince;  // seconds since the app changed
uniform float uCount;  // how many times it has

const float TURN = 6.2831853;
const float SHAPES = 12.0;

// uGain at the lowest intensity is 0.55; these backgrounds are drawn for it.
float strength() { return uGain / 0.55; }

// A spring from 0 to 1 that goes a little past it.
float spring(float x) { return x <= 0.0 ? 0.0 : 1.0 - exp(-5.4 * x) * cos(6.2 * x); }

// A shape's edge in direction a: its distance, and how fast that changes with the direction.
vec2 edge(float shape, float a) {
  float x = fract(a / TURN) * 512.0, i = floor(x);
  vec4 t = texture2D(uShapes, vec2((i + 0.5) / 512.0, (shape + 0.5) / 16.0));
  float r0 = (t.r * 65280.0 + t.g * 255.0) / 65535.0, r1 = (t.b * 65280.0 + t.a * 255.0) / 65535.0;
  return vec2(mix(r0, r1, x - i), (r1 - r0) * 512.0 / TURN);
}

// The edge in q's direction, turned by rot, of shape a that turns into b as t goes to 1: its distance, and how much longer
// the way to it from the centre is than the shortest one.
vec2 toward(vec2 q, float a, float b, float t, float rot) {
  float dir = atan(-q.y, q.x + 1e-6) - rot;
  vec2 e = mix(edge(a, dir), edge(b, dir), clamp(t, 0.0, 1.0));
  float slope = e.y / max(e.x, 0.05);
  return vec2(e.x, sqrt(1.0 + slope * slope));
}

// How far q is outside the shape of the given radius: negative inside.
float outside(vec2 q, float a, float b, float t, float radius, float rot) {
  vec2 e = toward(q, a, b, t, rot);
  return (length(q) - radius * e.x) / e.y;
}

// How far q is outside a line along the shape's edge: what is between the shape a little larger and a little smaller, so
// that both sides are as clean as the shape. Away from the edge itself, outside() is only a guess, with teeth.
float outsideLine(vec2 q, float a, float b, float t, float radius, float halfWidth, float rot) {
  vec2 e = toward(q, a, b, t, rot);
  return (abs(length(q) - radius * e.x) - halfWidth * e.x) / e.y;
}

// 1 inside, 0 outside, with a pixel between them.
float fill(float d) { return clamp(0.5 - d * uRes.y, 0.0, 1.0); }

// The design's pixels, from the top left of a 1280 x 720 screen, as points in shader space.
vec2 at(float x, float y) { return vec2((x - 640.0) / 720.0, (360.0 - y) / 720.0); }

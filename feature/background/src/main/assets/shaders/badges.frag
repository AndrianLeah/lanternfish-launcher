// A few of the app icons' shapes in different sizes, scattered on black, each turning at its own pace.
vec2 gP;

// One badge over what is there: a flat tone, lighter towards the top right.
vec3 badge(vec3 under, vec2 c, float radius, float tone, float pace, float late, float own) {
  float s = uSince - late, t = spring(s / 0.85);
  float pop = 1.0 + 0.07 * sin(clamp(s / 0.5, 0.0, 1.0) * 3.1416);
  c.y += 0.011 * sin(uTime * 0.5 + own);
  vec2 q = gP - c;
  float o = outside(q, mod(own + uFrom, SHAPES), mod(own + uTo, SHAPES), t, radius * pop, (uTime * 0.052 + (uCount + t) * 0.7) * pace);
  float light = clamp(0.5 + dot(q, vec2(0.6, 0.8)) / (2.0 * radius), 0.0, 1.0);
  return mix(under, uC1 * tone * mix(0.5, 1.0, light) * strength(), fill(o));
}

void main() {
  gP = (gl_FragCoord.xy - 0.5 * uRes) / uRes.y;
  vec3 col = badge(vec3(0.0), at(1100.8, 144.0), 0.362, 0.34, 1.0, 0.0, 0.0);
  col = badge(col, at(768.0, 72.0), 0.174, 0.20, -1.5, 0.05, 1.0);
  col = badge(col, at(1260.8, 504.0), 0.246, 0.18, -1.1, 0.09, 2.0);
  col = badge(col, at(896.0, 338.4), 0.107, 0.46, 2.1, 0.12, 3.0);
  col = badge(col, at(601.6, 216.0), 0.058, 0.28, -2.6, 0.16, 5.0);
  col = badge(col, at(128.0, 720.0), 0.217, 0.13, 1.3, 0.10, 7.0);
  gl_FragColor = vec4(col, 1.0);
}

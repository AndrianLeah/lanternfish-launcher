// The app's own shape, huge and folded over itself: crisp edges, with a soft light inside from the top right.
vec3 fold(vec3 under, vec2 p, vec2 c, float radius, float high, float late, float pace, float off) {
  float t = spring((uSince - late) / 0.85);
  float o = outside(p - c, uFrom, uTo, t, radius, (uTime * 0.038 + (uCount + t) * 0.663) * pace + off);
  float l = length(p - c - vec2(0.55, 0.55) * radius) / radius;
  float light = 0.03 + high * exp(-l * l);
  // A thin lighter line along the inside of the edge.
  light = mix(light, light + 0.16, fill(abs(o + 1.0 / 720.0) - 0.8 / 720.0));
  // A little noise, only where there is light: it hides the bands that a dark, slow gradient shows on an OLED.
  light *= 1.0 + (hash(gl_FragCoord.xy + fract(uTime) * 61.0) - 0.5) * 0.10;
  return mix(under, uC1 * light * strength(), fill(o));
}

void main() {
  vec2 p = (gl_FragCoord.xy - 0.5 * uRes) / uRes.y;
  vec3 col = fold(vec3(0.0), p, at(1024.0, 238.0), 0.80, 0.20, 0.0, 0.9, -0.45);
  col = fold(col, p, at(1094.0, 198.0), 0.62, 0.46, 0.06, 1.0, 0.24);
  gl_FragColor = vec4(col, 1.0);
}

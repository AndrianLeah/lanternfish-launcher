// A wall of the app icons' shapes, brighter towards the top right. When the app changes, a wave from there turns each into
// another shape.
void main() {
  vec2 p = (gl_FragCoord.xy - 0.5 * uRes) / uRes.y;
  float w = uRes.x / uRes.y, size = w / 9.0;
  vec2 u = vec2(p.x + 0.5 * w, 0.5 - p.y + 0.014);
  vec2 cell = floor(u / size), mid = (cell + 0.5) * size;
  float d = length(mid - vec2(0.95 * w, 0.114)) / w;
  float t = spring((uSince - d * 0.75) / 0.7);
  float own = mod(cell.x * 2.0 + cell.y * 3.0, SHAPES);
  vec2 q = u - mid;
  float turn = (uCount + t) * 0.785 + (cell.x + cell.y) * 0.26 + uTime * 0.026;
  float o = outside(vec2(q.x, -q.y), mod(own + uFrom, SHAPES), mod(own + uTo, SHAPES), t, size * 0.455, turn);
  float lit = exp(-d * d * 2.62) * (0.85 + 0.15 * sin(uTime * 0.7 + cell.x * 1.7 + cell.y * 2.3));
  float tone = mix(0.24, 0.40, mod(cell.x + cell.y, 2.0));
  gl_FragColor = vec4(uC1 * lit * tone * strength() * fill(o), 1.0);
}

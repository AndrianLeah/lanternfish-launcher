// The app's own shape, and its outline echoing outwards. A new app sends a wave through the rings.
void main() {
  vec2 p = (gl_FragCoord.xy - 0.5 * uRes) / uRes.y;
  vec2 q = p - at(1024.0, 216.0);
  float v = 0.0;
  for (int k = 0; k < 7; k++) {
    float i = float(6 - k);
    float t = spring((uSince - i * 0.045) / 0.8);
    float w = (uSince - 0.12 - i * 0.09) / 0.16, wave = exp(-w * w);
    float side = mod(i, 2.0) < 0.5 ? 1.0 : -1.0;
    float radius = (94.0 + i * 88.0 + 10.0 * wave) / 720.0;
    float rot = (uTime * 0.035 + (uCount + t) * 0.45) * side + i * 0.157;
    float bright = 0.40 - i * 0.048 + 0.26 * wave;
    if (i < 0.5) v = mix(v, bright * 0.9, fill(outside(q, uFrom, uTo, t, radius, rot)));
    else v = mix(v, max(0.04, bright * 0.72), fill(outsideLine(q, uFrom, uTo, t, radius, (15.0 - i * 0.8) / 720.0, rot)));
  }
  gl_FragColor = vec4(uC1 * v * strength(), 1.0);
}

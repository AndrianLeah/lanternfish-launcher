vec3 aurora(vec2 uv) {
  float t = uTime * 0.08;
  vec3 col = vec3(0.0);
  for (int i = 0; i < 3; i++) {
    float fi = float(i);
    vec3 c = i == 0 ? uC1 : (i == 1 ? uC2 : uC3);
    float line = 0.90 - fi * 0.06 + 0.06 * sin(uv.x * 2.2 + t * 3.0 + fi * 2.1) + 0.10 * (fbm(vec2(uv.x * 1.6 + fi * 7.0, t * 1.5)) - 0.5);
    float d = line - uv.y;
    float below = exp(-max(d, 0.0) * (4.5 + fi * 2.0)) * step(0.0, d);
    float above = exp(-max(-d, 0.0) * 60.0) * step(d, 0.0);
    float rays = 0.3 + 0.7 * fbm(vec2(uv.x * 26.0 + fi * 13.0 + t * 2.0, t * 0.5));
    col += c * (below + above) * rays * (0.6 - fi * 0.12);
  }
  return col * smoothstep(0.35, 0.9, uv.y);
}
void main() {
  gl_FragColor = vec4(finish(aurora(gl_FragCoord.xy / uRes) * uGain), 1.0);
}

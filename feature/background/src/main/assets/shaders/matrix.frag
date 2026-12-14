void main() {
  vec2 fc = gl_FragCoord.xy;
  float sp = uRes.y / 38.0;
  vec2 cell = floor(fc / sp); vec2 f = fract(fc / sp) - 0.5;
  vec2 p = (cell * sp + 0.5 * sp - 0.5 * uRes) / uRes.y;
  float t = uTime * 0.3;
  float w = sin(dot(p, vec2(0.8, 0.6)) * 3.5 - t * 1.6 + fbm(p * 1.2 + t * 0.15) * 4.0);
  float b = 0.015 + 0.45 * pow(0.5 + 0.5 * w, 16.0);
  float rr = length(p - uFocus);
  b += 0.35 * exp(-rr * rr * 9.0);
  float ring = exp(-pow((rr - uPulse * 0.9) * 12.0, 2.0)) * exp(-uPulse * 1.1);
  b += 1.1 * ring;
  float radius = mix(0.10, 0.2, clamp(b, 0.0, 1.0));
  float dotm = smoothstep(radius + 0.06, radius - 0.02, length(f));
  vec3 c = mix(uC1, uC2, 0.5 + 0.5 * sin(p.x * 2.0 + t));
  gl_FragColor = vec4(finish(c * b * dotm * uGain), 1.0);
}

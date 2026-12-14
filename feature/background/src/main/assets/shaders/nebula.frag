void main() {
  vec2 p = (gl_FragCoord.xy - 0.5 * uRes) / uRes.y;
  float t = uTime * 0.015;
  vec2 s = p * 1.3 + vec2(-0.3, -0.1);
  vec2 q = vec2(fbm(s + vec2(0.0, t)), fbm(s + vec2(5.2, -t)));
  vec2 r = vec2(fbm(s + 3.0 * q + vec2(1.7, 9.2) + t * 0.5), fbm(s + 3.0 * q + vec2(8.3, 2.8) - t * 0.4));
  float f = fbm(s + 3.0 * r);
  float dens = pow(smoothstep(0.28, 0.78, f), 1.8);
  vec3 col = mix(uC2, uC1, clamp(length(q) * 1.2 - 0.2, 0.0, 1.0)) * dens * 1.3;
  col += uC3 * pow(smoothstep(0.55, 1.0, r.x), 3.0) * dens * 0.8;
  col *= smoothstep(-0.6, 0.15, p.y) * smoothstep(-1.0, -0.2, p.x + 0.3);
  float lum = max(col.r, max(col.g, col.b));
  col += stars(p) * (1.0 - clamp(lum * 1.5, 0.0, 1.0)) * 0.8;
  col *= uGain;
  gl_FragColor = vec4(finish(col), 1.0);
}

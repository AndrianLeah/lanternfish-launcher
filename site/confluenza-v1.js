// Confluenza, at the end of the page: two beams, amber and coral, cross and fold into Marea, which swims on and
// settles at 2.2 s. It is the launcher's start (design/marea/confluenza.js) without the home opening behind it. The
// band's dark shape is the window: what is not drawn, the fish's eye too, lets the shape show through.
(() => {
  const canvas = document.querySelector(".install__swim");
  if (!canvas) return;
  const root = document.documentElement;
  const ctx = canvas.getContext("2d");

  const FIRST = 0.23; // the first frame: the beams have just come in
  const SETTLED = 2.2; // the fish settled in its swim, where it stays
  const MOST_SAMPLES = 200;
  const TAU = 2 * Math.PI;
  const clamp = (x) => Math.min(1, Math.max(0, x));
  const smooth = (x) => clamp(x) ** 2 * (3 - 2 * clamp(x));
  const mix = (a, b, k) => a + (b - a) * k;

  /** A chain of quadratic and cubic Bézier segments from (x, y), walked in 48 steps a segment. */
  function chain(x, y, ...segments) {
    const points = [[x, y]];
    for (const segment of segments) {
      for (let j = 1; j <= 48; j++) {
        const u = j / 48, v = 1 - u, [a, b, c, d, e, f] = segment;
        points.push(segment.length === 4
          ? [v * v * x + 2 * v * u * a + u * u * c, v * v * y + 2 * v * u * b + u * u * d]
          : [v * v * v * x + 3 * v * v * u * a + 3 * v * u * u * c + u * u * u * e,
            v * v * v * y + 3 * v * v * u * b + 3 * v * u * u * d + u * u * u * f]);
      }
      [x, y] = segment.slice(-2);
    }
    return points;
  }

  /** The line sampled at 201 points evenly along its length. */
  function sample(line) {
    const arc = [0];
    for (let i = 1; i < line.length; i++) arc.push(arc[i - 1] + Math.hypot(line[i][0] - line[i - 1][0], line[i][1] - line[i - 1][1]));
    let j = 0;
    return Array.from({ length: MOST_SAMPLES + 1 }, (_, i) => {
      const at = (i / MOST_SAMPLES) * arc.at(-1);
      while (j < line.length - 2 && arc[j + 1] < at) j++;
      const q = (at - arc[j]) / (arc[j + 1] - arc[j]);
      return [mix(line[j][0], line[j + 1][0], q), mix(line[j][1], line[j + 1][1], q)];
    });
  }

  // The fish's four edges, in its own 100 units, and the same edges crossing the screen before they fold.
  const large = [
    chain(-220, 92, [-99, 122, -52, 91, 1, 86], [23, 84, 20, 57, 42, 39], [40, 36, 36.5, 35], [43, 24.7, 56, 26], [75, 15, 92, 26]),
    chain(-220, 151, [-49, 146, 0, 133, 18, 91], [23, 79, 25, 70.75, 34, 64], [42, 58, 69, 55, 81, 49], [94, 37, 92, 26]),
    chain(-220, -40, [-130, 32, -56, -36, 2, 28], [22, 50, 33, 60, 81, 49]),
    chain(-220, 9, [-125, 65, -58, 7, 2, 49], [14, 57, 19, 67.5, 29, 68], [49, 69, 69, 60, 81, 49]),
  ].map(sample);
  const cross = [
    chain(-150, 724, [635, 1090, 1207, -210, 2100, 140]),
    chain(-150, 985, [682, 1225, 1330, 18, 2100, 250]),
    chain(-150, 60, [550, -63, 1550, 1164, 2100, 760]),
    chain(-150, 290, [450, 110, 1470, 1390, 2100, 983]),
  ].map(sample);

  function gradient(g, colours) {
    colours.forEach((colour, i) => g.addColorStop(i / (colours.length - 1), colour));
    return g;
  }

  /** The colour [f] of the way from [start] to [end], both #rrggbb. */
  function between(start, end, f) {
    if (f <= 0) return start;
    if (f >= 1) return end;
    const c = start.slice(1).match(/../g).map((u, i) => Math.round(mix(parseInt(u, 16), parseInt(end.slice(1 + i * 2, 3 + i * 2), 16), f)));
    return `rgb(${c.join(",")})`;
  }

  /** The picture at [t] seconds of its own time, on a transparent canvas. */
  function draw(t) {
    const { width, height } = canvas;
    ctx.setTransform(1, 0, 0, 1, 0, 0);
    ctx.clearRect(0, 0, width, height);
    if (!width || !height) return;
    const s = (t / 2.5) * TAU;
    const swell = 0.5 - 0.5 * Math.cos(t * 3.9);
    const form = smooth((t - 0.58) / 0.96);
    // The fish's place, swinging and turning a little as it swims.
    const zoom = 8.18 + 0.24 * Math.cos(s);
    const dx = 1150 + 35 * Math.sin(s * 0.64), dy = 510 + 25 * Math.cos(s);
    const angle = 0.03 * Math.cos(s * 0.94);
    const cs = Math.cos(angle) * zoom, sn = Math.sin(angle) * zoom;
    const X = (x, y) => dx + (x - 50) * cs - (y - 50) * sn;
    const Y = (x, y) => dy + (y - 50) * cs + (x - 50) * sn;
    const bellyX = X(43, 58), bellyY = Y(43, 58);

    // The band's window shows 1310 of the screen's units, around the fish.
    ctx.scale(width / 1310, height / 1310);
    ctx.translate(-495, 100);

    function ribbon(i) {
      const path = new Path2D();
      const reach = smooth((t + 0.115 - (i ? 0.055 : 0)) / 0.85);
      const tip = MOST_SAMPLES * reach;
      for (let side = 0; side < 2; side++) {
        const k = i + side;
        for (let j = 0; j <= Math.ceil(tip); j++) {
          const n = side ? Math.min(tip, Math.ceil(tip) - j) : Math.min(tip, j);
          const at = (line) => {
            const lo = Math.floor(n), hi = Math.min(lo + 1, MOST_SAMPLES);
            return [mix(line[lo][0], line[hi][0], n - lo), mix(line[lo][1], line[hi][1], n - lo)];
          };
          const [x, y] = at(large[k]), [a, b] = at(cross[k]);
          let px = mix(a, X(x, y), form), py = mix(b, Y(x, y), form);
          // The tip is pointed as it travels, and rounds off once the fish has formed.
          const head = (1 - Math.sin(Math.min(1, (tip - n) / 32) * Math.PI * 0.5)) * (1 - smooth((t - 1.26) / 0.2));
          if (head > 0) {
            const [xt, yt] = at(large[i + 1 - side]), [ap, bp] = at(cross[i + 1 - side]);
            px = mix(px, mix(ap, X(xt, yt), form), head * 0.5);
            py = mix(py, mix(bp, Y(xt, yt), form), head * 0.5);
          }
          if (i === 2) {
            const curl = smooth((n - 134) / 66) * Math.sin(Math.PI * form);
            py -= curl * 207;
            px -= curl * 79;
          }
          const roll = form * Math.sin(s * 1.25 + n * 0.025 + i * 0.5) * 65 * (1 - smooth(n / 150)) +
            (1 - form) * Math.sin(s + n * 0.026 + i) * 68;
          path.lineTo(px, py + roll);
        }
      }
      path.closePath();
      return path;
    }

    function glow(cx, cy, radius, intensity) {
      ctx.fillStyle = gradient(ctx.createRadialGradient(cx, cy, 0, cx, cy, radius),
        [`rgba(255,173,68,${intensity})`, `rgba(255,88,16,${0.34 * intensity})`, "rgba(255,65,21,0)"]);
      ctx.fillRect(cx - radius, cy - radius, 2 * radius, 2 * radius);
    }

    const to = (x0, y0, u, v) => [mix(x0, X(u, v), form), mix(y0, Y(u, v), form)];
    function beam(path, start, end, tones) {
      const g = ctx.createLinearGradient(...start, ...end);
      g.addColorStop(0, tones[0]);
      g.addColorStop(mix(0.5, 1 / 3, form), tones[1]);
      g.addColorStop(mix(1, 2 / 3, form), tones[2]);
      if (form > 0) g.addColorStop(1, between(tones[2], tones[3], form));
      ctx.fillStyle = g;
      ctx.fill(path);
    }

    const amber = ribbon(0), coral = ribbon(2);
    // The glow, where the beams cross and then at the fish's belly.
    const x = mix(910, bellyX, form), y = mix(535, bellyY, form);
    const pulse = smooth((t - 0.26) / 0.32);
    glow(x, y, mix(530, 750, form), pulse * (0.16 + 0.1 * swell + 0.24 * Math.exp(-((t - 0.47) ** 2) / 0.024)));
    beam(amber, to(1690, 24, 76, 15), to(140, 979, -128, 148), ["#ffdf8a", "#ffab36", "#ff6229", "#96123c"]);
    beam(coral, to(1710, 900, 74, 63), to(170, 150, -130, 5), ["#ff5e7d", "#ef305f", "#ab135d", "#470f41"]);
    // Where they overlap, the belly's light, its glow, and the flash as they meet.
    ctx.save();
    ctx.clip(amber);
    ctx.clip(coral);
    ctx.fillStyle = gradient(ctx.createLinearGradient(x + 120, y - 55, x - 140, y + 65), ["#fffde4", "#ffcb63"]);
    ctx.fillRect(0, 0, 1920, 1080);
    glow(x, y, 260, 0.4 * swell);
    ctx.fillStyle = `rgba(255,255,255,${0.82 * Math.exp(-((t - 0.48) ** 2) / 0.03)})`;
    ctx.fillRect(0, 0, 1920, 1080);
    ctx.restore();
    // The eye, cut out of the picture.
    const eye = smooth((t - 1.245) / 0.26);
    if (eye > 0) {
      ctx.globalCompositeOperation = "destination-out";
      ctx.beginPath();
      ctx.arc(X(74, 32), Y(74, 32), 5.75 * zoom * eye, 0, TAU);
      ctx.fill();
      ctx.globalCompositeOperation = "source-over";
    }
  }

  // Real time from the first frame, as on the TV, until the fish has settled; then it stays still.
  const still = () => root.classList.contains("is-still");
  let shown = still() ? SETTLED : FIRST;
  let frame = 0;
  let seen = false;
  let began = 0;

  function show(t) {
    shown = t;
    draw(t);
  }

  function step(now) {
    const t = Math.min(SETTLED, FIRST + (now - began) / 1000);
    show(t);
    frame = t < SETTLED ? requestAnimationFrame(step) : 0;
  }

  function play() {
    cancelAnimationFrame(frame);
    frame = 0;
    if (still()) return show(SETTLED);
    if (!seen) return;
    frame = requestAnimationFrame((now) => ((began = now), step(now)));
  }

  // Sharp at the screen's own pixels; drawn again whenever its size changes.
  function fit() {
    const scale = Math.min(window.devicePixelRatio || 1, 2);
    const size = Math.round(canvas.clientWidth * scale);
    if (size === canvas.width && size === canvas.height) return;
    canvas.width = size;
    canvas.height = size;
    draw(shown);
  }
  fit();
  if ("ResizeObserver" in window) new ResizeObserver(fit).observe(canvas);
  else addEventListener("resize", fit);

  if (!("IntersectionObserver" in window)) return show(SETTLED);
  new IntersectionObserver(
    (entries) => {
      for (const entry of entries) {
        if (entry.intersectionRatio >= 0.25 && !seen) {
          seen = true;
          play();
        } else if (!entry.isIntersecting && seen) {
          // Gone from view: the next time it comes in, the beams come in again.
          seen = false;
          cancelAnimationFrame(frame);
          frame = 0;
          show(still() ? SETTLED : FIRST);
        }
      }
    },
    { threshold: [0, 0.25] },
  ).observe(canvas);
  // The bar's button: paused, the fish settles at once; played again, the beams come in again.
  let wasStill = still();
  new MutationObserver(() => {
    if (still() === wasStill) return;
    wasStill = still();
    play();
  }).observe(root, { attributeFilter: ["class"] });
})();

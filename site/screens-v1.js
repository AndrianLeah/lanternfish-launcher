// The launcher's screens, drawn here as it draws them: the same measures, on its screen of 1920 × 1080, colours and springs.
// Each is a scene: step() moves it on by a moment, beat() has it do the next thing, and settle() stops it where it was going.

const svgElement = (name, attributes = {}, parent) => {
  const element = document.createElementNS("http://www.w3.org/2000/svg", name);
  for (const [key, value] of Object.entries(attributes)) element.setAttribute(key, value);
  parent?.append(element);
  return element;
};
const mix = (a, b, t) => a + (b - a) * t;
const within = (x) => clamp(x, 0, 1);

/** A number on a spring, as Compose has them. */
class Spring {
  constructor(at, stiffness = 380, damping = 1) {
    Object.assign(this, { at, to: at, speed: 0, stiffness, drag: 2 * Math.sqrt(stiffness) * damping });
  }
  step(seconds) {
    // Two steps a frame: a stiff spring would not hold with one, where frames are few.
    for (let i = 0; i < 2; i++) {
      this.speed += ((this.to - this.at) * this.stiffness - this.speed * this.drag) * (seconds / 2);
      this.at += this.speed * (seconds / 2);
    }
    return this.at;
  }
  settle() {
    this.at = this.to;
    this.speed = 0;
  }
}

/** A shape that can become another, and turns. */
class Blob {
  constructor(kind, pace = 0) {
    Object.assign(this, { radii: SHAPES[kind].slice(), speed: new Float32Array(N), target: SHAPES[kind], turn: 0, pace });
  }
  become(kind) {
    this.target = SHAPES[kind];
  }
  step(seconds, pace = this.pace) {
    this.turn += pace * seconds;
    for (let i = 0; i < N; i++) {
      this.speed[i] += ((this.target[i] - this.radii[i]) * 120 - this.speed[i] * 12) * seconds;
      this.radii[i] += this.speed[i] * seconds;
    }
  }
  settle() {
    this.radii = this.target.slice();
    this.speed.fill(0);
  }
  path(x, y, radius, turn = this.turn) {
    return radius > 0.5 ? outline(this.radii, radius, x, y, turn) : "";
  }
}

/** A hue on its way to another, through no other colour, and its tones as in AppTones. */
class Hue {
  static TONES = { night: [0.17, 0.38], nightShape: [0.235, 0.5], dim: [0.25, 0.42], dimShape: [0.42, 0.7], dimIcon: [0.88, 0.7], dimText: [0.93, 0.3], solid: [0.84, 1], solidShape: [0.73, 1.12], ink: [0.2, 0.5], title: [0.95, 0.2], label: [0.34, 0.6], onLabel: [0.93, 0.35] };
  constructor([a, b]) {
    Object.assign(this, { a: new Spring(a, 60), b: new Spring(b, 60) });
  }
  go([a, b]) {
    this.a.to = a;
    this.b.to = b;
  }
  step(seconds) {
    this.a.step(seconds);
    this.b.step(seconds);
  }
  settle() {
    this.a.settle();
    this.b.settle();
  }
  tone(name) {
    return Hue.tone([this.a.at, this.b.at], name);
  }
  static tone([a, b], name) {
    const [lightness, strong] = Hue.TONES[name];
    return `oklab(${lightness} ${(a * strong).toFixed(4)} ${(b * strong).toFixed(4)})`;
  }
}
const blend = (from, to, t) => (t <= 0 ? from : t >= 1 ? to : `color-mix(in srgb, ${from}, ${to} ${(t * 100).toFixed(1)}%)`);

/** What an app looks like here: its name, hue and shape, and how large its name is on the stage, a block and a tile. */
const HOME = ["spotify", "youtube", "stremio", "plex", "prime_video", "geforce_now", "twitch", "vlc"];
const NAME_SIZE = { block: [94, 78, 86, 104, 104, 82, 102, 104], wide: [76, 62, 68, 96, 92, 64, 80, 96], large: [96, 96, 96, 96, 80, 68, 96, 96] };
/** The colour of each one's icon, which the backgrounds are tinted with. */
const BRAND = ["#1ed760", "#ff0000", "#7b5bf5", "#e5a00d", "#1a98ff", "#76b900", "#a970ff", "#ff8800"];
const USED = ["21:40", "19:05", "18:30", "17:15", "20:10", "16:45", "15:20", "14:05"];
const homeApps = () => HOME.map((id, i) => {
  const [, name, a, b, shape] = APPS.find((app) => app[0] === id);
  return { id, name, hue: [a, b], shape, brand: BRAND[i], used: USED[i], block: NAME_SIZE.block[i], wide: NAME_SIZE.wide[i], large: NAME_SIZE.large[i] };
});

const said = () => {
  const now = new Date();
  const parts = new Intl.DateTimeFormat(undefined, { hour: "numeric", minute: "2-digit" }).formatToParts(now);
  const of = (type) => parts.find((part) => part.type === type).value;
  return { hour: of("hour"), minute: of("minute"), date: new Intl.DateTimeFormat("en", { weekday: "long", month: "long", day: "numeric" }).format(now) };
};

class Scene {
  static count = 0;
  constructor(host) {
    this.host = host;
    this.own = `tv${++Scene.count}`;
    this.told = [];
    this.svg = svgElement("svg", { class: "tv", viewBox: "0 0 1920 1080", "aria-hidden": "true" }, host);
    this.words = said();
    this.springs = [];
  }
  spring(...of) {
    const spring = new Spring(...of);
    this.springs.push(spring);
    return spring;
  }
  rect(attributes, parent = this.svg) {
    return svgElement("rect", attributes, parent);
  }
  path(attributes = {}, parent = this.svg) {
    return svgElement("path", attributes, parent);
  }
  /** Words in the launcher's large type, or its small one: y is the line they stand on. */
  text(content, x, y, size, { large = false, weight, spacing, anchor, fill } = {}, parent = this.svg) {
    const element = svgElement("text", { class: large ? "tv__large" : "tv__small", x, y, "font-size": size }, parent);
    if (weight) element.style.fontWeight = weight;
    if (spacing) element.style.letterSpacing = `${spacing}em`;
    if (anchor) element.setAttribute("text-anchor", anchor);
    if (fill) element.setAttribute("fill", fill);
    if (typeof content === "function") this.told.push([element, content]);
    element.textContent = typeof content === "function" ? content(this.words) : content;
    return element;
  }
  /** A name on as many lines as its words, the last one standing on y. */
  name(app, size, line, parent) {
    const element = svgElement("text", { class: "tv__large", "font-size": size }, parent);
    const words = app.name.split(" ");
    words.forEach((word, i) => svgElement("tspan", { x: 0, y: (i - words.length + 1) * line * size }, element).append(word));
    element.lines = words.length;
    return element;
  }
  glyph(id, parent = this.svg) {
    const element = svgElement("use", { href: `assets/glyphs-v2.svg#${id.replaceAll("_", "-")}`, width: 24, height: 24 }, parent);
    element.put = (x, y, size, fill) => {
      element.setAttribute("transform", `translate(${(x - size / 2).toFixed(2)} ${(y - size / 2).toFixed(2)}) scale(${(size / 24).toFixed(4)})`);
      element.setAttribute("fill", fill);
    };
    return element;
  }
  /** The two buttons at the top right of the stage and of the blocks. */
  toolbar() {
    this.path({ fill: "#141416", d: "M1707 84h21a16 16 0 0 1 16 16v42a16 16 0 0 1-16 16h-21a37 37 0 0 1 0-74z" });
    this.path({ fill: "#141416", d: "M1766 84h21a37 37 0 0 1 0 74h-21a16 16 0 0 1-16-16v-42a16 16 0 0 1 16-16z" });
    this.glyph("apps").put(1707, 121, 30, "#a8a8b0");
    this.glyph("settings").put(1787, 121, 30, "#a8a8b0");
  }
  /** A minute later. */
  tell() {
    this.words = said();
    this.told.forEach(([element, content]) => (element.textContent = content(this.words)));
  }
  /** The app at a point of the screen, or -1. */
  hit() {
    return -1;
  }
  beat() {
    this.go((this.at + 1) % this.apps.length);
  }
  settle() {
    this.springs.forEach((spring) => spring.settle());
    this.blobs?.forEach((blob) => blob.settle());
    this.hue?.settle();
    this.step(0);
  }
}

/** One app at a time, over a dock of the others. */
class StageScene extends Scene {
  constructor(host) {
    super(host);
    this.apps = homeApps();
    this.at = 4;
    const app = this.apps[this.at];
    this.hue = new Hue(app.hue);
    this.ground = this.rect({ width: 1920, height: 1080 });
    this.blob = new Blob(app.shape, 0.07);
    this.blobs = [this.blob];
    this.back = this.path();
    this.front = this.path();
    this.grown = this.spring(1, 150, 0.5);
    this.icons = this.apps.map((one, i) => ({ mark: this.glyph(one.id), size: this.spring(i === this.at ? 1 : 0, 260, 0.55) }));
    this.clock = this.text(({ hour, minute }) => `${hour}:${minute}`, 116, 149, 64, { large: true, spacing: -0.035 });
    this.date = this.text(({ date }) => date, 0, 148, 26);
    this.toolbar();
    this.title = svgElement("g", {}, this.svg);
    this.slide = this.spring(0, 260, 0.75);
    this.shown = 1;
    this.chip = this.rect({ x: 116, y: 722, height: 60, rx: 30 });
    this.used = this.text("", 142, 761, 26, { weight: 600 });
    this.dock = [...this.apps, { id: "plus", shape: 3 }].map((one, i) => ({ plate: this.path(), mark: this.glyph(one.id), blob: new Blob(one.shape), open: this.spring(i === this.at ? 1 : 0) }));
    this.write();
  }
  write() {
    this.title.replaceChildren();
    this.name(this.apps[this.at], 212, 0.84, this.title);
    this.used.textContent = `Last used · today, ${this.apps[this.at].used}`;
  }
  hueOf = () => this.apps[this.at].hue;
  hit(x, y) {
    if (y < 852 || y > 984) return -1;
    let from = 96;
    return this.dock.slice(0, -1).findIndex(({ open }) => {
      const here = x >= from && x < from + mix(132, 232, open.to);
      from += mix(132, 232, open.to) + 16;
      return here;
    });
  }
  go(to) {
    const last = this.at;
    this.at = to;
    const app = this.apps[this.at];
    this.hue.go(app.hue);
    this.blob.become(app.shape);
    Object.assign(this.grown, { at: 0.92, speed: 1.5 });
    this.icons.forEach((icon, i) => {
      icon.size.to = i === this.at ? 1 : 0;
      if (i !== this.at) icon.size.settle();
    });
    this.dock.forEach((item, i) => (item.open.to = i === this.at ? 1 : 0));
    Object.assign(this.slide, { at: this.at > last ? 100 : -100, speed: 0 });
    this.shown = 0;
    this.write();
  }
  step(seconds) {
    [...this.springs, this.hue, this.blob].forEach((part) => part.step(seconds));
    const tone = (name) => this.hue.tone(name);
    this.ground.setAttribute("fill", tone("night"));
    const grown = this.grown.at;
    this.back.setAttribute("d", this.blob.path(1400, 430, 690 * grown, -0.6 * this.blob.turn));
    this.back.setAttribute("fill", tone("nightShape"));
    this.front.setAttribute("d", this.blob.path(1400, 430, 440 * grown));
    this.front.setAttribute("fill", tone("solid"));
    this.icons.forEach(({ mark, size }) => mark.put(1400, 430, Math.max(0.01, 390 * size.at), tone("ink")));
    this.clock.setAttribute("fill", tone("title"));
    this.date.setAttribute("fill", tone("onLabel"));
    this.date.setAttribute("x", 116 + (this.clock.getComputedTextLength?.() || 140) + 24);
    this.shown = Math.min(1, this.shown + (seconds || 1) / 0.16);
    this.title.setAttribute("transform", `translate(${(110 + this.slide.at).toFixed(2)} 630)`);
    this.title.setAttribute("opacity", this.shown);
    this.title.setAttribute("fill", tone("title"));
    this.chip.setAttribute("width", (this.used.getComputedTextLength?.() || 280) + 52);
    this.chip.setAttribute("fill", tone("label"));
    this.used.setAttribute("fill", tone("onLabel"));
    let x = 96;
    this.dock.forEach(({ plate, mark, blob, open }) => {
      const p = within(open.at);
      const width = mix(132, 232, open.at);
      const fill = blend(tone("label"), "#ededf0", p);
      plate.setAttribute("d", p > 0.12 ? `M${x + 66} 852h${width - 132}a66 66 0 0 1 0 132h${132 - width}a66 66 0 0 1 0-132z` : blob.path(x + width / 2, 918, 66));
      plate.setAttribute("fill", fill);
      mark.put(x + width / 2, 918, mix(56, 68, p), blend(tone("onLabel"), "#111113", p));
      x += width + 16;
    });
  }
}

/** A row of cards, the one in focus open, over the launcher's own Mosaic. */
class BlocksScene extends Scene {
  constructor(host) {
    const [canvas, last, wave] = ["canvas", "canvas", "div"].map((name) => document.createElement(name));
    canvas.className = last.className = "tv__backdrop";
    wave.className = "tv__backdrop tv__wave";
    host.append(canvas, last, wave);
    super(host);
    Object.assign(this, { last, wave, kind: host.dataset.background ?? "mosaic", opened: 1 });
    this.backdrop = new Backdrop(canvas);
    this.apps = homeApps();
    this.at = 0;
    if (this.backdrop.gl) {
      this.backdrop.prepare();
      this.follow();
      this.backdrop.settle();
      this.ready = this.backdrop.show(this.kind).catch((error) => this.keep(error));
    }
    this.text(({ hour, minute }) => `${hour}:${minute}`, 96, 187, 124, { large: true, spacing: -0.035, fill: "#ededf0" });
    this.text(({ date }) => date, 96, 261, 30, { fill: "#a8a8b0" });
    this.toolbar();
    this.blocks = [...this.apps, { id: "plus", shape: 9, hue: null }].map((app, i) => {
      const clip = this.path({}, svgElement("clipPath", { id: `${this.own}-${i}` }, this.svg));
      const inside = svgElement("g", { "clip-path": `url(#${this.own}-${i})` }, this.svg);
      const block = { app, clip, plate: this.rect({ y: 584, height: 400 }, inside), shape: this.path({}, inside), mark: this.glyph(app.id, inside), blob: new Blob(app.shape), width: this.spring(i === this.at ? 1 : 0), swell: this.spring(i === this.at ? 1 : 0, 210, 0.62) };
      if (!app.hue) return block;
      block.name = this.name(app, app.block, 0.9, inside);
      block.chip = svgElement("g", {}, inside);
      block.chip.append(this.rect({ y: 628, height: 60, rx: 30 }), this.text(`Today, ${app.used}`, 26, 667, 26, { weight: 600 }));
      return block;
    });
    this.blobs = this.blocks.map((block) => block.blob);
  }
  follow() {
    const { brand, shape } = this.apps[this.at];
    this.backdrop.follow(brand, shape, [(this.middle() - 960) / 1080, (540 - 784) / 1080]);
  }
  /** Where the open block's middle is. */
  middle() {
    return 96 + this.at * 164 + 372;
  }
  /** A background that did not arrive can be chosen again; meanwhile the last one stays, or black. */
  keep(error) {
    this.kind = this.backdrop.kind;
    console.warn("This background did not load:", error);
  }
  /** Another background: it opens out of the app in focus, over a picture of the last one. */
  async choose(kind) {
    if (kind === this.kind || !this.backdrop.gl) return;
    this.kind = kind;
    try {
      await this.backdrop.program(kind);
    } catch (error) {
      if (kind === this.kind) this.keep(error);
      return;
    }
    if (kind !== this.kind) return;
    const { canvas } = this.backdrop;
    this.backdrop.draw();
    Object.assign(this.last, { width: canvas.width, height: canvas.height });
    this.last.getContext("2d").drawImage(canvas, 0, 0);
    await this.backdrop.show(kind);
    this.opened = motion.on ? 0 : 1;
    this.opener = SHAPES[this.apps[this.at].shape];
    this.open(0);
    if (!motion.on) this.settle();
  }
  open(seconds) {
    if (this.opened === 1 && !seconds) this.last.style.display = this.wave.style.display = "none";
    if (this.opened === 1) return;
    this.opened = Math.min(1, this.opened + seconds / 1.2);
    const scale = this.host.clientWidth / 1920;
    const [x, y] = [this.middle() * scale, 784 * scale];
    const shape = (t) => outline(this.opener, Math.max(0.5, smooth(t) * 2400 * scale), x, y, 0.9 * this.opened);
    const hole = shape(this.opened);
    this.last.style.display = this.wave.style.display = "";
    this.last.style.clipPath = `path(evenodd, "M0 0H${this.host.clientWidth}V${this.host.clientHeight}H0Z${hole}")`;
    this.wave.style.clipPath = `path(evenodd, "${shape(Math.min(1, this.opened + 0.09))}${hole}")`;
    this.wave.style.background = Hue.tone(this.apps[this.at].hue, "solid");
    if (this.opened === 1) this.open(0);
  }
  hueOf = () => this.apps[this.at].hue;
  hit(x, y) {
    if (y < 584 || y > 984) return -1;
    let from = 96;
    return this.blocks.slice(0, 7).findIndex(({ width }) => {
      const here = x >= from && x < from + mix(150, 744, width.to);
      from += mix(150, 744, width.to) + 14;
      return here;
    });
  }
  beat() {
    // As far as the row goes without moving on the screen.
    this.go((this.at + 1) % 7);
  }
  go(to) {
    this.at = to;
    this.blocks.forEach((block, i) => (block.width.to = block.swell.to = i === this.at ? 1 : 0));
    this.follow();
  }
  settle() {
    this.backdrop.settle();
    this.opened = 1;
    this.open(0);
    super.settle();
  }
  step(seconds) {
    this.springs.forEach((spring) => spring.step(seconds));
    if (this.backdrop.gl) {
      this.backdrop.step(seconds);
      this.backdrop.draw();
      this.backdrop.watch(seconds);
      this.open(seconds);
    }
    let x = 96;
    this.blocks.forEach(({ app, clip, plate, shape, mark, blob, width, swell, name, chip }, i) => {
      const p = within(width.at);
      const wide = mix(150, 744, p);
      const corner = mix(75, 60, p);
      blob.step(seconds, i === this.at ? 0.11 : 0);
      const tone = (rest, open, grey) => (app.hue ? blend(Hue.tone(app.hue, rest), Hue.tone(app.hue, open), p) : grey);
      clip.setAttribute("d", `M${x + corner} 584h${wide - 2 * corner}a${corner} ${corner} 0 0 1 ${corner} ${corner}v${400 - 2 * corner}a${corner} ${corner} 0 0 1-${corner} ${corner}h${2 * corner - wide}a${corner} ${corner} 0 0 1-${corner}-${corner}v${2 * corner - 400}a${corner} ${corner} 0 0 1 ${corner}-${corner}z`);
      plate.setAttribute("x", x);
      plate.setAttribute("width", wide);
      plate.setAttribute("fill", tone("dim", "solid", "#1a1a1e"));
      const middle = x + mix(wide / 2, wide - 148, p);
      shape.setAttribute("d", blob.path(middle, 784, mix(54, 228, swell.at)));
      shape.setAttribute("fill", tone("dimShape", "solidShape", "#2e2e34"));
      mark.put(middle, 784, mix(54, 190, swell.at), tone("dimIcon", "ink", "#b4b4bc"));
      name?.setAttribute("transform", `translate(${x + 48} ${942 - 0.26 * app.block})`);
      name?.setAttribute("opacity", within(p * 2 - 1));
      name?.setAttribute("fill", Hue.tone(app.hue, "ink"));
      if (chip && p > 0.5) {
        const [pill, words] = chip.children;
        pill.setAttribute("width", words.getComputedTextLength() + 52);
        pill.setAttribute("fill", Hue.tone(app.hue, "solidShape"));
        words.setAttribute("fill", Hue.tone(app.hue, "ink"));
      }
      chip?.setAttribute("transform", `translate(${x + 46} 0)`);
      chip?.setAttribute("opacity", within(p * 2 - 1));
      x += wide + 14;
    });
  }
}

/** Tiles of different sizes, of which the one in focus grows. */
class BoardScene extends Scene {
  constructor(host) {
    super(host);
    const apps = homeApps();
    // Column, row, width and height in cells, as BoardPlan puts the first eight apps of a new home.
    const places = [[2, 0, 2, 2], [4, 0, 2, 1], [4, 1, 1, 1], [5, 1, 1, 1], [2, 2, 1, 1], [3, 2, 2, 1], [5, 2, 1, 1], [6, 0, 2, 3]];
    const own = [{ id: "apps", shape: 1, cell: [0, 2, 1, 1] }, { id: "settings", shape: 11, cell: [1, 2, 1, 1] }];
    this.order = [1, 5, 0, 3, 4, 2, 6];
    this.at = 1;
    this.columns = Array.from({ length: 6 }, () => this.spring(1, 200, 0.68));
    this.rows = Array.from({ length: 3 }, () => this.spring(1, 200, 0.68));
    this.hue = new Hue(apps[1].hue);
    this.clock = { plate: this.rect({ rx: 64 }), hour: this.text(({ hour }) => hour, 0, 0, 280, { large: true, spacing: -0.012 }), minute: this.text(({ minute }) => minute, 0, 0, 280, { large: true, spacing: -0.012 }), date: this.text(({ date }) => date, 0, 0, 26) };
    this.tiles = [...apps.map((app, i) => ({ ...app, cell: places[i] })), ...own].map((app, i) => {
      const clip = this.rect({}, svgElement("clipPath", { id: `${this.own}-${i}` }, this.svg));
      const inside = svgElement("g", { "clip-path": `url(#${this.own}-${i})` }, this.svg);
      const kind = app.cell[2] * app.cell[3] === 1 ? "small" : app.cell[3] === 1 ? "wide" : "large";
      const tile = { app, kind, clip, inside, plate: this.rect({}, inside), shape: this.path({}, inside), mark: this.glyph(app.id, inside), blob: new Blob(app.shape), on: this.spring(i === this.at ? 1 : 0), swell: this.spring(i === this.at ? 1 : 0, 210, 0.62) };
      if (app.hue) tile.name = kind === "small" ? this.text(app.name, 0, 0, 26, { weight: 600, anchor: "middle" }, inside) : this.name(app, app[kind], 0.9, inside);
      return tile;
    });
    this.blobs = this.tiles.map((tile) => tile.blob);
    this.share();
    [...this.columns, ...this.rows].forEach((track) => track.settle());
  }
  hueOf = () => this.tiles[this.at].app.hue;
  /** The focused tile's columns and rows are larger, and the others make room. */
  share() {
    const [x, y, w, h] = this.tiles[this.at].app.cell;
    const set = (tracks, from, many, one, two) => {
      const more = many > 1 ? two : one;
      tracks.forEach((track, i) => (track.to = i >= from && i < from + many ? more : (tracks.length - many * more) / (tracks.length - many)));
    };
    set(this.columns, x, w, 1.42, 1.2);
    set(this.rows, y, h, 1.3, 1.06);
  }
  hit(x, y) {
    return this.tiles.slice(0, 7).findIndex(({ box }) => box && x >= box[0] && x <= box[0] + box[2] && y >= box[1] && y <= box[1] + box[3]);
  }
  beat() {
    this.go(this.order[(this.order.indexOf(this.at) + 1) % this.order.length]);
  }
  go(to) {
    this.at = to;
    this.hue.go(this.tiles[this.at].app.hue);
    this.tiles.forEach((tile, i) => (tile.on.to = tile.swell.to = i === this.at ? 1 : 0));
    this.share();
  }
  step(seconds) {
    [...this.springs, this.hue].forEach((part) => part.step(seconds));
    const edges = (tracks, start, cell) => tracks.reduce((all, track) => [...all, all.at(-1) + track.at * cell + 16], [start]);
    const xs = edges(this.columns, 96, (1728 - 80) / 6);
    const ys = edges(this.rows, 84, (912 - 32) / 3);
    // The last app is on the next part of the board: only its edge is on this screen.
    const x2 = (column) => xs[column] ?? xs[6] + (column - 6) * 290.7;
    const place = ([x, y, w, h]) => [x2(x), ys[y], x2(x + w) - 16 - x2(x), ys[y + h] - 16 - ys[y]];
    const [cx, cy, cw, ch] = place([0, 0, 2, 2]);
    const size = Math.min(ch * 0.46, cw * 0.56);
    const { plate, hour, minute, date } = this.clock;
    Object.entries({ x: cx, y: cy, width: cw, height: ch, fill: this.hue.tone("night") }).forEach((pair) => plate.setAttribute(...pair));
    [hour, minute].forEach((digits, i) => {
      digits.setAttribute("transform", `translate(${cx + (44 * size) / 280} ${cy + ((58 + i * 218.4) * size) / 280 + 0.67 * size}) scale(${size / 280})`);
      digits.setAttribute("fill", this.hue.tone(i ? "solidShape" : "title"));
    });
    date.setAttribute("transform", `translate(${cx + 48} ${cy + ch - 46})`);
    date.setAttribute("fill", this.hue.tone("title"));
    this.tiles.forEach((tile, i) => {
      const { app, kind, clip, plate: ground, shape, mark, blob, on, swell, name } = tile;
      const p = within(on.at);
      const [x, y, w, h] = (tile.box = place(app.cell));
      const corner = Math.min(mix(60, kind === "small" ? 100 : 84, p), w / 2, h / 2);
      for (const element of [clip, ground]) Object.entries({ x, y, width: Math.max(1, w), height: Math.max(1, h), rx: corner }).forEach((pair) => element.setAttribute(...pair));
      blob.step(seconds, i === this.at ? 0.11 : 0);
      // Where the shape is, at rest and in focus, as ShapeSpot says: always clear of the name.
      const large = Math.min(h * 0.26, w * 0.38);
      const larger = Math.min(h * 0.305, w * 0.43);
      const [rest, focus] = {
        large: [[w - large * 1.2, h * 0.35, large], [w - larger * 1.1, h * 0.325, larger]],
        wide: [[w - 116, h / 2, 80], [w - h * 0.4, h * 0.54, h * 0.46]],
        small: [[w / 2, h / 2, 78], [w / 2, h * 0.41, h * 0.27]],
      }[kind];
      const sx = x + mix(rest[0], focus[0], p);
      const sy = y + mix(rest[1], focus[1], p);
      const radius = mix(rest[2], focus[2], swell.at);
      const tone = (still, lit, grey) => (app.hue ? blend(Hue.tone(app.hue, still), Hue.tone(app.hue, lit), p) : grey);
      ground.setAttribute("fill", tone("dim", "solid", "#1a1a1e"));
      shape.setAttribute("d", blob.path(sx, sy, radius));
      shape.setAttribute("fill", tone("dimShape", "solidShape", "#2e2e34"));
      mark.put(sx, sy, app.hue ? radius * 0.88 : 64, tone("dimIcon", "ink", "#b4b4bc"));
      if (!name) return;
      name.setAttribute("fill", tone(kind === "small" ? "ink" : "dimText", "ink"));
      if (kind === "small") {
        name.setAttribute("transform", `translate(${x + w / 2} ${y + h - 42})`);
        name.setAttribute("opacity", within(p * 2 - 1));
      } else {
        const type = app[kind];
        const line = kind === "large" ? y + h - 42 - 0.257 * type : y + h / 2 + (0.347 + 0.45 * (name.lines - 1)) * type;
        name.setAttribute("transform", `translate(${x + 46} ${line})`);
      }
    });
  }
}

/** The photos of the screensavers, with the colour the launcher takes from each. */
const PHOTOS = {
  beach: [0.0243, -0.101],
  nebula: [0.15, -0.0023],
  patagonia: [-0.0318, -0.0715],
  dunes: [0.0637, 0.0712],
  sea: [-0.0177, -0.0681],
  fuji: [-0.0298, 0.0035],
  aurora: [-0.0277, -0.0116],
  waterfall: [0.0183, -0.0238],
  valley: [-0.0366, -0.0416],
};

class SaverScene extends Scene {
  /** A photo is unseen until it has arrived. One that fails is asked for again, after a longer wait each time. */
  photo(name, parent, box) {
    const image = svgElement("image", { preserveAspectRatio: "xMidYMid slice", visibility: "hidden", ...box }, parent);
    const ask = () => image.setAttribute("href", `photos/${name}.avif`);
    let failed = 0;
    image.ready = new Promise((done) => {
      image.addEventListener("load", () => {
        image.here = true;
        image.removeAttribute("visibility");
        done();
      });
      image.addEventListener("error", () => {
        done();
        if (failed < 4) setTimeout(ask, 1000 * 3 ** failed++);
      });
    });
    ask();
    return image;
  }
  /** The next photo, passing over those that are late or missing; -1 when there is none to change to. */
  following() {
    for (let i = 1; i < this.photos.length; i++) {
      const next = (this.at + i) % this.photos.length;
      if (this.arrived(next)) return next;
    }
    return -1;
  }
  arrived(i) {
    return this.images[i].image.here;
  }
  /** The photo on show comes in over the last one, which stays whole under it; the others are away. */
  opacity(i, seen) {
    return i === this.at ? seen : i === this.under ? 1 : 0;
  }
  clip(id) {
    return this.path({}, svgElement("clipPath", { id }, this.svg));
  }
  hueOf = () => PHOTOS[this.photos[this.at]];
}

/** Each photo fills the screen; the next one opens over it out of the clock's shape, behind a wave of its colour. */
class OpeningScene extends SaverScene {
  static SHAPES = [4, 6, 3, 7, 2, 10, 1];
  constructor(host) {
    super(host);
    this.photos = ["beach", "nebula", "patagonia"];
    this.at = 0;
    this.count = 0;
    this.hue = new Hue(PHOTOS.beach);
    const full = { width: 1920, height: 1080 };
    this.ground = this.rect(full);
    this.images = this.photos.map((name) => ({ name, layer: svgElement("g", {}, this.svg) }));
    this.images.forEach((one) => (one.image = this.photo(one.name, one.layer, full)));
    this.wave = this.path();
    this.hole = this.clip(`${this.own}-hole`);
    this.shade = svgElement("radialGradient", { id: `${this.own}-shade`, gradientUnits: "userSpaceOnUse", r: 1382, cy: 1166 }, this.svg);
    svgElement("stop", { "stop-opacity": 0.62 }, this.shade);
    svgElement("stop", { offset: 1, "stop-opacity": 0 }, this.shade);
    this.dark = this.rect({ ...full, fill: `url(#${this.own}-shade)` });
    this.badge = this.path();
    this.time = this.text(({ hour, minute }) => `${hour}:${minute}`, 0, 850.4, 132, { large: true, spacing: -0.012, anchor: "middle" });
    this.dates = ["start", "end"].map((anchor) => this.text(({ date }) => date, anchor === "start" ? 556 : 1364, 819.5, 36, { anchor, fill: "#fff" }));
    this.blob = new Blob(4, 0.06);
    this.opener = new Blob(4);
    this.blobs = [this.blob, this.opener];
    this.side = this.spring(0, 36, 0.8);
    this.swell = this.spring(1, 120, 0.45);
    this.opened = 1;
    this.zoom = 0;
    this.order();
    this.ready = this.images[0].image.ready;
  }
  /** The one that opens is over the last one, and both over the rest. */
  order() {
    this.images.forEach(({ layer }, i) => (layer.style.display = i === this.at || i === this.last ? "" : "none"));
    const last = this.images[this.last];
    if (last) this.svg.insertBefore(last.layer, this.wave);
    this.svg.insertBefore(this.images[this.at].layer, this.wave.nextSibling);
    last?.layer.removeAttribute("clip-path");
  }
  beat() {
    const next = this.following();
    if (next < 0 || this.opened < 1) return;
    this.last = this.at;
    this.at = next;
    this.count++;
    this.from = this.side.at;
    this.opened = 0;
    this.images[next].layer.setAttribute("clip-path", `url(#${this.own}-hole)`);
    this.order();
    const kind = OpeningScene.SHAPES[this.count % 7];
    this.opener.become(kind);
    this.opener.turn = this.blob.turn;
    this.blob.become(kind);
    this.swell.speed = 4;
    this.side.to = this.count % 2;
    this.hue.go(this.hueOf());
    this.zoom = 0;
  }
  settle() {
    this.opened = 1;
    this.images.forEach(({ layer }) => layer.removeAttribute("clip-path"));
    super.settle();
  }
  step(seconds) {
    [...this.springs, ...this.blobs, this.hue].forEach((part) => part.step(seconds));
    if (this.opened < 1) {
      this.opened = Math.min(1, this.opened + seconds / 1.9);
      const x = mix(292, 1628, this.from);
      const turn = this.opener.turn + 0.8 * this.opened;
      this.wave.setAttribute("d", this.opener.path(x, 806, 60 + smooth(Math.min(1, this.opened + 0.085)) * 2900, turn));
      this.wave.setAttribute("fill", Hue.tone(this.hueOf(), "solid"));
      this.hole.setAttribute("d", this.opener.path(x, 806, Math.max(1, smooth(this.opened) * 2900), turn));
      if (this.opened === 1) {
        this.images[this.at].layer.removeAttribute("clip-path");
        this.wave.setAttribute("d", "");
      }
    }
    this.ground.setAttribute("fill", this.hue.tone("night"));
    this.zoom += seconds;
    const scale = 1.02 + Math.min(this.zoom, 12) * 0.0035;
    this.images[this.at].image.setAttribute("transform", `translate(960 540) scale(${scale.toFixed(5)}) translate(-960 -540)`);
    const side = this.side.at;
    const x = mix(292, 1628, side);
    this.shade.setAttribute("cx", 1920 * side);
    this.badge.setAttribute("d", this.blob.path(x, 806, 226 * this.swell.at));
    this.badge.setAttribute("fill", this.hue.tone("solid"));
    this.time.setAttribute("x", x);
    this.time.setAttribute("fill", this.hue.tone("ink"));
    this.dates.forEach((date, i) => date.setAttribute("opacity", within((i ? side : 1 - side) * 4 - 3)));
  }
}

/** The photo inside a shape as tall as the screen, beside a huge clock; they change sides with each photo. */
class WindowScene extends SaverScene {
  static SHAPES = [3, 6, 1, 8, 5, 11, 4];
  constructor(host) {
    super(host);
    this.photos = ["dunes", "sea", "nebula", "beach"];
    this.at = 0;
    this.count = 0;
    this.hue = new Hue(PHOTOS.dunes);
    this.ground = this.rect({ width: 1920, height: 1080 });
    this.back = this.path();
    this.hole = this.clip(`${this.own}-hole`);
    this.frame = svgElement("g", {}, svgElement("g", { "clip-path": `url(#${this.own}-hole)` }, this.svg));
    this.images = this.photos.map((name, i) => ({ image: this.photo(name, this.frame, { x: -820, y: -560, width: 1640, height: 1120 }), seen: i ? 0 : 1 }));
    this.hour = this.text(({ hour }) => hour, 0, 474, 430, { large: true, spacing: -0.012 });
    this.minute = this.text(({ minute }) => minute, 0, 801, 430, { large: true, spacing: -0.012 });
    this.date = this.text(({ date }) => date, 0, 898.5, 36);
    this.ready = this.images[0].image.ready;
    this.blob = new Blob(3);
    this.blobs = [this.blob];
    this.side = this.spring(1, 40, 0.8);
    this.swell = this.spring(1, 70, 0.55);
    this.turned = this.spring(0, 60, 0.7);
    this.time = 0;
  }
  beat() {
    const next = this.following();
    if (next < 0) return;
    this.under = this.at;
    this.at = next;
    this.count++;
    this.frame.append(this.images[next].image);
    this.images[next].seen = 0;
    this.hue.go(this.hueOf());
    this.blob.become(WindowScene.SHAPES[this.count % 7]);
    this.side.to = this.count % 2 ? 0 : 1;
    this.turned.to += 1.4;
    this.swell.speed = -2.9;
  }
  settle() {
    this.images.forEach((one, i) => (one.seen = i === this.at ? 1 : 0));
    super.settle();
  }
  step(seconds) {
    [...this.springs, this.blob, this.hue].forEach((part) => part.step(seconds));
    this.time += seconds;
    const x = 650 + 620 * this.side.at;
    const radius = 520 * this.swell.at;
    const angle = this.time * 0.035 + this.turned.at;
    this.ground.setAttribute("fill", this.hue.tone("night"));
    this.back.setAttribute("d", this.blob.path(x, 540, radius * 1.3, -0.7 * angle));
    this.back.setAttribute("fill", this.hue.tone("nightShape"));
    this.hole.setAttribute("d", this.blob.path(x, 540, radius, angle));
    this.frame.setAttribute("transform", `translate(${x.toFixed(2)} 540)`);
    this.images.forEach((one, i) => {
      if (i === this.at) one.seen = Math.min(1, one.seen + seconds / 0.9);
      one.image.setAttribute("opacity", this.opacity(i, one.seen));
    });
    const left = 1290 - 1178 * this.side.at;
    this.hour.setAttribute("x", left);
    this.hour.setAttribute("fill", this.hue.tone("title"));
    this.minute.setAttribute("x", left);
    this.minute.setAttribute("fill", this.hue.tone("solidShape"));
    this.date.setAttribute("x", left + 10);
    this.date.setAttribute("fill", this.hue.tone("onLabel"));
  }
}

/** Three photos at once and the clock, as tiles that rearrange with every change. */
class AlbumScene extends SaverScene {
  static PLACES = [
    [[48, 48, 1080, 984, 72], [1148, 48, 370, 984, 185], [1538, 48, 334, 482, 72], [1538, 550, 334, 482, 72]],
    [[720, 48, 1152, 640, 72], [48, 48, 652, 984, 72], [720, 708, 430, 324, 72], [1170, 708, 702, 324, 162]],
    [[48, 406, 1330, 626, 72], [1398, 48, 474, 984, 185], [48, 48, 430, 338, 72], [498, 48, 880, 338, 169]],
  ];
  static SETS = [["nebula", "aurora", "fuji"], ["patagonia", "waterfall", "beach"], ["sea", "valley", "dunes"]];
  static SHAPES = [6, 8, 3, 11, 1];
  constructor(host) {
    super(host);
    this.photos = AlbumScene.SETS.map(([wide]) => wide);
    this.at = 0;
    this.count = 2;
    this.hue = new Hue(PHOTOS.nebula);
    this.tiles = AlbumScene.PLACES[2].map((place) => place.map((value, i) => this.spring(value, 75 + 6 * i, 0.68)));
    this.frames = [0, 1, 2].map((kind) => {
      const hole = kind === 2 ? this.clip(`${this.own}-2`) : this.rect({}, svgElement("clipPath", { id: `${this.own}-${kind}` }, this.svg));
      const plate = this.rect({});
      const layer = svgElement("g", { "clip-path": `url(#${this.own}-${kind})` }, this.svg);
      const images = AlbumScene.SETS.map((set, i) => ({ image: this.photo(set[kind], layer, {}), seen: i ? 0 : 1 }));
      return { hole, plate, layer, images };
    });
    this.clock = this.rect({});
    this.hour = this.text("", 0, 0, 230, { large: true, spacing: -0.012 });
    this.minute = this.text("", 0, 0, 230, { large: true, spacing: -0.012 });
    this.date = this.text(({ date }) => date, 0, 0, 26);
    this.ready = Promise.all(this.frames.map(({ images }) => images[0].image.ready));
    this.blob = new Blob(6, 0.05);
    this.blobs = [this.blob];
    this.digits = this.spring(248, 70, 0.7);
  }
  arrived(i) {
    return this.frames.every(({ images }) => images[i].image.here);
  }
  beat() {
    const next = this.following();
    if (next < 0) return;
    this.under = this.at;
    this.at = next;
    this.count++;
    this.frames.forEach(({ layer, images }) => {
      layer.append(images[next].image);
      images[next].seen = 0;
    });
    const places = AlbumScene.PLACES[this.count % 3];
    this.tiles.forEach((tile, i) => tile.forEach((spring, k) => (spring.to = places[i][k])));
    this.digits.to = [208, 216, 248][this.count % 3];
    this.blob.become(AlbumScene.SHAPES[this.count % 5]);
    this.hue.go(this.hueOf());
  }
  settle() {
    this.frames.forEach(({ images }) => images.forEach((one, i) => (one.seen = i === this.at ? 1 : 0)));
    super.settle();
  }
  step(seconds) {
    [...this.springs, this.blob, this.hue].forEach((part) => part.step(seconds));
    const boxes = this.tiles.map((tile) => tile.map((spring) => Math.max(0, spring.at)));
    const fit = (element, [x, y, width, height, corner]) => Object.entries({ x, y, width, height, rx: Math.min(corner, width / 2, height / 2) }).forEach((pair) => element.setAttribute(...pair));
    this.frames.forEach(({ hole, plate, images }, kind) => {
      const [x, y, w, h] = boxes[kind];
      let box = [x - w * 0.015, y - h * 0.015, w * 1.03, h * 1.03];
      fit(plate, boxes[kind]);
      plate.setAttribute("fill", this.hue.tone("label"));
      // Under a whole photo it would show as a thin edge.
      plate.style.display = kind < 2 && images[this.at].image.here ? "none" : "";
      if (kind === 2) {
        const radius = Math.max(1, Math.min(w, h) / 2 - 18);
        hole.setAttribute("d", this.blob.path(x + w / 2, y + h / 2, radius));
        box = [x + w / 2 - radius, y + h / 2 - radius, radius * 2, radius * 2];
      } else {
        fit(hole, boxes[kind]);
      }
      images.forEach((one, i) => {
        if (i === this.at) one.seen = Math.min(1, one.seen + seconds / 0.9);
        ["x", "y", "width", "height"].forEach((key, k) => one.image.setAttribute(key, box[k]));
        one.image.setAttribute("opacity", this.opacity(i, one.seen));
      });
    });
    const [x, y, w, h] = boxes[3];
    fit(this.clock, boxes[3]);
    this.clock.setAttribute("fill", this.hue.tone("solid"));
    const tall = this.count % 3 === 0;
    const size = this.digits.at;
    // The words are already those of the next arrangement: they come in once their tile has room for them.
    const room = within(((tall ? h / (size * 2.1) : w / (size * 2.75)) - 0.88) / 0.1);
    const { hour, minute } = this.words;
    this.hour.textContent = tall ? hour : `${hour}:${minute}`;
    this.minute.textContent = tall ? minute : "";
    const top = tall ? y + 50 : y + h / 2 - size * 0.335 - 24;
    [this.hour, this.minute].forEach((line, i) => {
      line.setAttribute("x", x + (tall ? 34 : 60));
      line.setAttribute("y", top + (0.67 + i * 0.8) * size);
      line.setAttribute("font-size", size);
    });
    this.date.setAttribute("x", x + (tall ? 40 : 68));
    this.date.setAttribute("y", y + h - (tall ? 45.5 : 44));
    this.date.setAttribute("font-size", tall ? 22 : 26);
    this.date.style.fontWeight = tall ? 500 : 600;
    [this.hour, this.minute, this.date].forEach((line) => {
      line.setAttribute("fill", this.hue.tone("ink"));
      line.setAttribute("opacity", room);
    });
  }
}

const SCENES = { stage: StageScene, blocks: BlocksScene, board: BoardScene, opening: OpeningScene, window: WindowScene, album: AlbumScene };

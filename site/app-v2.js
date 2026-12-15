// The page moves as the launcher does: springs, shapes that become others, and one colour at a time.

// The launcher's twelve Material 3 Expressive shapes: how far the edge is from the centre in 128 directions, in 4000ths.
const SHAPES = [
  "b72b7db9dbd5c2bc9cd1dd9be0be6dec1f07f3ff6af88f9afa0f9af87f69f3df05ebfe6ae08d97d19c98c28bd2b9bb7bb71b7cb9cbd4c2ac9bd1bd99e09e6bebff05f3df67f86f98f9ef97f85f66f3bf04ebde68e05d95d17c97c27bd1b9ab7ab70b7bb9abd2c28c99d19d97e07e6aebef04f3cf67f85f98f9ef98f85f67f3cf05ebee6ae07d97d19c99c29bd3b9bb7cb71b7cb9bbd3c29c9ad1ad98e08e6bec0f06f3ef68f87f99fa0f99f87f69f3ef06ec0e6be08d98d1ac9ac29bd4b9cb7d",
  "e1ee2be51e92ed3f0cf3cf62f80f93f9ef9ff97f86f6bf47f1bee4ea5e61e33e1fe24e41e7aebeefaf2df57f77f8ef9bfa0f9bf8df75f55f2aef7ebbe77e3fe23e20e35e64ea9ee7f1df4af6df87f98f9ff9ef92f7ef60f3af09ed0e8ee4fe2ae1ee2be51e92ed3f0cf3cf62f80f93f9ef9ff97f86f6bf47f1bee4ea5e61e33e1fe24e42e7aebeefaf2df57f77f8ef9bfa0f9bf8df75f55f2aef7ebbe77e3fe23e20e35e64ea9ee7f1df4af6df87f98f9ff9ef92f7ef60f3af09ed0e8ee4fe2a",
  "eeff2df5cf7df8ff92f87f6df45f0dec7e71e2be06dfee13e46e9aeecf2ef61f84f99fa0f97f81f5bf26ee1e8de3fe13e04e13e3fe8dee1f26f5bf81f97fa0f99f84f61f2eeece9ae46e13dfee06e2be71ec7f0df45f6df87f92f8ff7df5cf2deefea1e49e0ddf0df0e0de49e9feeaf26f52f70f80f81f74f58f2eef5eade56e0fde9de0df3e24e76ec7f08f3bf5ff74f7bf74f5ff3bf08ec7e76e24df3de0de9e0fe56eadef5f2ef58f74f81f80f70f52f26eeae9fe49e0ddf0df0e0de49ea1",
  "f13eb9e68e42e3ee5fea7f06f4df7df97f9bf8bf65f28ed3e7be4ce41e5ae99ef9f44f79f97fa0f93f71f38ee8e8be54e42e54e8bee8f38f71f93fa0f97f79f44ef9e99e5ae41e4ce7bed3f28f65f8bf9bf97f7df4df06ea7e5fe3ee42e68eb9f13f54f7ff94f94f7ff54f12eb8e66e3de38e57e9defbf42f72f8cf91f81f5cf20ecce72e40e33e48e84ee3f30f66f86f90f86f66f30ee3e84e48e33e40e72eccf20f5cf81f91f8cf72f42efbe9de57e38e3de66eb8f12f54f7ff94f94f7ff54",
  "f75f56f0ce8de2ee0ee1fe6aee7f38f5ef5bf31ed9e57e0ddfbe1be78ef0f36f51f46f11eaee33df9df3e20e8fefcf39f4df39efce8fe20df3df9e33eaef11f46f51f36ef0e78e1bdfbe0de57ed9f31f5bf5ef38ee7e6ae1fe0ee2ee8df0cf56f75f6cf39ed7e5fe29e28e5ced5f41f7bf8bf72f2feb7e57e36e48e95f18f6ef96f95f6af10e90e4de42e6bed8f4cf8cfa0f8cf4ced8e6be42e4de90f10f6af95f96f6ef18e95e48e36e57eb7f2ff72f8bf7bf41ed5e5ce28e29e5fed7f39f6c",
  "b6dbe2c57cc6d2fd8fde9e3ae84ec6efff30f58f77f8ef9bfa0f9bf8ef77f58f30effec6e84e3ade9d8fd2fcc6c57be2b6dbe2c57cc6d2fd8fde9e3ae84ec6efff30f58f77f8ef9bfa0f9bf8ef77f58f30effec6e84e3ade9d8fd2fcc6c57be2b6dbe2c57cc6d2fd8fde9e3ae84ec6efff30f58f77f8ef9bfa0f9bf8ef77f58f30effec6e84e3ade9d8fd2fcc6c57be2b6dbe2c57cc6d2fd8fde9e3ae84ec6efff30f58f77f8ef9bfa0f9bf8ef77f58f30effec6e84e3ade9d8fd2fcc6c57be2",
  "dcee31e93ee6f29f5df82f98fa0f99f85f60f2eeece9ae39dcee31e93ee6f29f5df82f98fa0f99f85f60f2eeece9ae39dcee31e93ee6f29f5df82f98fa0f99f85f60f2eeece9ae39dcee31e93ee6f29f5df82f98fa0f99f85f60f2eeece9ae39dcee31e93ee6f29f5df82f98fa0f99f85f60f2eeece9ae39dcee31e93ee6f29f5df82f98fa0f99f85f60f2eeece9ae39dcee31e93ee6f29f5df82f98fa0f99f85f60f2eeece9ae39dcee31e93ee6f29f5df82f98fa0f99f85f60f2eeece9ae39",
  "fa0f86f31eb6e4bdedd9dd59d40d5eda3df4e51ebdf36f84f98f79f1dea2e37ddad8ad48d33d55d99deae47eb3f2bf74f86f65f07e8de22dc6d76d34d20d41d86dd6e33e9ef15f61f75f56efce83e18dbcd6dd2ad12d2fd73dc3e1fe8af03f54f6ef54f03e8ae1fdc3d73d2fd12d2ad6ddbce18e83efcf56f75f61f15e9ee33dd6d86d41d20d34d76dc6e22e8df07f65f86f74f2beb3e47dead99d55d33d48d8addae37ea2f1df79f98f84f36ebde51df4da3d5ed40d59d9ddede4beb6f31f86",
  "c4ec71cf0da5e7af4bf9af90f27e46d7acccc63c50c81d12dcdea8f64f9ff84f00e1bd55cadc5ac54c96d35df6ed9f77fa0f74ed1df1d31c94c53c5acafd59e21f07f86f9ef60ea1dc8d0ec7fc50c64cced7fe4cf2df92f99f46e73da1cedc70c4ec71cf0da5e7af4bf9af90f27e46d7acccc63c50c81d12dcdea8f64f9ff84f00e1bd55cadc5ac54c96d35df6ed9f77fa0f74ed1df1d31c94c53c5acafd59e21f07f86f9ef60ea1dc8d0ec7fc50c64cced7fe4cf2df92f99f46e73da1cedc70",
  "e31dfbdcedacd91d80d77d77d7fd8fda8dc9df4e29e69eb4f09f50f7ff9afa0f90f6cf32ee5e9de61e2fe08de9dd4dc7dc2dc7dd4de9e08e2fe61e9dee5f32f6cf90fa0f9af7ff50f09eb4e69e29df4dc9da8d8fd7fd77d77d80d91dacdcedfbe31e71ea6ec8ed7ed2ebae8ee4edf8d9dd4cd08ccec9ec77c58c41c32c2bc2bc33c42c59c78ca0cd0d0bd4bd80da5dbbdc2dbbda5d80d4bd0bcd0ca0c78c59c42c33c2bc2bc32c41c58c77c9ecced08d4cd9ddf8e4ee8eebaed2ed7ec8ea6e71",
  "d94db1dd7e06e3fe84ed3f1bf53f7cf95f9ff9bf87f65f33ef1eb1e7be4fe2de14e04dfddffe09e1be35e55e76e94ea6eabea6e94e77e55e35e1be07dfddfae01e10e28e49e74ea9ee9f2bf5df80f95f9af90f78f50f19ed2e83e3ee03dd3dadd90d7bd6fd6bd70d7cd92daddc3dcfdd2dccdbdda5d84d5dd3dd26d17d10d12d1bd2dd47d6ad96dcbe0ae43e70e8fea3eaaea5e93e75e4ae13dd4d9dd71d4dd32d20d16d14d1ad28d3fd5ed85da7dc0dd1dd8dd5dcadb6d9ad84d77d72d75d80",
  "fa0f93f62f0fe97dcac6ed63e06e73eb9ee1ee7ed2ea8e59dded30c14b76bfec5fcb1ce7cfecfdceacc5c8dc3fbd3b28a4eb28bd3c3fc8dcc5ceacfdcfece7cb1c5fbfeb76c14d30ddee59ea8ed2ee7ee1eb9e73e06d63c6edcae97f0ff62f93fa0f93f62f0fe97dcac6ed63e06e73eb9ee1ee7ed2ea8e59dded30c14b76bfec5fcb1ce7cfecfdceacc5c8dc3fbd3b28a4eb28bd3c3fc8dcc5ceacfdcfece7cb1c5fbfeb76c14d30ddee59ea8ed2ee7ee1eb9e73e06d63c6edcae97f0ff62f93",
].map((row) => Float32Array.from(row.match(/.{3}/g), (hex) => parseInt(hex, 16) / 4000));
// An app's hue (OKLab a and b) and its shape.
const APPS = [
  ["spotify", "Spotify", -0.1452, 0.0884, 8],
  ["youtube", "YouTube", 0.1558, 0.0681, 8],
  ["stremio", "Stremio", 0.0503, -0.1624, 6],
  ["plex", "Plex", 0.0342, 0.1516, 2],
  ["prime_video", "Prime Video", -0.0575, -0.16, 8],
  ["geforce_now", "GeForce NOW", -0.1111, 0.1287, 11],
  ["twitch", "Twitch", 0.0829, -0.1484, 7],
  ["vlc", "VLC", 0.0939, 0.1417, 11],
  ["kodi", "Kodi", -0.0899, -0.1038, 5],
  ["jellyfin", "Jellyfin", 0.124, -0.114, 2],
  ["tidal", "TIDAL", -0.1501, -0.0157, 1],
  ["steam_link", "Steam Link", -0.0635, -0.0947, 2],
  ["moonlight", "Moonlight", -0.0133, -0.0358, 0],
  ["retroarch", "RetroArch", -0.0, 0.0, 7],
  ["crunchyroll", "Crunchyroll", 0.1135, 0.1266, 6],
  ["smarttube", "SmartTube", 0.1509, 0.0783, 2],
  ["deezer", "Deezer", 0.0921, -0.1429, 0],
  ["dazn", "DAZN", -0.0608, 0.1588, 10],
  ["localsend", "LocalSend", -0.1188, -0.0073, 0],
  ["red_bull_tv", "Red Bull TV", -0.0011, 0.17, 7],
];

const N = 128;
const COS = Float32Array.from({ length: N }, (_, i) => Math.cos((i / N) * 2 * Math.PI));
const SIN = Float32Array.from({ length: N }, (_, i) => Math.sin((i / N) * 2 * Math.PI));
const root = document.documentElement;
const $$ = (selector, from = document) => [...from.querySelectorAll(selector)];
const clamp = (x, low, high) => Math.min(high, Math.max(low, x));
const smooth = (t) => (t < 0.5 ? 4 * t ** 3 : 1 - (2 - 2 * t) ** 3 / 2);

root.classList.add("js");

// Whether things move: the visitor's system says it first, and the button in the bar has the last word.
const motion = { on: !matchMedia("(prefers-reduced-motion: reduce)").matches };

/** Calls each of its functions every frame, until it returns false. */
const ticker = {
  running: new Set(),
  last: 0,
  add(step) {
    if (!this.running.size) requestAnimationFrame((now) => ((this.last = now), this.frame(now)));
    this.running.add(step);
  },
  frame(now) {
    const seconds = Math.min(0.05, (now - this.last) / 1000);
    this.last = now;
    for (const step of this.running) if (step(seconds) === false) this.running.delete(step);
    if (this.running.size) requestAnimationFrame((next) => this.frame(next));
  },
};

/** An outline as a path, through the middle of each pair of points, so that no straight side shows. */
function outline(radii, size = 100, x = 0, y = 0, turn = 0) {
  const c = Math.cos(turn) * size;
  const s = Math.sin(turn) * size;
  const px = (i) => x + radii[i] * (COS[i] * c - SIN[i] * s);
  const py = (i) => y + radii[i] * (COS[i] * s + SIN[i] * c);
  let path = `M${((px(N - 1) + px(0)) / 2).toFixed(2)} ${((py(N - 1) + py(0)) / 2).toFixed(2)}`;
  for (let i = 0; i < N; i++) {
    const next = (i + 1) % N;
    path += `Q${px(i).toFixed(2)} ${py(i).toFixed(2)} ${((px(i) + px(next)) / 2).toFixed(2)} ${((py(i) + py(next)) / 2).toFixed(2)}`;
  }
  return path + "Z";
}

/** A path on the page whose whole outline is on a spring. */
class Morph {
  constructor(path) {
    this.path = path;
    this.radii = SHAPES[path.dataset.shape].slice();
    this.speed = new Float32Array(N);
    this.target = this.radii;
    this.draw();
    this.step = this.step.bind(this);
  }
  draw() {
    this.path.setAttribute("d", outline(this.radii));
  }
  become(kind) {
    this.target = SHAPES[kind];
    if (motion.on) return ticker.add(this.step);
    this.radii = this.target.slice();
    this.draw();
  }
  step(seconds) {
    let rest = true;
    for (let i = 0; i < N; i++) {
      const off = this.target[i] - this.radii[i];
      this.speed[i] += (off * 120 - this.speed[i] * 12) * seconds;
      this.radii[i] += this.speed[i] * seconds;
      if (Math.abs(off) > 0.0005 || Math.abs(this.speed[i]) > 0.005) rest = false;
    }
    this.draw();
    return !rest;
  }
}
const morphs = new Map($$("path[data-shape]").map((path) => [path, new Morph(path)]));

// ---- One colour at a time: that of the section in the middle of the window.

let current = null;
function paint(section) {
  current = section;
  const [a, b] = section.dataset.hue.split(" ");
  root.style.setProperty("--a", a);
  root.style.setProperty("--b", b);
}
function recolour(section, hue) {
  section.dataset.hue = hue;
  if (section === current) paint(section);
}
const middle = new IntersectionObserver((entries) => entries.forEach((e) => e.isIntersecting && paint(e.target)), { rootMargin: "-50% 0px -50% 0px" });
$$("[data-hue]:is(section)").forEach((section) => middle.observe(section));

/** Goes on by itself while it is seen, until someone takes over. */
class Turns {
  constructor(element, milliseconds, next) {
    this.taken = false;
    this.seen = false;
    new IntersectionObserver(([e]) => (this.seen = e.isIntersecting), { threshold: 0.4 }).observe(element);
    setInterval(() => !this.taken && this.seen && motion.on && !document.hidden && next(), milliseconds);
    element.addEventListener("pointerdown", () => (this.taken = true));
    element.addEventListener("keydown", () => (this.taken = true));
    element.addEventListener("click", () => (this.taken = true));
  }
}

/** ← and → go from one button of a row to the next, as on the remote. */
function arrows(buttons, choose) {
  buttons.forEach((button, i) =>
    button.addEventListener("keydown", (event) => {
      const step = { ArrowLeft: -1, ArrowRight: 1 }[event.key];
      if (!step) return;
      event.preventDefault();
      const next = buttons[(i + step + buttons.length) % buttons.length];
      next.focus();
      choose(next);
    }),
  );
}

// ---- The stage

const hero = document.querySelector(".hero");
const dock = $$(".dock__app");
const front = hero.querySelector(".hero__front");
const back = hero.querySelector(".hero__back");
const glyph = hero.querySelector(".hero__glyph");
let spin = 0;

const replay = (element, name) => {
  element.classList.remove(name);
  element.getBoundingClientRect();
  element.classList.add(name);
};

function stage(button) {
  if (button.getAttribute("aria-pressed") === "true") return;
  dock.forEach((other) => other.setAttribute("aria-pressed", other === button));
  const [, , a, b, kind] = APPS.find(([id]) => id === button.dataset.app);
  recolour(hero, `${a} ${b}`);
  spin += 50;
  front.style.setProperty("--spin", `${spin}deg`);
  back.style.setProperty("--spin", `${-spin * 0.6}deg`);
  [front, back].forEach((layer) => morphs.get(layer.querySelector("path")).become(kind));
  glyph.querySelector("use").setAttribute("href", button.querySelector("use").getAttribute("href"));
  replay(glyph, "is-arriving");
  replay(front, "is-arriving");
  const row = button.parentElement;
  if (row.scrollWidth > row.clientWidth) row.scrollTo({ left: button.offsetLeft - row.clientWidth / 2 + button.offsetWidth / 2, behavior: motion.on ? "smooth" : "auto" });
}
dock.forEach((button) => button.addEventListener("click", () => stage(button)));
arrows(dock, stage);
const next = (list, test) => list[(list.findIndex(test) + 1) % list.length];
new Turns(hero, 3800, () => stage(next(dock, (b) => b.getAttribute("aria-pressed") === "true")));

// ---- The screens: the next one opens over the last out of a shape, behind a wave of its colour.

class Gallery {
  constructor(element) {
    this.section = element.closest("section");
    this.screen = element.querySelector(".screen");
    this.shots = $$(".shot", element);
    this.captions = $$(".captions li", element);
    this.tabs = $$("[role=tab]", element);
    this.count = 0;
    this.tabs.forEach((tab) => tab.addEventListener("click", () => this.choose(tab)));
    arrows(this.tabs, (tab) => this.choose(tab));
    this.turns = new Turns(element, 5200, () => this.show(next(this.shots, (shot) => shot === this.now)));
    this.now = this.shots[0];
  }
  choose(tab) {
    this.turns.taken = true;
    this.show(this.shots.find((shot) => shot.dataset.of === tab.dataset.show), tab);
  }
  async show(shot, tab) {
    if (shot === this.now) return;
    this.finish?.();
    const id = ++this.count;
    // A picture that is still coming would open as a hole.
    if (shot.decode) {
      shot.loading = "eager";
      await shot.decode().catch(() => {});
      if (id !== this.count) return;
    }
    const kind = shot.dataset.of;
    this.tabs.forEach((other) => {
      const on = other.dataset.show === kind;
      other.setAttribute("aria-selected", on);
      other.tabIndex = on ? 0 : -1;
      if (on) this.screen.setAttribute("aria-labelledby", other.id);
    });
    this.captions.forEach((caption) => caption.classList.toggle("is-on", caption.dataset.of === kind));
    const last = this.now;
    this.now = shot;
    if (shot.dataset.hue) recolour(this.section, shot.dataset.hue);
    if (!motion.on) {
      last.classList.remove("is-on");
      shot.classList.add("is-on");
      return;
    }
    const box = this.screen.getBoundingClientRect();
    const from = tab?.getBoundingClientRect();
    const x = from ? clamp(from.left + from.width / 2 - box.left, 0, box.width) : box.width * 0.16;
    const y = from ? 0 : box.height * 0.76;
    const reach = Math.hypot(Math.max(x, box.width - x), Math.max(y, box.height - y)) * 1.6;
    const wave = document.createElement("div");
    wave.className = "wave";
    this.screen.append(wave);
    shot.classList.add("is-opening");
    const radii = SHAPES[this.count % SHAPES.length];
    const cut = (element, t, turn) => (element.style.clipPath = `path("${outline(radii, smooth(t) * reach, x, y, turn)}")`);
    let t = 0;
    const step = (seconds) => {
      t += seconds / 1.15;
      if (t >= 1) return this.finish(), false;
      cut(shot, t, t * 0.9);
      cut(wave, Math.min(1, t + 0.1), t * 0.9);
    };
    this.finish = () => {
      ticker.running.delete(step);
      wave.remove();
      last.classList.remove("is-on");
      shot.classList.remove("is-opening");
      shot.classList.add("is-on");
      shot.style.clipPath = "";
      this.finish = null;
    };
    step(0);
    ticker.add(step);
  }
}
$$("[data-gallery]").forEach((element) => new Gallery(element));

// ---- The cards, one of which is open

const cards = $$(".card");
const names = $$("#background-names li");
function open(card) {
  names.forEach((name, i) => name.classList.toggle("is-on", cards[i] === card));
  cards.forEach((other) => other.setAttribute("aria-pressed", other === card));
  recolour(card.closest("section"), `${card.style.getPropertyValue("--a")} ${card.style.getPropertyValue("--b")}`);
}
cards.forEach((card) => {
  card.addEventListener("click", () => open(card));
  card.addEventListener("pointerenter", (event) => event.pointerType === "mouse" && open(card));
});
arrows(cards, open);
// On a phone the cards are a strip: the one in the middle gives the colour.
const strip = document.querySelector(".cards-scroll");
const centred = new IntersectionObserver((entries) => entries.forEach((e) => e.isIntersecting && strip.scrollWidth > strip.clientWidth && open(e.target)), { root: strip, rootMargin: "0px -45% 0px -45%" });
cards.forEach((card) => centred.observe(card));

// ---- The mosaic: a light goes over it, and the apps it passes show themselves.

const mosaic = document.querySelector(".mosaic__canvas");
const paintbrush = mosaic.getContext("2d");
const field = { cells: [], glyphs: [], seen: false, light: { x: 0.75, y: 0.4 }, pointer: null, time: 0 };
const tone = (a, b, lightness, strong) => `oklab(${lightness} ${a * strong} ${b * strong})`;

function lay() {
  const { width, height } = mosaic.getBoundingClientRect();
  const ratio = Math.min(devicePixelRatio, 2);
  mosaic.width = width * ratio;
  mosaic.height = height * ratio;
  paintbrush.setTransform(ratio, 0, 0, ratio, 0, 0);
  const size = clamp(width / 11, 76, 148);
  const columns = Math.ceil(width / size) + 1;
  field.size = size;
  field.width = width;
  field.height = height;
  field.cells = Array.from({ length: columns * (Math.ceil(height / size) + 1) }, (_, i) => {
    const column = i % columns;
    const row = Math.floor(i / columns);
    const app = APPS[(column * 3 + row * 7) % APPS.length];
    return { x: (column + 0.5) * size, y: (row + 0.5) * size, app, glow: 0, turn: column + row, shape: (column * 2 + row * 3) % 12, radii: SHAPES[(column * 2 + row * 3) % 12].slice() };
  });
  if (!motion.on) draw(0);
}

/** The same outline straight onto a canvas, from every other point: enough for a small shape, and there are many. */
function trace(canvas, radii, size, x, y, turn) {
  const c = Math.cos(turn) * size;
  const s = Math.sin(turn) * size;
  let lastX = x + radii[N - 2] * (COS[N - 2] * c - SIN[N - 2] * s);
  let lastY = y + radii[N - 2] * (COS[N - 2] * s + SIN[N - 2] * c);
  canvas.beginPath();
  for (let i = 0; i <= N; i += 2) {
    const at = i % N;
    const nextX = x + radii[at] * (COS[at] * c - SIN[at] * s);
    const nextY = y + radii[at] * (COS[at] * s + SIN[at] * c);
    if (i === 0) canvas.moveTo((lastX + nextX) / 2, (lastY + nextY) / 2);
    else canvas.quadraticCurveTo(lastX, lastY, (lastX + nextX) / 2, (lastY + nextY) / 2);
    lastX = nextX;
    lastY = nextY;
  }
}

function draw(seconds) {
  const { width, height, size, light, pointer } = field;
  if (!width) return;
  field.time += seconds;
  const wander = { x: 0.68 + 0.24 * Math.sin(field.time * 0.37), y: 0.5 + 0.34 * Math.sin(field.time * 0.59 + 1) };
  const to = pointer ?? wander;
  const pull = motion.on ? 1 - Math.exp(-seconds * 5) : 1;
  light.x += (to.x - light.x) * pull;
  light.y += (to.y - light.y) * pull;
  paintbrush.clearRect(0, 0, width, height);
  const narrow = width < 900;
  for (const cell of field.cells) {
    const far = Math.hypot(cell.x - light.x * width, cell.y - light.y * height) / size;
    const near = clamp(1.5 - far / 2.1, 0, 1);
    cell.glow += (near - cell.glow) * (motion.on ? 1 - Math.exp(-seconds * 7) : 1);
    const glow = cell.glow;
    const kind = glow > 0.3 ? cell.app[4] : cell.shape;
    for (let i = 0; i < N; i++) cell.radii[i] += (SHAPES[kind][i] - cell.radii[i]) * (motion.on ? 1 - Math.exp(-seconds * 8) : 1);
    cell.turn += seconds * (0.05 + glow * 0.5);
    // The words are over it: there it stays dark.
    const behind = narrow ? clamp(1.25 - cell.y / (height * 0.5), 0, 1) : clamp((cell.x / width - 0.3) * 2.4, 0, 1);
    const [, , a, b] = cell.app;
    paintbrush.globalAlpha = 0.12 + 0.88 * Math.max(behind, narrow ? 0 : glow * 0.35);
    paintbrush.fillStyle = tone(a, b, 0.25 + 0.59 * glow * (behind || 0.2), 0.42 + 0.58 * glow);
    trace(paintbrush, cell.radii, size * (0.42 + 0.1 * glow), cell.x, cell.y, cell.turn);
    paintbrush.fill();
    const mark = field.glyphs[cell.app[0]];
    if (mark && glow * behind > 0.25) {
      const side = size * 0.46 * clamp(glow * behind * 2 - 0.4, 0, 1);
      paintbrush.save();
      paintbrush.translate(cell.x - side / 2, cell.y - side / 2);
      paintbrush.scale(side / 24, side / 24);
      paintbrush.globalAlpha = 1;
      paintbrush.fillStyle = tone(a, b, 0.2, 0.5);
      paintbrush.fill(mark, "evenodd");
      paintbrush.restore();
    }
  }
  paintbrush.globalAlpha = 1;
}
const glide = (seconds) => {
  if (!field.seen || !motion.on) return false;
  draw(seconds);
};
new IntersectionObserver(([e]) => {
  field.seen = e.isIntersecting;
  if (field.seen) motion.on ? ticker.add(glide) : draw(0);
}).observe(mosaic);
new ResizeObserver(lay).observe(mosaic);
const section = mosaic.parentElement;
section.addEventListener("pointermove", (event) => {
  const box = mosaic.getBoundingClientRect();
  field.pointer = { x: (event.clientX - box.left) / box.width, y: (event.clientY - box.top) / box.height };
  if (!motion.on) draw(0);
});
section.addEventListener("pointerleave", () => (field.pointer = null));
fetch("assets/glyphs-v2.svg")
  .then((response) => response.text())
  .then((text) => {
    const symbols = new DOMParser().parseFromString(text, "image/svg+xml").querySelectorAll("symbol");
    symbols.forEach((symbol) => (field.glyphs[symbol.id.replaceAll("-", "_")] = new Path2D(symbol.firstElementChild.getAttribute("d"))));
    if (!motion.on) draw(0);
  })
  .catch(() => {});

// ---- The clocks show the visitor's time.

const night = document.querySelector(".night");
const ring = night.querySelector(".night__gone");
const line = night.querySelector(".night__line");
let minute = -1;
function tick() {
  const now = new Date();
  ring.style.strokeDasharray = `${now.getSeconds() + 1} 60`;
  if (now.getMinutes() !== minute) {
    minute = now.getMinutes();
    const parts = new Intl.DateTimeFormat(undefined, { hour: "numeric", minute: "2-digit" }).formatToParts(now);
    const hour = parts.find((part) => part.type === "hour").value;
    const minutes = parts.find((part) => part.type === "minute").value;
    night.querySelector(".night__time").textContent = `${hour}:${minutes}`;
    night.querySelector(".night__date").textContent = new Intl.DateTimeFormat("en", { weekday: "long", month: "long", day: "numeric" }).format(now);
    document.querySelector(".tile__hour").textContent = hour;
    document.querySelector(".tile__minute").textContent = minutes;
    [line, ring].forEach((path) => morphs.get(path).become([1, 5, 2, 3, 6][minute % 5]));
  }
  setTimeout(tick, 1000 - now.getMilliseconds());
}
tick();

// ---- The light at the end becomes one shape after the other, as on the start screen.

const light = document.querySelector(".install__light");
let turn = 0;
new Turns(light, 1400, () => morphs.get(light.querySelector("path")).become([4, 3, 0, 9, 7][++turn % 5]));

// ---- What comes in as you reach it

const arriving = new IntersectionObserver(
  (entries) =>
    entries
      .filter((entry) => entry.isIntersecting)
      .forEach((entry, i) => {
        entry.target.style.setProperty("--i", i);
        entry.target.classList.add("is-in");
        arriving.unobserve(entry.target);
      }),
  { rootMargin: "0px 0px -8% 0px" },
);
$$("[data-reveal]").forEach((element) => arriving.observe(element));

// ---- The button that stops it all

const button = document.getElementById("motion");
const apply = () => {
  root.classList.toggle("is-still", !motion.on);
  button.querySelector(".motion__label").textContent = motion.on ? "Pause motion" : "Play motion";
  if (motion.on && field.seen) ticker.add(glide);
};
button.hidden = false;
button.addEventListener("click", () => {
  motion.on = !motion.on;
  apply();
});
apply();

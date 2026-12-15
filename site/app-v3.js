// The page moves as the launcher does: springs, shapes that become others, and one colour at a time.

// The launcher's twelve Material 3 Expressive shapes: how far the edge is from the centre in 256 directions, in 4000ths.
const SHAPES = [
  "b72b75b7db8ab9dbb5bd5bfbc2bc61c9ccdbd1dd5ed9bdd5e0be3ee6de99ec1ee6f07f25f3ff56f6af7bf88f93f9af9efa0f9ef9af92f87f7af69f55f3df23f05ee4ebfe96e6ae3be08dd1d97d5ad19cd7c98c5ec28bf8bd2bb3b9bb88b7bb74b71b74b7cb89b9cbb4bd4bfbc2ac60c9bcdad1bd5cd99dd4e09e3ce6be97ebfee3f05f22f3df54f67f79f86f90f98f9cf9ef9cf97f90f85f78f66f53f3bf20f04ee1ebde94e68e39e05dd0d95d58d17cd6c97c5dc27bf8bd1bb2b9ab87b7ab73b70b73b7bb88b9abb3bd2bf9c28c5ec99cd8d19d5ad97dd2e07e3be6ae96ebeee2f04f21f3cf53f67f79f85f90f98f9cf9ef9cf98f90f85f79f67f53f3cf21f05ee2ebee96e6ae3be07dd2d97d5ad19cd8c99c5fc29bf9bd3bb4b9bb89b7cb74b71b74b7cb89b9bbb4bd3bf9c29c5fc9acd9d1ad5bd98dd3e08e3ce6be97ec0ee4f06f23f3ef55f68f7af87f92f99f9dfa0f9ef99f92f87f7af69f55f3ef23f06ee4ec0e97e6be3ce08dd3d98d5bd1acd9c9ac60c29bfabd4bb5b9cb8ab7db75",
  "e1ee21e2be3be51e6fe92eb4ed3ef1f0cf25f3cf50f62f72f80f8af93f9af9efa0f9ff9cf97f90f86f7af6bf5bf47f32f1bf01ee4ec6ea5e82e61e47e33e26e1fe1ee24e2fe41e5ae7ae9debeedeefaf15f2df43f57f68f77f83f8ef96f9bf9ffa0f9ef9bf95f8df82f75f66f55f41f2af12ef7edbebbe9ae77e58e3fe2ee23e1ee20e27e35e49e64e86ea9ec9ee7f03f1df34f4af5df6df7bf87f91f98f9df9ff9ff9ef99f92f89f7ef71f60f4ef3af23f09eeeed0eb0e8ee6be4fe39e2ae21e1ee21e2be3be51e6fe92eb4ed3ef1f0cf25f3cf50f62f72f80f8af93f9af9efa0f9ff9cf97f90f86f7af6bf5bf47f32f1bf01ee4ec6ea5e82e61e47e33e26e1fe1ee24e2fe42e5ae7ae9debeedeefaf15f2df43f57f68f77f83f8ef96f9bf9ffa0f9ef9bf95f8df82f75f66f55f41f2af12ef7edbebbe9ae77e58e3fe2ee23e1ee20e27e35e49e64e86ea9ec9ee7f03f1df34f4af5df6df7bf87f91f98f9df9ff9ff9ef99f92f89f7ef71f60f4ef3af23f09eeeed0eb0e8ee6be4fe39e2ae21",
  "eeff10f2df47f5cf6ff7df88f8ff92f92f8ef87f7cf6df5bf45f2bf0deecec7e9ee71e49e2be14e06dfedfee05e13e28e46e6de9aec5eecf0ff2ef49f61f74f84f91f99f9efa0f9df97f8ef81f70f5bf42f26f05ee1eb9e8de62e3fe25e13e08e04e08e13e25e3fe62e8deb9ee1f05f26f42f5bf70f81f8ef97f9dfa0f9ef99f91f84f74f61f49f2ef0feecec5e9ae6de46e28e13e05dfedfee06e14e2be49e71e9eec7eecf0df2bf45f5bf6df7cf87f8ef92f92f8ff88f7df6ff5cf47f2df10eefecaea1e74e49e26e0ddfbdf0deddf0dfbe0de27e49e74e9fec7eeaf0af26f3ef52f63f70f7af80f82f81f7cf74f68f58f45f2ef13ef5ed3eade83e56e2ee0fdf8de9de1de0de6df3e08e24e49e76ea0ec7ee9f08f23f3bf4ef5ff6bf74f79f7bf79f74f6bf5ff4ef3bf23f08ee9ec7ea0e76e49e24e08df3de6de0de1de9df8e0fe2ee56e83eaded3ef5f13f2ef45f58f68f74f7cf81f82f80f7af70f63f52f3ef26f0aeeaec7e9fe74e49e27e0ddfbdf0deddf0dfbe0de26e49e74ea1eca",
  "f13ee9eb9e8be68e50e42e3ce3ee4ae5fe7dea7ed9f06f2cf4df68f7df8cf97f9cf9bf96f8bf7af65f49f28f01ed3ea2e7be5ee4ce42e41e49e5ae74e99ec9ef9f22f44f61f79f8bf97f9efa0f9cf93f85f71f58f38f13ee8eb7e8be6ae54e47e42e47e54e6ae8beb7ee8f13f38f58f71f85f93f9cfa0f9ef97f8bf79f61f44f22ef9ec9e99e74e5ae49e41e42e4ce5ee7bea2ed3f01f28f49f65f7af8bf96f9bf9cf97f8cf7df68f4df2cf06ed9ea7e7de5fe4ae3ee3ce42e50e68e8beb9ee9f13f36f54f6cf7ff8cf94f97f94f8cf7ff6cf54f36f12ee8eb8e89e66e4de3de37e38e43e57e74e9deceefbf21f42f5df72f82f8cf91f91f8cf81f71f5cf41f20ef9ecce9be72e54e40e35e33e39e48e61e84eb3ee3f0cf30f4ef66f79f86f8ef90f8ef86f79f66f4ef30f0cee3eb3e84e61e48e39e33e35e40e54e72e9beccef9f20f41f5cf71f81f8cf91f91f8cf82f72f5df42f21efbecee9de74e57e43e38e37e3de4de66e89eb8ee8f12f36f54f6cf7ff8cf94f97f94f8cf7ff6cf54f36",
  "f75f6bf56f37f0ced3e8de54e2ee17e0ee10e1fe3ce6aeaaee7f16f38f50f5ef62f5bf4bf31f0bed9e98e57e2ae0ddfddfbe04e1be40e78ebbef0f19f36f49f51f51f46f31f11ee6eaee69e33e0fdf9df0df3e03e20e4ee8feccefcf20f39f48f4df48f39f20efcecce8fe4ee20e03df3df0df9e0fe33e69eaeee6f11f31f46f51f51f49f36f19ef0ebbe78e40e1be04dfbdfde0de2ae57e98ed9f0bf31f4bf5bf62f5ef50f38f16ee7eaae6ae3ce1fe10e0ee17e2ee54e8ded3f0cf37f56f6bf75f75f6cf58f39f0fed7e94e5fe3de29e23e28e3be5ce8fed5f12f41f64f7bf88f8bf84f72f56f2fefaeb7e7de57e3fe36e39e48e66e95ed8f18f49f6ef87f96f9af95f85f6af44f10ecee90e67e4de41e42e50e6be97ed8f19f4cf72f8cf9bfa0f9bf8cf72f4cf19ed8e97e6be50e42e41e4de67e90ecef10f44f6af85f95f9af96f87f6ef49f18ed8e95e66e48e39e36e3fe57e7deb7efaf2ff56f72f84f8bf88f7bf64f41f12ed5e8fe5ce3be28e23e29e3de5fe94ed7f0ff39f58f6cf75",
  "b6dba6be2c1dc57c8fcc6cfbd2fd60d8fdbdde9e13e3ae60e84ea6ec6ee3efff19f30f46f58f69f77f84f8ef96f9bf9ffa0f9ff9bf96f8ef84f77f69f58f46f30f19effee3ec6ea6e84e60e3ae13de9dbdd8fd60d2fcfbcc6c8fc57c1dbe2ba6b6dba6be2c1dc57c8fcc6cfbd2fd60d8fdbdde9e13e3ae60e84ea6ec6ee3efff19f30f46f58f69f77f84f8ef96f9bf9ffa0f9ff9bf96f8ef84f77f69f58f46f30f19effee3ec6ea6e84e60e3ae13de9dbdd8fd60d2fcfbcc6c8fc57c1dbe2ba6b6dba6be2c1dc57c8fcc6cfbd2fd60d8fdbdde9e13e3ae60e84ea6ec6ee3efff19f30f46f58f69f77f84f8ef96f9bf9ffa0f9ff9bf96f8ef84f77f69f58f46f30f19effee3ec6ea6e84e60e3ae13de9dbdd8fd60d2fcfbcc6c8fc57c1dbe2ba6b6dba6be2c1dc57c8fcc6cfbd2fd60d8fdbdde9e13e3ae60e84ea6ec6ee3efff19f30f46f58f69f77f84f8ef96f9bf9ffa0f9ff9bf96f8ef84f77f69f58f46f30f19effee3ec6ea6e84e60e3ae13de9dbdd8fd60d2fcfbcc6c8fc57c1dbe2ba6",
  "dcedfee31e64e93ebeee6f0af29f45f5df71f82f8ff98f9efa0f9ef99f91f85f74f60f49f2ef0feecec5e9ae6be39e03dcedfee31e64e93ebeee6f0af29f45f5df71f82f8ff98f9efa0f9ef99f91f85f74f60f49f2ef0feecec5e9ae6be39e03dcedfee31e64e93ebeee6f0af29f45f5df71f82f8ff98f9efa0f9ef99f91f85f74f60f49f2ef0feecec5e9ae6be39e03dcedfee31e64e93ebeee6f0af29f45f5df71f82f8ff98f9efa0f9ef99f91f85f74f60f49f2ef0feecec5e9ae6be39e03dcedfee31e64e93ebeee6f0af29f45f5df71f82f8ff98f9efa0f9ef99f91f85f74f60f49f2ef0feecec5e9ae6be39e03dcedfee31e64e93ebeee6f0af29f45f5df71f82f8ff98f9efa0f9ef99f91f85f74f60f49f2ef0feecec5e9ae6be39e03dcedfee31e64e93ebeee6f0af29f45f5df71f82f8ff98f9efa0f9ef99f91f85f74f60f49f2ef0feecec5e9ae6be39e03dcedfee31e64e93ebeee6f0af29f45f5df71f82f8ff98f9efa0f9ef99f91f85f74f60f49f2ef0feecec5e9ae6be39e03",
  "fa0f99f86f64f31ef2eb6e7ee4be1adeddc3d9dd79d59d46d40d48d5ed7fda3dcadf4e21e51e85ebdef9f36f65f84f95f98f8ff79f53f1dedeea2e6be37e07ddadb1d8ad66d48d37d33d3dd55d76d99dc0deae17e47e7beb3eeff2bf57f74f84f86f7cf65f3ef07ec8e8de56e22df2dc6d9dd76d53d34d24d20d2ad41d62d86dacdd6e02e33e66e9eed9f15f43f61f71f75f6cf56f31efcebee83e4ce18de9dbcd93d6dd49d2ad17d12d1ad2fd50d73d99dc3defe1fe52e8aec5f03f33f54f68f6ef68f54f33f03ec5e8ae52e1fdefdc3d99d73d50d2fd1ad12d17d2ad49d6dd93dbcde9e18e4ce83ebeefcf31f56f6cf75f71f61f43f15ed9e9ee66e33e02dd6dacd86d62d41d2ad20d24d34d53d76d9ddc6df2e22e56e8dec8f07f3ef65f7cf86f84f74f57f2beefeb3e7be47e17deadc0d99d76d55d3dd33d37d48d66d8adb1ddae07e37e6bea2edef1df53f79f8ff98f95f84f65f36ef9ebde85e51e21df4dcada3d7fd5ed48d40d46d59d79d9ddc3dede1ae4be7eeb6ef2f31f64f86f99",
  "c4ec57c71ca2cf0d47da5e0be7aef1f4bf7ff9af9ff90f6bf27eb9e46ddcd7ad20cccc89c63c51c50c5fc81cbed12d6cdcde36ea8f1bf64f8df9ff9cf84f54f00e8ae1bdb4d55cfdcadc77c5ac4fc54c6ac96cdfd35d92df6e63ed9f3df77f96fa0f95f74f38ed1e5cdf1d8dd31cdcc94c69c53c4fc5ac78cafd00d59db9e21e91f07f58f86f9cf9ef8bf60f15ea1e30dc8d68d0ecbcc7fc5ec50c51c64c8bcced23d7fde1e4cec0f2df6ef92f9ff99f7df46ee9e73e06da1d43cedca0c70c56c4ec57c71ca2cf0d47da5e0be7aef1f4bf7ff9af9ff90f6bf27eb9e46ddcd7ad20cccc89c63c51c50c5fc81cbed12d6cdcde36ea8f1bf64f8df9ff9cf84f54f00e8ae1bdb4d55cfdcadc77c5ac4fc54c6ac96cdfd35d92df6e63ed9f3df77f96fa0f95f74f38ed1e5cdf1d8dd31cdcc94c69c53c4fc5ac78cafd00d59db9e21e91f07f58f86f9cf9ef8bf60f15ea1e30dc8d68d0ecbcc7fc5ec50c51c64c8bcced23d7fde1e4cec0f2df6ef92f9ff99f7df46ee9e73e06da1d43cedca0c70c56",
  "e31e14dfbde4dcedbcdacd9ed91d88d80d7bd77d76d77d7ad7fd86d8fd9ada8db7dc9ddedf4e0de29e48e69e8deb4edef09f2ff50f6af7ff8ff9af9ffa0f9af90f81f6cf52f32f0cee5ec0e9de7de61e47e2fe1ae08df7de9ddddd4dccdc7dc4dc2dc4dc7dccdd4dddde9df7e08e1ae2fe47e61e7de9dec0ee5f0cf32f52f6cf81f90f9afa0f9ff9af8ff7ff6af50f2ff09edeeb4e8de69e48e29e0ddf4ddedc9db7da8d9ad8fd86d7fd7ad77d76d77d7bd80d88d91d9edacdbcdcede4dfbe14e31e50e71e8eea6ebaec8ed2ed7ed6ed2ec8ebaea6e8ee70e4ee26df8dc9d9dd73d4cd29d08ceaccecb5c9ec89c77c66c58c4bc41c39c32c2ec2bc2ac2bc2dc33c39c42c4dc59c67c78c8aca0cb7cd0cecd0bd2bd4bd67d80d94da5db2dbbdc0dc2dc0dbbdb2da5d94d80d67d4bd2bd0bceccd0cb7ca0c8ac78c67c59c4dc42c39c33c2dc2bc2ac2bc2ec32c39c41c4bc58c66c77c89c9ecb5ccecead08d29d4cd73d9ddc9df8e26e4ee70e8eea6ebaec8ed2ed6ed7ed2ec8ebaea6e8ee71e50",
  "d94da1db1dc3dd7dede06e21e3fe60e84eabed3ef9f1bf39f53f69f7cf8af95f9cf9ff9ff9bf93f87f78f65f4df33f14ef1ed0eb1e94e7be64e4fe3de2de20e14e0be04e00dfddfddffe03e09e11e1be28e35e44e55e66e76e86e94e9fea6ea9eabea9ea6e9fe94e87e77e66e55e44e35e27e1be10e07e01dfddfadfadfde01e07e10e1be28e37e49e5de74e8dea9ec8ee9f0bf2bf46f5df71f80f8df95f99f9af97f90f86f78f66f50f36f19ef8ed2eaae83e5fe3ee1fe03deadd3dbfdadd9dd90d84d7bd74d6fd6cd6bd6cd70d75d7cd86d92da0daddb9dc3dcadcfdd2dd2dd0dccdc6dbddb2da5d95d84d70d5dd4cd3dd30d26d1dd17d13d10d10d12d15d1bd23d2dd39d47d57d6ad7ed96dafdcbdeae0ae28e43e5be70e81e8fe9bea3ea8eaaea9ea5e9de93e85e75e61e4ae30e13df3dd4db7d9dd86d71d5ed4dd3fd32d28d20d1ad16d14d14d16d1ad20d28d33d3fd4dd5ed71d85d97da7db5dc0dcadd1dd5dd8dd8dd5dd1dcadc1db6da8d9ad8ed84d7dd77d73d72d72d75d7ad80d89",
  "fa0f9ef93f7ff62f3df0fedae97e3fdcad2dc6ecf5d63dbde06e42e73e98eb9ed2ee1ee8ee7ee0ed2ebfea8e86e59e21dded8fd30cbbc14b2bb76bc0bfec32c5fc88cb1cd1ce7cf6cfed00cfdcf6ceacdacc5cacc8dc69c3fc0ebd3b8ab28ab6a4eab6b28b8abd3c0ec3fc69c8dcaccc5cdaceacf6cfdd00cfecf6ce7cd1cb1c88c5fc32bfebc0b76b2bc14cbbd30d8fddee21e59e86ea8ebfed2ee0ee7ee8ee1ed2eb9e98e73e42e06dbdd63cf5c6ed2ddcae3fe97edaf0ff3df62f7ff93f9efa0f9ef93f7ff62f3df0fedae97e3fdcad2dc6ecf5d63dbde06e42e73e98eb9ed2ee1ee8ee7ee0ed2ebfea8e86e59e21dded8fd30cbbc14b2bb76bc0bfec32c5fc88cb1cd1ce7cf6cfed00cfdcf6ceacdacc5cacc8dc69c3fc0ebd3b8ab28ab6a4eab6b28b8abd3c0ec3fc69c8dcaccc5cdaceacf6cfdd00cfecf6ce7cd1cb1c88c5fc32bfebc0b76b2bc14cbbd30d8fddee21e59e86ea8ebfed2ee0ee7ee8ee1ed2eb9e98e73e42e06dbdd63cf5c6ed2ddcae3fe97edaf0ff3df62f7ff93f9e",
].map((row) => Float32Array.from(row.match(/.{3}/g), (hex) => parseInt(hex, 16) / 4000));
// An app's hue (OKLab a and b) and its shape.
const APPS = [
  ["spotify", "Spotify", -0.1452, 0.0884, 8],
  ["youtube", "YouTube", 0.1484, 0.083, 8],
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

const N = 256;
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

// ---- One colour at a time: that of the section you are at.

let current = null;
/** The index shows where you are. In a small window a button does, and the list opens above it. */
const index = document.querySelector(".index");
const links = $$(".index__link", index);
const here = index.querySelector(".index__now");
function unfold(open) {
  index.classList.toggle("is-open", open);
  here.setAttribute("aria-expanded", open);
}
function place(section) {
  const link = links.find(({ hash }) => hash === `#${section.id}`);
  links.forEach((one) => (one === link ? one.setAttribute("aria-current", "location") : one.removeAttribute("aria-current")));
  index.classList.toggle("is-away", !link);
  if (!link) return unfold(false);
  here.querySelector("span").textContent = link.textContent;
  here.setAttribute("aria-label", `${link.textContent}, on this page`);
  morphs.get(here.querySelector("path")).become(link.querySelector("path").dataset.shape);
}
here.hidden = false;
here.addEventListener("click", () => unfold(!index.classList.contains("is-open")));
links.forEach((link) => link.addEventListener("click", () => unfold(false)));
addEventListener("pointerdown", (event) => index.contains(event.target) || unfold(false));
index.addEventListener("focusout", (event) => event.relatedTarget && !index.contains(event.relatedTarget) && unfold(false));
index.addEventListener("keydown", (event) => {
  if (event.key !== "Escape" || !index.classList.contains("is-open")) return;
  unfold(false);
  here.focus();
});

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
const sections = $$("section[data-hue]");
/**
 * You are at the middle of the window, but for the two ends of the page: its first section has its colour at the very
 * top, and the last one at the bottom, also in a window so tall that they never get to its middle.
 */
function locate() {
  const half = innerHeight / 2;
  const left = root.scrollHeight - innerHeight - scrollY;
  const line = scrollY < half ? scrollY : left < half ? innerHeight - left : half;
  const at = sections.findLast((section) => section.getBoundingClientRect().top <= line) ?? sections[0];
  if (at === current) return;
  paint(at);
  place(at);
}
addEventListener("scroll", locate, { passive: true });
addEventListener("resize", locate);
locate();

/** A file's text. One that fails is asked for again, twice. */
async function read(path, again = 2) {
  try {
    const response = await fetch(path);
    if (!response.ok) throw new Error(`${path}: ${response.status}`);
    return await response.text();
  } catch (error) {
    if (!again) throw error;
    await new Promise((done) => setTimeout(done, 2000 / again));
    return read(path, again - 1);
  }
}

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

/** Brings a button to the middle of its row, where the row is wider than the screen. */
function centre(button) {
  const row = button.parentElement;
  if (row.scrollWidth > row.clientWidth) row.scrollTo({ left: button.offsetLeft - row.offsetLeft - row.clientWidth / 2 + button.offsetWidth / 2, behavior: motion.on ? "smooth" : "auto" });
}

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
  centre(button);
}
dock.forEach((button) => button.addEventListener("click", () => stage(button)));
arrows(dock, stage);
const next = (list, test) => list[(list.findIndex(test) + 1) % list.length];
new Turns(hero, 3800, () => stage(next(dock, (b) => b.getAttribute("aria-pressed") === "true")));

// ---- The screens: the next one opens over the last out of a shape, behind a wave of its colour.

const galleries = [];
class Gallery {
  constructor(element) {
    this.section = element.closest("section");
    this.screen = element.querySelector(".screen");
    this.shots = $$(".shot", element);
    this.captions = $$(".captions li", element);
    this.tabs = $$("[role=tab]", element);
    this.now = this.shots[0];
    Object.assign(this, { count: 0, beats: 0, seen: false, taken: false, held: false });
    this.tabs.forEach((tab) => tab.addEventListener("click", () => this.choose(tab)));
    arrows(this.tabs, (tab) => this.choose(tab));
    this.run = this.run.bind(this);
    // The screens are made a little before they are seen.
    const near = new IntersectionObserver(([e]) => e.isIntersecting && (near.disconnect(), this.make()), { rootMargin: "80% 0px" });
    near.observe(element);
    new IntersectionObserver(([e]) => ((this.seen = e.isIntersecting), this.wake())).observe(this.screen);
    new IntersectionObserver(([e]) => (this.watched = e.isIntersecting), { threshold: 0.4 }).observe(this.screen);
    setInterval(() => this.beat(), element.dataset.gallery === "savers" ? 4600 : 2500);
    for (const kind of ["pointermove", "click"]) this.screen.addEventListener(kind, (event) => this.point(event));
    this.screen.addEventListener("pointerleave", () => (this.held = false));
    galleries.push(this);
  }
  make() {
    this.shots.forEach((shot) => {
      if (!shot.dataset.scene) return;
      shot.scene = new SCENES[shot.dataset.scene](shot);
      shot.scene.settle();
    });
    this.made = true;
    this.hue();
    this.wake();
  }
  wake() {
    if (!this.made || !this.seen) return;
    if (motion.on) ticker.add(this.run);
    else Promise.resolve(this.now.scene?.ready).then(() => this.now.scene?.settle());
  }
  run(seconds) {
    if (!this.seen || !motion.on) return false;
    this.now.scene?.step(seconds);
    this.last?.scene?.step(seconds);
  }
  hue() {
    const [a, b] = this.now.scene?.hueOf() ?? this.now.dataset.hue.split(" ");
    recolour(this.section, `${a} ${b}`);
  }
  /** The screen does its next thing; after two, the next screen comes, unless someone has chosen this one. */
  async beat() {
    if (!this.made || !this.watched || !motion.on || document.hidden || this.held || this.last) return;
    if (!this.taken && this.beats >= 2) return this.go(next(this.tabs, (tab) => tab.getAttribute("aria-selected") === "true"));
    this.beats++;
    await this.now.scene?.beat();
    this.hue();
  }
  /** An app pointed at takes the focus, as with the remote. */
  point(event) {
    if (event.type === "pointermove" && event.pointerType !== "mouse") return;
    const scene = this.now.scene;
    const box = this.screen.getBoundingClientRect();
    const at = scene?.hit(((event.clientX - box.left) / box.width) * 1920, ((event.clientY - box.top) / box.height) * 1080) ?? -1;
    this.held = at >= 0;
    this.screen.style.cursor = at >= 0 ? "pointer" : "";
    if (at < 0 || at === scene.at) return;
    scene.go(at);
    if (!motion.on) scene.settle();
    this.hue();
  }
  choose(tab) {
    this.taken = true;
    this.go(tab, true);
  }
  mark(key) {
    this.beats = 0;
    this.tabs.forEach((tab) => {
      const on = tab.dataset.show === key;
      tab.setAttribute("aria-selected", on);
      tab.tabIndex = on ? 0 : -1;
      if (!on) return;
      this.screen.setAttribute("aria-labelledby", tab.id);
      centre(tab);
    });
    this.captions.forEach((caption) => caption.classList.toggle("is-on", caption.dataset.of === key));
  }
  async go(tab, pressed) {
    if (!this.made) return;
    const key = tab.dataset.show;
    const shot = this.shots.find((one) => one.dataset.of === key);
    // The backgrounds share one screen, which changes what is behind its apps.
    if (!shot) {
      this.mark(key);
      return this.now.scene.choose(key);
    }
    if (shot === this.now) return;
    this.finish?.();
    const id = ++this.count;
    this.mark(key);
    // A photo that is still coming would open as a hole.
    await shot.scene?.ready;
    if (id !== this.count) return;
    const last = this.now;
    this.now = shot;
    this.hue();
    if (!motion.on) {
      last.classList.remove("is-on");
      shot.classList.add("is-on");
      shot.scene?.settle();
      return;
    }
    this.last = last;
    const box = this.screen.getBoundingClientRect();
    const from = pressed && tab.getBoundingClientRect();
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
      this.last = this.finish = null;
    };
    step(0);
    ticker.add(step);
  }
}

// ---- The launcher's own backgrounds: the same shaders as on the TV, with what BackgroundRenderer gives them.

/** Colours as the launcher mixes them for a background: the app's, and two a little before and after it in hue. */
function tint(hex) {
  const [r, g, b] = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255);
  const most = Math.max(r, g, b);
  const range = most - Math.min(r, g, b);
  const light = most - range / 2;
  const hue = 60 * (!range ? 0 : most === r ? ((g - b) / range + 6) % 6 : most === g ? (b - r) / range + 2 : (r - g) / range + 4);
  const chroma = range;
  const from = (degrees) => {
    const at = (((degrees % 360) + 360) % 360) / 60;
    const x = chroma * (1 - Math.abs((at % 2) - 1));
    const rgb = [[chroma, x, 0], [x, chroma, 0], [0, chroma, x], [0, x, chroma], [x, 0, chroma], [chroma, 0, x]][Math.floor(at) % 6];
    return rgb.map((c) => c + light - chroma / 2);
  };
  return [from(hue), from(hue - 30), from(hue + 25)].flat();
}

class Backdrop {
  static UNIFORMS = ["uRes", "uTime", "uC1", "uC2", "uC3", "uFocus", "uPulse", "uGain", "uShapes", "uFrom", "uTo", "uSince", "uCount"];
  static SHAPED = ["mosaic", "badges", "rings", "shape"];
  /** How long a shape takes to turn into another, over the whole screen; a new app waits for it, so no shape ever jumps. */
  static CHANGE = 1.2;

  constructor(canvas) {
    this.canvas = canvas;
    this.gl = canvas.getContext("webgl", { alpha: false, antialias: false, depth: false });
    this.programs = {};
    this.sources = {};
    this.time = 40;
    this.pulse = 100;
    this.since = 100;
    this.count = 0;
    this.from = this.to = this.wanted = 4;
    this.focus = null;
    this.wantedFocus = [0, -2];
    this.colours = this.wantedColours = this.lastColours = tint("#7b5cff");
    this.faded = 1;
    this.detail = 1;
    this.slow = 0;
  }

  source(name) {
    return (this.sources[name] ??= read(`shaders/${name}`).catch((error) => {
      delete this.sources[name];
      throw error;
    }));
  }

  async program(kind) {
    const gl = this.gl;
    const files = ["common.glsl", ...(Backdrop.SHAPED.includes(kind) ? ["shapes.glsl"] : []), `${kind}.frag`];
    const fragment = (await Promise.all(files.map((file) => this.source(file)))).join("\n");
    if (this.programs[kind]) return this.programs[kind];
    const program = gl.createProgram();
    for (const [type, text] of [[gl.VERTEX_SHADER, "attribute vec2 a; void main(){ gl_Position = vec4(a, 0.0, 1.0); }"], [gl.FRAGMENT_SHADER, fragment]]) {
      const shader = gl.createShader(type);
      gl.shaderSource(shader, text);
      gl.compileShader(shader);
      gl.attachShader(program, shader);
    }
    gl.bindAttribLocation(program, 0, "a");
    gl.linkProgram(program);
    if (!gl.getProgramParameter(program, gl.LINK_STATUS)) throw new Error(`${kind}: ${gl.getAttachedShaders(program).map((s) => gl.getShaderInfoLog(s)).join(" ")}`);
    const at = Object.fromEntries(Backdrop.UNIFORMS.map((name) => [name, gl.getUniformLocation(program, name)]));
    return (this.programs[kind] = { program, at });
  }

  /** The shapes as a texture, a row for each: how far the edge is in 512 directions, in two bytes, and the next one's. */
  prepare() {
    const gl = this.gl;
    const smooth = (row, i) => {
      const at = Math.floor(i / 2);
      const t = (i % 2) / 2;
      const [a, b, c, d] = [-1, 0, 1, 2].map((k) => row[(at + k + N) % N]);
      return clamp(b + 0.5 * t * (c - a + t * (2 * a - 5 * b + 4 * c - d + t * (3 * (b - c) + d - a))), 0, 1);
    };
    const bytes = new Uint8Array(512 * 16 * 4);
    SHAPES.forEach((row, y) => {
      for (let i = 0; i < 512; i++) {
        [smooth(row, i), smooth(row, (i + 1) % 512)].forEach((r, k) => {
          const value = Math.round(r * 65535);
          bytes[(y * 512 + i) * 4 + k * 2] = value >> 8;
          bytes[(y * 512 + i) * 4 + k * 2 + 1] = value & 255;
        });
      }
    });
    gl.bindTexture(gl.TEXTURE_2D, gl.createTexture());
    for (const filter of [gl.TEXTURE_MIN_FILTER, gl.TEXTURE_MAG_FILTER]) gl.texParameteri(gl.TEXTURE_2D, filter, gl.NEAREST);
    for (const wrap of [gl.TEXTURE_WRAP_S, gl.TEXTURE_WRAP_T]) gl.texParameteri(gl.TEXTURE_2D, wrap, gl.CLAMP_TO_EDGE);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, 512, 16, 0, gl.RGBA, gl.UNSIGNED_BYTE, bytes);
    gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);
    gl.enableVertexAttribArray(0);
    gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
  }

  async show(kind) {
    this.current = await this.program(kind);
    this.kind = kind;
  }

  /** Another app: its colour fades in, its shape comes once the change before is over, and Matrix's ripple starts. */
  follow(app, shape, focus) {
    this.lastColours = this.colours;
    this.wantedColours = tint(app);
    this.faded = 0;
    this.wanted = shape;
    this.wantedFocus = focus;
    this.pulse = 0;
  }

  step(seconds) {
    this.time += seconds;
    this.pulse = Math.min(100, this.pulse + seconds);
    this.since = Math.min(100, this.since + seconds);
    if (this.wanted !== this.to && this.since >= Backdrop.CHANGE) {
      this.from = this.to;
      this.to = this.wanted;
      this.since = 0;
      this.count++;
    }
    this.faded = Math.min(1, this.faded + seconds / 0.6);
    this.colours = this.wantedColours.map((c, i) => this.lastColours[i] + (c - this.lastColours[i]) * this.faded);
    const pull = 1 - Math.exp(-seconds * 5);
    this.focus = this.focus ? this.focus.map((x, i) => x + (this.wantedFocus[i] - x) * pull) : this.wantedFocus;
  }

  /** All at once, for a page that does not move. */
  settle() {
    this.colours = this.lastColours = this.wantedColours;
    this.from = this.to = this.wanted;
    this.since = this.pulse = 100;
    this.focus = this.wantedFocus;
  }

  draw() {
    if (!this.current) return;
    const { gl, canvas } = this;
    const { program, at } = this.current;
    // The soft ones need no more: the launcher too draws them at half the screen's size.
    const scale = Math.min(devicePixelRatio, 2) * this.detail * ({ aurora: 0.5, nebula: 0.6 }[this.kind] ?? 1);
    const width = Math.round(canvas.clientWidth * scale);
    const height = Math.round(canvas.clientHeight * scale);
    if (canvas.width !== width || canvas.height !== height) Object.assign(canvas, { width, height });
    gl.viewport(0, 0, width, height);
    gl.useProgram(program);
    gl.uniform2f(at.uRes, width, height);
    gl.uniform1f(at.uTime, this.time);
    ["uC1", "uC2", "uC3"].forEach((name, i) => gl.uniform3fv(at[name], this.colours.slice(i * 3, i * 3 + 3)));
    gl.uniform2fv(at.uFocus, this.focus ?? this.wantedFocus);
    gl.uniform1f(at.uPulse, this.pulse);
    gl.uniform1f(at.uGain, 0.8); // the launcher's medium intensity
    gl.uniform1i(at.uShapes, 0);
    gl.uniform1f(at.uFrom, this.from);
    gl.uniform1f(at.uTo, this.to);
    gl.uniform1f(at.uSince, this.since);
    gl.uniform1f(at.uCount, this.count);
    gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
  }

  /** A computer that cannot keep up gets fewer pixels, not fewer frames. */
  watch(seconds) {
    this.slow = seconds > 0.024 ? this.slow + 1 : Math.max(0, this.slow - 0.5);
    if (this.slow > 24 && this.detail > 0.4) {
      this.detail *= 0.75;
      this.slow = 0;
    }
  }
}

$$("[data-gallery]").forEach((element) => new Gallery(element));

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
  const box = mosaic.getBoundingClientRect();
  const copy = mosaic.nextElementSibling.getBoundingClientRect();
  const padding = parseFloat(getComputedStyle(mosaic.parentElement).paddingLeft);
  field.words = { left: padding, right: padding + copy.width - box.left };
  field.cells = Array.from({ length: columns * (Math.ceil(height / size) + 1) }, (_, i) => {
    const column = i % columns;
    const row = Math.floor(i / columns);
    const app = APPS[(column * 3 + row * 7) % APPS.length];
    return { x: (column + 0.5) * size, y: (row + 0.5) * size, app, glow: 0, turn: column + row, shape: (column * 2 + row * 3) % 12, radii: SHAPES[(column * 2 + row * 3) % 12].slice() };
  });
  if (!motion.on) draw(0);
}

/** The same outline straight onto a canvas, from one point in four: enough for a small shape, and there are many. */
function trace(canvas, radii, size, x, y, turn) {
  const c = Math.cos(turn) * size;
  const s = Math.sin(turn) * size;
  let lastX = x + radii[N - 4] * (COS[N - 4] * c - SIN[N - 4] * s);
  let lastY = y + radii[N - 4] * (COS[N - 4] * s + SIN[N - 4] * c);
  canvas.beginPath();
  for (let i = 0; i <= N; i += 4) {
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
  const { width, height, size, light, pointer, words } = field;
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
    // It stays dark behind the words, and has its light beside them.
    const beside = Math.max((words.left - cell.x) / size - 1.4, (cell.x - words.right) / size);
    const behind = narrow ? clamp(1.25 - cell.y / (height * 0.5), 0, 1) : clamp((beside + 1.6) / 4, 0, 1);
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
read("assets/glyphs-v2.svg")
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
    galleries.forEach((gallery) => gallery.shots.forEach((shot) => shot.scene?.tell()));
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
  galleries.forEach((gallery) => gallery.wake());
};
button.hidden = false;
button.addEventListener("click", () => {
  motion.on = !motion.on;
  apply();
});
apply();

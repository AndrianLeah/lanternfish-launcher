// The page of a report: shows what the link has, and helps to send it. Nothing goes anywhere but by the visitor's hand.
import { isCrash, issueAddress, whole } from "./message-v1.js";
import { canUnpack, unpack } from "./unpack-v1.js";

const find = (selector) => document.querySelector(selector);

const main = find("main");
const title = find("h1");
const lead = find(".lead-in");
const field = find("textarea");
const issue = find(".issue");
const share = find(".share");
const copy = find(".copy");
const lines = find(".lines");
const more = find(".more");
const status = find('[role="status"]');
const byHand = find(".by-hand"); // Shows only where this browser keeps the clipboard from the page.

const FORM = issue.href;
const FIRST_LINES = 3; // on a phone
const WIDE_LINES = 15; // where the report has its own column
const SAYS_COPIED = 3000; // milliseconds

const CRASH = {
  title: "Crash report",
  lead: ["Made by Lanternfish Launcher on a TV.", "It goes nowhere until you send it."],
  ask: "What were you doing?",
  hint: "You can leave this empty",
};
const PROBLEM = {
  title: "Report a problem",
  lead: ["Write it down, then send it with a few facts from the TV."],
  ask: "What is wrong?",
  hint: "Write it here",
};
const NONE = ["This link came without its report.", "Scan the code on the TV again, or ask for the whole link."];
const OLD = ["This browser is too old to read the report.", "Open the link in another one."];
const UNLOADED = ["This page did not load completely.", "Check the connection, then reload it."];
const COPIED = "Copied";
const REFUSED = "This browser doesn’t let the page copy. The report is selected: copy it by hand.";
const PASTE = "Paste the report here. If nothing was copied, copy it from its page first.";

let report = null;
let copied = 0; // The timer that takes "Copied" back.

const written = () => field.value.trim();

/** Gives the link to GitHub its address, and says whether all of the report is in it. */
function addressIssue() {
  const { address, fits } = issueAddress(FORM, report, written(), PASTE);
  issue.href = address;
  return fits;
}

// ---- the ways to send it

/** Without a crash there is nothing to send until something is written. */
function asksFirst() {
  if (isCrash(report) || written()) return false;
  field.focus();
  return true;
}

async function toClipboard(text) {
  try {
    await navigator.clipboard.writeText(text);
    return true;
  } catch {
    return asChosen(text);
  }
}

/** The browser inside another app often keeps the clipboard from a page, but not from who copies what is chosen. */
function asChosen(text) {
  const { activeElement } = document;
  const holder = document.createElement("textarea");
  holder.className = "visually-hidden";
  holder.readOnly = true; // Or a phone would bring up its keyboard.
  holder.value = text;
  document.body.append(holder);
  holder.select();
  const done = document.execCommand("copy");
  holder.remove();
  activeElement?.focus();
  return done;
}

function sayCopied(is) {
  clearTimeout(copied);
  copy.classList.toggle("done", is);
  status.classList.add("visually-hidden");
  status.textContent = is ? COPIED : "";
  if (is) copied = setTimeout(sayCopied, SAYS_COPIED, false);
}

/** Copies what is sent; where the browser doesn't let it, all of it is there and chosen, to be copied by hand. */
async function copyAll() {
  const text = whole(report, written());
  putAway();
  if (await toClipboard(text)) return true;
  status.classList.remove("visually-hidden");
  status.textContent = REFUSED;
  byHand.value = text;
  byHand.hidden = false;
  byHand.select();
  return false;
}

/** What was to be copied by hand is no longer what is sent, or needn't be. */
function putAway() {
  byHand.hidden = true;
  sayCopied(false);
}

issue.addEventListener("click", async (event) => {
  if (asksFirst()) {
    event.preventDefault();
  } else if (!addressIssue() && byHand.hidden) { // Once it shows, it has been copied by hand, and the form opens.
    event.preventDefault();
    if (await copyAll()) location.assign(issue.href);
  }
});

copy.addEventListener("click", async () => {
  if (!asksFirst() && await copyAll()) sayCopied(true);
});

share.hidden = !navigator.share;
share.addEventListener("click", () => {
  if (!asksFirst()) navigator.share({ text: whole(report, written()) }).catch(() => {}); // It can be left without choosing an app.
});

field.addEventListener("input", () => {
  putAway();
  addressIssue();
});

more.addEventListener("click", () => showLines(!lines.classList.contains("all")));

// ---- what shows

function showLines(all) {
  lines.classList.toggle("all", all);
  more.setAttribute("aria-expanded", all);
  more.textContent = all ? "Show less" : `Show all ${report.lines.length} lines`;
}

/** "32-bit" stays on one line: a mark that doesn't show keeps what is around it together. */
const kept = (text) => text.replaceAll("-", "-\u2060");

const element = (tag, text) => Object.assign(document.createElement(tag), { textContent: text });

const showLead = (sentences) => lead.replaceChildren(...sentences.map((sentence) => element("span", sentence)));

/** The version is named as the launcher is, and the page calls it a version. */
const nameAndSaid = ([name, said], i) => (i === 0 ? ["Version", `${name} ${said}`] : [name, said]);

function showReport() {
  const words = isCrash(report) ? CRASH : PROBLEM;
  title.textContent = words.title;
  showLead(words.lead);
  find("label").textContent = words.ask;
  field.placeholder = words.hint;
  find("dl").replaceChildren(...report.facts.map(nameAndSaid).flatMap(([name, said]) => [element("dt", name), element("dd", kept(said))]));
  find("hr").hidden = lines.hidden = !isCrash(report);
  more.hidden = report.lines.length <= FIRST_LINES;
  more.classList.toggle("on-phones", report.lines.length <= WIDE_LINES);
  const under = (from, to) => report.lines.slice(from, to).map((line) => `\n${line}`).join("");
  find(".first").textContent = report.lines.slice(0, FIRST_LINES).join("\n");
  find(".wide").textContent = under(FIRST_LINES, WIDE_LINES);
  find(".rest").textContent = under(WIDE_LINES);
  showLines(false);
  putAway();
  addressIssue();
  main.dataset.shows = "report";
}

function showNothing(why) {
  title.textContent = "No report here";
  showLead(why);
  main.dataset.shows = "nothing";
}

/** The words of a version, which the page already asks for as it loads. */
async function wordsOf(version) {
  const link = find(`link[data-words="${version}"]`);
  if (!link) return null;
  const answer = await fetch(link.href);
  if (!answer.ok) throw new Error(`${link.href}: ${answer.status}`);
  return new Uint8Array(await answer.arrayBuffer());
}

async function show() {
  const { hash } = location;
  let found = null;
  let why = OLD;
  if (canUnpack()) {
    try {
      found = await unpack(hash, wordsOf);
      why = NONE;
    } catch {
      why = UNLOADED;
    }
  }
  if (hash !== location.hash) return; // Another link came meanwhile.
  report = found;
  if (report) showReport();
  else showNothing(why);
  document.title = `${title.textContent} | Lanternfish Launcher`;
}

addEventListener("hashchange", show);
show();

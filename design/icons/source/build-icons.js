// Builds the Lanternfish Launcher icon set in the open VectorCraft document: one 24 x 24 artboard per icon
// (6 per row, 48 pt apart), every icon a single filled black shape on a 2 px keyline (content in 2..22).
// Strokes are drawn with round caps and joins, outlined and united, so corners and ends stay round.
// System icons follow Material's shapes (Apache 2.0), the rest are drawn here.
// Run with script.run {path}; artboard names are the file names the export uses.

var BLACK = '#000000';
var COLS = 6, STEP = 48;

function origin(i) { return [(i % COLS) * STEP, Math.floor(i / COLS) * STEP]; }
function fmt(v) { return String(Math.round(v * 10000) / 10000); }

// Scale SVG path data by k, then move it by (tx, ty); arc flags and rotations stay as they are.
function transformPath(d, k, tx, ty) {
  var tokens = d.match(/[MmLlHhVvCcSsQqTtAaZz]|-?(?:\d+\.?\d*|\.\d+)(?:e-?\d+)?/g);
  var out = [], cmd = 'M', argi = 0, i = 0;
  while (i < tokens.length) {
    var t = tokens[i];
    if (/^[A-Za-z]$/.test(t)) { cmd = t; argi = 0; out.push(t); i++; continue; }
    var abs = cmd === cmd.toUpperCase(), C = cmd.toUpperCase(), v;
    if (C === 'A') {
      var pos = argi % 7;
      if (pos === 3 || pos === 4) {           // flags may be glued to what follows: "01-1"
        out.push(t.charAt(0));
        var rest = t.substring(1);
        argi++;
        if (rest.length) { tokens[i] = rest; } else { i++; }
        continue;
      }
      if (pos === 2) { out.push(t); argi++; i++; continue; }
      v = parseFloat(t) * k;
      if (abs && pos === 5) v += tx;
      if (abs && pos === 6) v += ty;
    } else {
      v = parseFloat(t) * k;
      if (abs) {
        if (C === 'H') v += tx;
        else if (C === 'V') v += ty;
        else v += (argi % 2 === 0) ? tx : ty;
      }
    }
    out.push(fmt(v)); argi++; i++;
  }
  return out.join(' ');
}

function rr(x, y, w, h, r) {
  return 'M' + (x + r) + ' ' + y + ' H' + (x + w - r) + ' A' + r + ' ' + r + ' 0 0 1 ' + (x + w) + ' ' + (y + r) +
    ' V' + (y + h - r) + ' A' + r + ' ' + r + ' 0 0 1 ' + (x + w - r) + ' ' + (y + h) + ' H' + (x + r) +
    ' A' + r + ' ' + r + ' 0 0 1 ' + x + ' ' + (y + h - r) + ' V' + (y + r) + ' A' + r + ' ' + r + ' 0 0 1 ' + (x + r) + ' ' + y + ' Z';
}
function circle(cx, cy, r) {
  return 'M' + (cx - r) + ' ' + cy + ' A' + r + ' ' + r + ' 0 1 0 ' + (cx + r) + ' ' + cy +
    ' A' + r + ' ' + r + ' 0 1 0 ' + (cx - r) + ' ' + cy + ' Z';
}
function fill(d) { return { d: d }; }
function line(d, w) { return { d: d, stroke: w }; }
function rounded(d, w) { return { d: d, stroke: w, fill: true }; }   // a filled shape with round corners

function create(i, p) {
  var o = origin(i);
  var id = vc.run('path.create', { d: transformPath(p.d, 1, o[0], o[1]) }).id;
  if (p.stroke) {
    vc.run('paint.setFill', p.fill ? { ids: [id], objectOnly: true, color: BLACK } : { ids: [id], objectOnly: true, none: true });
    vc.run('paint.setStroke', { ids: [id], objectOnly: true, color: BLACK });
    vc.run('stroke.set', { ids: [id], objectOnly: true, weight: p.stroke, cap: 'round', join: 'round' });
  } else {
    vc.run('paint.setFill', { ids: [id], objectOnly: true, color: BLACK });
    vc.run('paint.setStroke', { ids: [id], objectOnly: true, none: true });
  }
  return { id: id, stroked: !!p.stroke };
}

// Draw the parts, outline their strokes and unite them into one shape.
function merge(i, parts) {
  var ids = [], stroked = false;
  for (var n = 0; n < parts.length; n++) {
    var m = create(i, parts[n]);
    if (m.stroked) {
      stroked = true;
      vc.run('select.set', { ids: [m.id] });
      ids = ids.concat(vc.run('object.path.outlineStroke', {}).ids);
    } else {
      ids.push(m.id);
    }
  }
  if (ids.length === 1 && !stroked) return ids[0];
  return vc.run('object.pathfinder.unite', { ids: ids }).ids[0];
}

var names = [];
function icon(i, name, add, cut, add2) {
  var shape = merge(i, add);
  if (cut) {
    var cutter = merge(i, cut);
    shape = vc.run('object.pathfinder.minusFront', { ids: [shape, cutter] }).ids[0];
  }
  if (add2) {
    var extra = merge(i, add2);
    shape = vc.run('object.pathfinder.unite', { ids: [shape, extra] }).ids[0];
  }
  names.push({ index: i, name: name });
}

// ---------------------------------------------------------------------------------------- system
var apps = [];
[2.8, 9.4, 16].forEach(function (y) { [2.8, 9.4, 16].forEach(function (x) { apps.push(fill(rr(x, y, 5.2, 5.2, 1.6))); }); });
icon(0, 'ui_apps', apps);
icon(1, 'ui_settings', [fill('M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58a.49.49 0 0 0 .12-.61l-1.92-3.32a.49.49 0 0 0-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54a.48.48 0 0 0-.48-.41h-3.84c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96a.49.49 0 0 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58a.49.49 0 0 0-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32c.12-.22.07-.47-.12-.61zM12 15.6A3.6 3.6 0 1 1 12 8.4a3.6 3.6 0 0 1 0 7.2z')]);
var star = [];
for (var s = 0; s < 10; s++) {
  var a = (-90 + s * 36) * Math.PI / 180, rad = s % 2 === 0 ? 9.2 : 4.3;
  star.push(fmt(12 + rad * Math.cos(a)) + ' ' + fmt(12.6 + rad * Math.sin(a)));
}
icon(2, 'ui_star', [rounded('M' + star.join(' L') + ' Z', 2.2)]);
icon(3, 'ui_info', [fill(circle(12, 12, 10))], [fill(rr(10.75, 10.4, 2.5, 7.2, 1.25)), fill(circle(12, 7.3, 1.45))]);
icon(4, 'ui_trash', [fill(rr(3.5, 5.2, 17, 2.4, 1.2)), fill(rr(5.5, 9.2, 13, 12.1, 2.6)),
  line('M9.6 5.2 V4.3 A1.4 1.4 0 0 1 11 2.9 H13 A1.4 1.4 0 0 1 14.4 4.3 V5.2', 1.8)],
  [fill(rr(9.2, 11.6, 1.8, 7.2, 0.9)), fill(rr(13, 11.6, 1.8, 7.2, 0.9))]);
icon(5, 'ui_plus', [line('M12 4.3 V19.7 M4.3 12 H19.7', 2.6)]);
icon(6, 'ui_move', [line('M3.8 8 H19.6 M15.6 4.2 L19.6 8 L15.6 11.8', 2.4), line('M20.2 16 H4.4 M8.4 12.2 L4.4 16 L8.4 19.8', 2.4)]);
icon(7, 'ui_remove', [fill(circle(12, 12, 10))], [fill(rr(6.5, 10.75, 11, 2.5, 1.25))]);

// The launcher's own icon: Marea, the lanternfish two beams of light make as they cross, in one colour
// (design/marea/launcher-mask.vectorcraft): the beams' outline, its tails off to the bottom left, the belly solid and
// the eye cut out of the head.
icon(8, 'launcher', [fill('M2.5711,17.3323c1.8708,-1.1143 2.9437,-2.6029 3.9895,-4.2266c-1.2653,-0.7773 -2.6491,-2.1686 -4.5606,-3.4988v-4.7706c0,-0.0299 0.0002,-0.0597 0.0007,-0.0895c2.4587,2.8553 4.3481,4.5642 6.5502,5.3809c0.6882,-0.9109 1.4997,-1.8199 2.5532,-2.6902c-0.289,-0.4335 -0.6864,-0.7225 -1.1922,-0.8671c0.9393,-1.4884 2.3483,-2.1387 4.2269,-1.9509c2.7457,-1.5896 5.3468,-1.5896 7.8035,0c0.289,1.5896 -0.5058,3.2514 -2.3844,4.9855c-2.5323,2.3212 -6.708,4.2316 -10.9272,4.1312c-0.749,1.2619 -1.3462,3.5407 -1.7916,6.8363c-1.8881,-0.3297 -3.4651,-1.5642 -4.2678,-3.2403z')],
  [fill(circle(18.0405, 5.9202, 1.2464))]);

// ------------------------------------------------------------------------------ settings
icon(9, 'ui_chevron', [line('M8.15 4.3 L15.85 12 L8.15 19.7', 2.6)]);
icon(10, 'ui_home', [rounded('M12 3.2 L20.8 10.4 L20.8 20.8 L3.2 20.8 L3.2 10.4 Z', 2)], [fill(rr(10, 14.2, 4, 9.2, 1.4))]);
icon(11, 'ui_image', [fill(rr(2.5, 3.5, 19, 17, 3.2))],
  [rounded('M6.2 16.8 L10 11.6 L12.9 15 L14.9 12.8 L17.8 16.8 Z', 1.2), fill(circle(15.8, 8, 1.7))]);
icon(12, 'ui_sparkle', [fill('M12 2.5 C12.9 7.6 16.4 11.1 21.5 12 C16.4 12.9 12.9 16.4 12 21.5 C11.1 16.4 7.6 12.9 2.5 12 C7.6 11.1 11.1 7.6 12 2.5 Z')]);

// A speech bubble with an exclamation mark: a problem to report.
icon(13, 'ui_report', [fill('M6.6 2.6 L17.4 2.6 C19.94 2.6 22 4.66 22 7.2 L22 13.4 C22 15.94 19.94 18 17.4 18 L12.6 18 L8.3 21.5 C7.65 22.03 6.7 21.57 6.7 20.73 L6.7 18 L6.6 18 C4.06 18 2 15.94 2 13.4 L2 7.2 C2 4.66 4.06 2.6 6.6 2.6 Z')], [fill(rr(10.75, 5.4, 2.5, 6.3, 1.25)), fill(circle(12, 14.1, 1.35))]);

vc.run('artboard.setProps', { artboards: names });
vc.log(names.length + ' icons');

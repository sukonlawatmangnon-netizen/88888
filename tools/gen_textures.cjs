// สร้างเท็กซ์เจอร์ทั้งหมดของมอดด้วย Node (ไม่ต้องติดตั้งไลบรารี):  node tools/gen_textures.js
// อยากได้ภาพสวยกว่านี้ ให้วาดทับไฟล์ใน src/main/resources/assets/greatone/textures/ ได้เลย (ขนาดเท่าเดิม)
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');

const OUT = path.join(__dirname, '..', 'src', 'main', 'resources', 'assets', 'greatone', 'textures');

// ---------------------------------------------------------------- PNG encoder
const crcTable = (() => {
  const t = new Uint32Array(256);
  for (let n = 0; n < 256; n++) {
    let c = n;
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    t[n] = c >>> 0;
  }
  return t;
})();
function crc32(buf) {
  let c = 0xffffffff;
  for (let i = 0; i < buf.length; i++) c = crcTable[(c ^ buf[i]) & 0xff] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
}
function chunk(type, data) {
  const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
  const td = Buffer.concat([Buffer.from(type), data]);
  const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(td));
  return Buffer.concat([len, td, crc]);
}
function writePNG(file, w, h, rgba) {
  const raw = Buffer.alloc((w * 4 + 1) * h);
  for (let y = 0; y < h; y++) {
    raw[y * (w * 4 + 1)] = 0;
    rgba.copy(raw, y * (w * 4 + 1) + 1, y * w * 4, (y + 1) * w * 4);
  }
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(w, 0); ihdr.writeUInt32BE(h, 4);
  ihdr[8] = 8; ihdr[9] = 6; ihdr[10] = 0; ihdr[11] = 0; ihdr[12] = 0;
  const png = Buffer.concat([
    Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]),
    chunk('IHDR', ihdr), chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0)),
  ]);
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, png);
}

// ---------------------------------------------------------------- canvas helpers
class Canvas {
  constructor(w, h) { this.w = w; this.h = h; this.d = Buffer.alloc(w * h * 4); }
  set(x, y, c) {
    if (x < 0 || y < 0 || x >= this.w || y >= this.h) return;
    const i = (y * this.w + x) * 4;
    this.d[i] = c[0]; this.d[i + 1] = c[1]; this.d[i + 2] = c[2]; this.d[i + 3] = c[3] === undefined ? 255 : c[3];
  }
  get(x, y) {
    if (x < 0 || y < 0 || x >= this.w || y >= this.h) return null;
    const i = (y * this.w + x) * 4;
    return this.d[i + 3] ? [this.d[i], this.d[i + 1], this.d[i + 2], this.d[i + 3]] : null;
  }
  rect(x0, y0, x1, y1, fn) {
    for (let y = y0; y < y1; y++) for (let x = x0; x < x1; x++) this.set(x, y, fn(x, y));
  }
  save(rel) { writePNG(path.join(OUT, rel), this.w, this.h, this.d); }
}

let seed = 1337;
function rnd() { seed = (seed * 1664525 + 1013904223) >>> 0; return seed / 4294967296; }
const clamp = (v) => Math.max(0, Math.min(255, Math.round(v)));
const mix = (a, b, t) => [clamp(a[0] + (b[0] - a[0]) * t), clamp(a[1] + (b[1] - a[1]) * t), clamp(a[2] + (b[2] - a[2]) * t), 255];
const hex = (h) => [(h >> 16) & 255, (h >> 8) & 255, h & 255, 255];
const shade = (c, k) => [clamp(c[0] * k), clamp(c[1] * k), clamp(c[2] * k), c[3] === undefined ? 255 : c[3]];

// ---------------------------------------------------------------- boss skin 256x256
function bossSkin() {
  const c = new Canvas(256, 256);
  // ขน: เส้นขนแนวตั้ง สีเทาอบอุ่น
  const base = hex(0x8c8a82), dark = hex(0x45433f), light = hex(0xcfcabd);
  const strand = [];
  for (let x = 0; x < 256; x++) strand.push(rnd());
  c.rect(0, 0, 256, 196, (x, y) => {
    const s = strand[(x * 7 + (y >> 3) * 13) % 256];
    const wave = Math.sin(y * 0.35 + x * 0.9) * 0.5 + 0.5;
    let col = mix(dark, base, 0.35 + s * 0.65);
    if (rnd() < 0.10 + wave * 0.08) col = mix(col, light, 0.5 + rnd() * 0.4);
    if (rnd() < 0.05) col = shade(col, 0.55);
    return col;
  });
  // ตา (ขาวเรือง) + รอยแดงบนหน้าผาก
  c.rect(0, 196, 16, 212, (x, y) => (x > 1 && x < 15 && y > 197 && y < 211 ? hex(0xfff8e0) : hex(0xcfcabd)));
  c.rect(16, 196, 32, 212, () => hex(0xc00018));
  // กระดูก/เขา: ลายวงปี
  const bone = hex(0xd8cdb0), boneD = hex(0x6d6149);
  c.rect(40, 196, 256, 230, (x, y) => {
    const ring = Math.sin((y - 196) * 1.1 + Math.sin(x * 0.3) * 1.4) * 0.5 + 0.5;
    let col = mix(boneD, bone, 0.35 + ring * 0.6);
    if (rnd() < 0.08) col = shade(col, 0.7);
    return col;
  });
  // เกราะดำ + เส้นพลังม่วง
  const stone = hex(0x1d1b24);
  c.rect(40, 230, 256, 256, (x, y) => {
    let col = mix(stone, hex(0x383445), rnd() * 0.8);
    const vein = Math.sin(x * 0.55 + Math.sin(y * 0.4) * 2.2);
    if (vein > 0.93) col = hex(0x9a4dff);
    else if (vein > 0.86) col = mix(col, hex(0x6a2fcc), 0.7);
    return col;
  });
  c.save('entity/forgotten_one.png');
}

function eyesTex(name, col) {
  const c = new Canvas(256, 256); // โปร่งใสทั้งหมด ยกเว้นตา (additive)
  c.rect(0, 196, 16, 212, (x, y) => (x > 1 && x < 15 && y > 197 && y < 211 ? col : [0, 0, 0, 0]));
  c.rect(16, 196, 32, 212, () => hex(0xff1030));
  c.save('entity/' + name);
}

// ---------------------------------------------------------------- item icons 16x16
function outline(c, col) {
  const pts = [];
  for (let y = 0; y < c.h; y++) for (let x = 0; x < c.w; x++) {
    if (c.get(x, y)) continue;
    for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) {
      if (c.get(x + dx, y + dy)) { pts.push([x, y]); dy = 2; break; }
    }
  }
  pts.forEach(([x, y]) => c.set(x, y, col));
}

function sword(name, pal) {
  const c = new Canvas(16, 16);
  for (let i = 0; i < 9; i++) { // ใบดาบ
    const x = 14 - i, y = 1 + i;
    c.set(x, y, pal.light); c.set(x - 1, y, pal.blade);
    if (i > 0 && i < 8) c.set(x - 2, y, pal.dark);
  }
  c.set(15, 0, pal.light); c.set(14, 0, pal.light);
  for (let t = -3; t <= 3; t++) c.set(6 + t, 9 + t > 8 ? 9 + t : 9 + t, pal.guard); // ฮิลต์
  c.set(6, 9, pal.gem); c.set(7, 10, pal.gem);
  c.set(5, 10, pal.handle); c.set(4, 11, pal.handle); c.set(3, 12, pal.handle);
  c.set(2, 13, pal.guard); c.set(1, 14, pal.guard);
  outline(c, [8, 4, 20, 255]);
  c.save('item/' + name + '.png');
}

function bow(name, pal, frame) {
  const c = new Canvas(16, 16);
  const pull = frame * 1.5;
  const P0 = [3 + pull * 0.2, 1], P1 = [15 - pull, 8], P2 = [3 + pull * 0.2, 15];
  for (let i = 0; i <= 60; i++) {
    const t = i / 60;
    const x = (1 - t) * (1 - t) * P0[0] + 2 * (1 - t) * t * P1[0] + t * t * P2[0];
    const y = (1 - t) * (1 - t) * P0[1] + 2 * (1 - t) * t * P1[1] + t * t * P2[1];
    c.set(Math.round(x), Math.round(y), t > 0.45 && t < 0.55 ? pal.handle : pal.blade);
    c.set(Math.round(x) - 1, Math.round(y), pal.dark);
  }
  const sx = Math.round(P0[0] + 1 - pull * 0.9);
  for (let y = 2; y < 15; y++) c.set(Math.max(1, sx), y, pal.string);
  c.set(3, 1, pal.gem); c.set(3, 14, pal.gem);
  if (frame === 0) { // ลูกศร
    for (let x = 4; x < 12; x++) c.set(x, 8, pal.light);
    c.set(12, 8, pal.gem); c.set(3, 7, pal.light); c.set(3, 9, pal.light);
  }
  outline(c, [8, 4, 20, 255]);
  c.save('item/' + name + '.png');
}

const SHAPES = {
  helmet: (x, y) => (y === 2 && x >= 6 && x <= 9) || (y === 3 && x >= 5 && x <= 10) || (y === 4 && x >= 4 && x <= 11) ||
    ((y >= 5 && y <= 6) && x >= 3 && x <= 12) || ((y >= 7 && y <= 10) && ((x >= 3 && x <= 5) || (x >= 10 && x <= 12))) || (y === 7 && x >= 3 && x <= 12 && false),
  chestplate: (x, y) => ((y >= 2 && y <= 4) && ((x >= 1 && x <= 5) || (x >= 10 && x <= 14))) ||
    ((y >= 5 && y <= 8) && ((x >= 1 && x <= 3) || (x >= 12 && x <= 14))) || ((y >= 3 && y <= 13) && x >= 4 && x <= 11) ||
    ((y === 2) && ((x >= 4 && x <= 5) || (x >= 10 && x <= 11))),
  leggings: (x, y) => ((y >= 2 && y <= 5) && x >= 3 && x <= 12) || ((y >= 6 && y <= 13) && ((x >= 3 && x <= 7) || (x >= 8 && x <= 12))),
  boots: (x, y) => ((y >= 7 && y <= 12) && ((x >= 2 && x <= 6) || (x >= 9 && x <= 13))) || ((y === 13) && ((x >= 1 && x <= 6) || (x >= 9 && x <= 14))),
};
function armor(name, kind, pal) {
  const c = new Canvas(16, 16);
  for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) {
    if (!SHAPES[kind](x, y)) continue;
    const k = 1.15 - (x + y) / 40 + (rnd() - 0.5) * 0.08;
    c.set(x, y, shade(pal.main, k));
  }
  // ขอบ (trim) + อัญมณี
  const edge = [];
  for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) {
    if (!c.get(x, y)) continue;
    if (!c.get(x - 1, y) || !c.get(x + 1, y) || !c.get(x, y - 1) || !c.get(x, y + 1)) edge.push([x, y]);
  }
  edge.forEach(([x, y]) => c.set(x, y, pal.trim));
  const gem = { helmet: [7, 4], chestplate: [7, 6], leggings: [7, 4], boots: [3, 10] }[kind];
  c.set(gem[0], gem[1], pal.gem); c.set(gem[0] + 1, gem[1], pal.gem);
  if (kind === 'helmet') { c.set(7, 1, pal.trim); c.set(8, 1, pal.trim); c.set(5, 8, [0, 0, 0, 0]); }
  outline(c, [8, 4, 20, 255]);
  c.save('item/' + name + '.png');
}

function armorLayer(name, pal) {
  const c = new Canvas(64, 32);
  c.rect(0, 0, 64, 32, (x, y) => {
    let col = shade(pal.main, 0.85 + rnd() * 0.3 - (y % 8 === 0 ? 0.22 : 0));
    if (x % 8 === 0 || y % 16 === 15) col = pal.trim;
    if ((x * 3 + y * 5) % 29 === 0) col = pal.gem;
    return col;
  });
  c.save('models/armor/' + name + '.png');
}

// ---------------------------------------------------------------- run
bossSkin();
eyesTex('forgotten_one_eyes1.png', hex(0xffb030));
eyesTex('forgotten_one_eyes2.png', hex(0xb060ff));
eyesTex('forgotten_one_eyes3.png', hex(0xffffff));

const JUDG = { blade: hex(0x6d2bd1), light: hex(0xe3b8ff), dark: hex(0x2a0b55), guard: hex(0x2b2236), gem: hex(0x44f0ff), handle: hex(0x3a2a22) };
const CHOS = { blade: hex(0xf2c94c), light: hex(0xfffbe0), dark: hex(0xb4781c), guard: hex(0xd8d8e8), gem: hex(0x3ad6ff), handle: hex(0x5a3a1c) };
const FANG = { blade: hex(0x6fe0c0), light: hex(0xe8fff8), dark: hex(0x1e7a68), guard: hex(0xd8c78a), gem: hex(0xffd35a), handle: hex(0x40302a) };
sword('judgment', JUDG);
sword('chosen_sword', CHOS);
sword('guardian_fang', FANG);

const BOW = { blade: hex(0xe0b040), light: hex(0xfff2b0), dark: hex(0x8a5a10), handle: hex(0x40e0ff), string: hex(0xe8f6ff), gem: hex(0x40e0ff) };
bow('chosen_bow', BOW, 0);
bow('chosen_bow_pulling_0', BOW, 1);
bow('chosen_bow_pulling_1', BOW, 2);
bow('chosen_bow_pulling_2', BOW, 3);

const HERO = { main: hex(0xe6dcc0), trim: hex(0xd4a62a), gem: hex(0x3a8dff) };
const FUT = { main: hex(0x23304a), trim: hex(0x35e6ff), gem: hex(0xff4fd8) };
for (const kind of ['helmet', 'chestplate', 'leggings', 'boots']) {
  armor('hero_' + kind, kind, HERO);
  armor('future_' + kind, kind, FUT);
}
armorLayer('hero_layer_1', HERO); armorLayer('hero_layer_2', HERO);
armorLayer('future_layer_1', FUT); armorLayer('future_layer_2', FUT);

// ---------------------------------------------------------------- item models + lang (json)
const RES = path.join(__dirname, '..', 'src', 'main', 'resources', 'assets', 'greatone');
function json(rel, obj) {
  const f = path.join(RES, rel);
  fs.mkdirSync(path.dirname(f), { recursive: true });
  fs.writeFileSync(f, JSON.stringify(obj, null, 2));
}
const handheld = (tex) => ({ parent: 'item/handheld', textures: { layer0: 'greatone:item/' + tex } });
const generated = (tex) => ({ parent: 'item/generated', textures: { layer0: 'greatone:item/' + tex } });
['judgment', 'chosen_sword', 'guardian_fang'].forEach((n) => json(`models/item/${n}.json`, handheld(n)));
for (const s of ['hero', 'future']) for (const k of ['helmet', 'chestplate', 'leggings', 'boots'])
  json(`models/item/${s}_${k}.json`, generated(`${s}_${k}`));
json('models/item/chosen_bow.json', {
  parent: 'item/generated',
  textures: { layer0: 'greatone:item/chosen_bow' },
  display: {
    thirdperson_righthand: { rotation: [-80, 260, -40], translation: [-1, -2, 2.5], scale: [0.9, 0.9, 0.9] },
    thirdperson_lefthand: { rotation: [-80, -280, 40], translation: [-1, -2, 2.5], scale: [0.9, 0.9, 0.9] },
    firstperson_righthand: { rotation: [0, -90, 25], translation: [1.13, 3.2, 1.13], scale: [0.68, 0.68, 0.68] },
    firstperson_lefthand: { rotation: [0, 90, -25], translation: [1.13, 3.2, 1.13], scale: [0.68, 0.68, 0.68] },
  },
  overrides: [
    { predicate: { pulling: 1 }, model: 'greatone:item/chosen_bow_pulling_0' },
    { predicate: { pulling: 1, pull: 0.65 }, model: 'greatone:item/chosen_bow_pulling_1' },
    { predicate: { pulling: 1, pull: 0.9 }, model: 'greatone:item/chosen_bow_pulling_2' },
  ],
});
for (let i = 0; i < 3; i++) {
  const m = JSON.parse(JSON.stringify(JSON.parse(fs.readFileSync(path.join(RES, 'models/item/chosen_bow.json'), 'utf8'))));
  delete m.overrides;
  m.textures.layer0 = 'greatone:item/chosen_bow_pulling_' + i;
  json(`models/item/chosen_bow_pulling_${i}.json`, m);
}
json('models/item/great_one_sheep_spawn_egg.json', { parent: 'item/template_spawn_egg' });
json('models/item/forgotten_one_spawn_egg.json', { parent: 'item/template_spawn_egg' });

const en = {
  'itemGroup.greatone': 'The Forgotten Great One',
  'entity.greatone.great_one_sheep': 'Aspire to Greatness (Companion)',
  'entity.greatone.forgotten_one': 'The Forgotten Great One',
  'boss.greatone.phase1': 'Guardian of the Forest',
  'boss.greatone.phase2': 'The Ancient Guardian',
  'boss.greatone.phase3': 'THE FORGOTTEN GREAT ONE',
  'item.greatone.judgment': 'Judgment',
  'item.greatone.chosen_sword': 'Sword of the Chosen',
  'item.greatone.chosen_bow': 'Bow of the Chosen',
  'item.greatone.guardian_fang': "Guardian's Fang",
  'item.greatone.hero_helmet': "Hero's Helmet", 'item.greatone.hero_chestplate': "Hero's Chestplate",
  'item.greatone.hero_leggings': "Hero's Leggings", 'item.greatone.hero_boots': "Hero's Boots",
  'item.greatone.future_helmet': 'Helmet of the Future', 'item.greatone.future_chestplate': 'Chestplate of the Future',
  'item.greatone.future_leggings': 'Leggings of the Future', 'item.greatone.future_boots': 'Boots of the Future',
  'item.greatone.great_one_sheep_spawn_egg': 'Companion Spawn Egg',
  'item.greatone.forgotten_one_spawn_egg': 'Forgotten One Spawn Egg',
  'greatone.subtitle.boss_theme': 'Ancient Guardian theme', 'greatone.subtitle.boss_final': 'Forgotten One theme',
  'tooltip.greatone.judgment.1': 'Legendary sword wielding the power of gravity',
  'tooltip.greatone.judgment.2': 'Held: +60 HP, +16 Armor, +Strength III, Speed II, Night Vision, Fire immunity',
  'tooltip.greatone.judgment.3': 'Hit: slams the target down, 18 magic dmg in AoE',
  'tooltip.greatone.judgment.4': 'Right click: Gravity Collapse (pull everything in, then crush)',
  'tooltip.greatone.judgment.5': 'Cooldown 8s',
  'tooltip.greatone.chosen.1': 'Blade that only the Chosen may wield',
  'tooltip.greatone.chosen.2': 'Held: +40 HP, +10 Armor, Strength IV, Speed III',
  'tooltip.greatone.chosen.3': 'Hit: lightning + 22 bonus magic damage',
  'tooltip.greatone.chosen.4': 'Right click: Lightning dash that cuts everything on the path',
  'tooltip.greatone.chosen.5': 'Cooldown 4s',
  'tooltip.greatone.chosen_bow.1': 'Bow of the Chosen',
  'tooltip.greatone.chosen_bow.2': 'Fires 3 glowing arrows at once',
  'tooltip.greatone.chosen_bow.3': '+28 arrow damage, always critical',
  'tooltip.greatone.chosen_bow.4': 'Pierces up to 4 targets',
  'tooltip.greatone.chosen_bow.5': 'Held: Speed II, Jump II, Night Vision',
  'tooltip.greatone.fang.1': 'A gift from a friend who was never betrayed',
  'tooltip.greatone.fang.2': 'Held: +20 HP, +6 Armor, Strength II',
  'tooltip.greatone.fang.3': 'Hit: lifesteal 5 HP',
  'tooltip.greatone.fang.4': 'Right click: Guardian Bond (heal 20, absorption, strength)',
  'tooltip.greatone.fang.5': 'Cooldown 4s',
  'tooltip.greatone.hero.title': "Armor of the Hero",
  'tooltip.greatone.hero.1': 'Full set: +20 HP (Health Boost V)',
  'tooltip.greatone.hero.2': 'Resistance II, Strength II, Speed II, Regeneration',
  'tooltip.greatone.hero.3': 'Night Vision, Fire immunity, Water breathing, Dolphin\'s Grace',
  'tooltip.greatone.hero.4': '-25% damage taken',
  'tooltip.greatone.hero.5': 'Dropped by the Forgotten One',
  'tooltip.greatone.future.title': 'Armor of the Future',
  'tooltip.greatone.future.1': 'Full set: FLIGHT (double-tap jump), no fall damage',
  'tooltip.greatone.future.2': '+40 HP, Strength IV, Speed III, Resistance III, Regeneration III',
  'tooltip.greatone.future.3': 'Future Pulse: when hit, blasts nearby foes for 40 dmg (5s cooldown)',
  'tooltip.greatone.future.4': '-40% damage taken',
  'tooltip.greatone.future.5': 'Reward for finishing the Ender Dragon without ever harming your companion',
};
const th = Object.assign({}, en, {
  'itemGroup.greatone': 'ผู้ยิ่งใหญ่ที่ถูกลืม',
  'entity.greatone.great_one_sheep': 'อยากยิ่งใหญ่ (แกะคู่ใจ)',
  'entity.greatone.forgotten_one': 'ผู้ยิ่งใหญ่ที่ถูกลืม',
  'boss.greatone.phase1': 'ผู้พิทักษ์แห่งป่า',
  'boss.greatone.phase2': 'ผู้พิทักษ์โบราณ',
  'boss.greatone.phase3': 'ผู้ยิ่งใหญ่ที่ถูกลืม',
  'item.greatone.judgment': 'Judgment (คำพิพากษา)',
  'item.greatone.chosen_sword': 'ดาบผู้ถูกเลือก',
  'item.greatone.chosen_bow': 'ธนูผู้ถูกเลือก',
  'item.greatone.guardian_fang': 'เขี้ยวผู้พิทักษ์',
  'item.greatone.hero_helmet': 'หมวกของวีรบุรุษ', 'item.greatone.hero_chestplate': 'เกราะอกของวีรบุรุษ',
  'item.greatone.hero_leggings': 'เกราะขาของวีรบุรุษ', 'item.greatone.hero_boots': 'รองเท้าของวีรบุรุษ',
  'item.greatone.future_helmet': 'หมวกจากอนาคต', 'item.greatone.future_chestplate': 'เกราะอกจากอนาคต',
  'item.greatone.future_leggings': 'เกราะขาจากอนาคต', 'item.greatone.future_boots': 'รองเท้าจากอนาคต',
  'item.greatone.great_one_sheep_spawn_egg': 'ไข่เสกแกะคู่ใจ',
  'item.greatone.forgotten_one_spawn_egg': 'ไข่เสกผู้ยิ่งใหญ่ที่ถูกลืม',
  'tooltip.greatone.judgment.1': 'ดาบระดับตำนาน ครอบครองพลังแห่งแรงโน้มถ่วง',
  'tooltip.greatone.judgment.2': 'ถือไว้: +60 เลือด +16 เกราะ พลังโจมตี III ความเร็ว II มองเห็นกลางคืน ไม่ติดไฟ',
  'tooltip.greatone.judgment.3': 'ตี: กดเป้าหมายลงพื้น และสร้างความเสียหายเวทรอบข้าง 18',
  'tooltip.greatone.judgment.4': 'คลิกขวา: Gravity Collapse ดูดทุกสิ่งเข้ามาแล้วทุบลง',
  'tooltip.greatone.judgment.5': 'คูลดาวน์ 8 วินาที',
  'tooltip.greatone.chosen.1': 'ดาบที่มีเพียงผู้ถูกเลือกเท่านั้นจะถือได้',
  'tooltip.greatone.chosen.2': 'ถือไว้: +40 เลือด +10 เกราะ พลังโจมตี IV ความเร็ว III',
  'tooltip.greatone.chosen.3': 'ตี: ฟ้าผ่า + ดาเมจเวทเพิ่ม 22',
  'tooltip.greatone.chosen.4': 'คลิกขวา: พุ่งตัดฟ้า ฟันทุกสิ่งระหว่างทาง',
  'tooltip.greatone.chosen.5': 'คูลดาวน์ 4 วินาที',
  'tooltip.greatone.chosen_bow.1': 'ธนูผู้ถูกเลือก',
  'tooltip.greatone.chosen_bow.2': 'ยิง 3 ดอกพร้อมกัน ลูกศรเรืองแสง',
  'tooltip.greatone.chosen_bow.3': 'ดาเมจลูกศร +28 คริติคอลตลอด',
  'tooltip.greatone.chosen_bow.4': 'ทะลุเป้าหมายได้ 4 ตัว',
  'tooltip.greatone.chosen_bow.5': 'ถือไว้: ความเร็ว II กระโดด II มองเห็นกลางคืน',
  'tooltip.greatone.fang.1': 'ของขวัญจากเพื่อนผู้ไม่เคยถูกทรยศ',
  'tooltip.greatone.fang.2': 'ถือไว้: +20 เลือด +6 เกราะ พลังโจมตี II',
  'tooltip.greatone.fang.3': 'ตี: ดูดเลือด 5 หน่วย',
  'tooltip.greatone.fang.4': 'คลิกขวา: Guardian Bond ฟื้นฟู 20 + โล่ดูดซับ + พลังโจมตี',
  'tooltip.greatone.fang.5': 'คูลดาวน์ 4 วินาที',
  'tooltip.greatone.hero.title': 'เกราะของวีรบุรุษ',
  'tooltip.greatone.hero.1': 'ครบเซ็ต: +20 เลือด (Health Boost V)',
  'tooltip.greatone.hero.2': 'ต้านทาน II พลังโจมตี II ความเร็ว II ฟื้นฟูเลือด',
  'tooltip.greatone.hero.3': 'มองเห็นกลางคืน ไม่ติดไฟ หายใจใต้น้ำ ดำน้ำเร็ว',
  'tooltip.greatone.hero.4': 'ลดดาเมจที่ได้รับ 25%',
  'tooltip.greatone.hero.5': 'ดรอปจากผู้ยิ่งใหญ่ที่ถูกลืม',
  'tooltip.greatone.future.title': 'เกราะจากอนาคต',
  'tooltip.greatone.future.1': 'ครบเซ็ต: บินได้ตามใจ (กดกระโดดสองครั้ง) ไม่เจ็บจากการตก',
  'tooltip.greatone.future.2': '+40 เลือด พลังโจมตี IV ความเร็ว III ต้านทาน III ฟื้นฟู III',
  'tooltip.greatone.future.3': 'Future Pulse: เมื่อโดนตี ปล่อยคลื่นพลังใส่ศัตรูรอบตัว 40 ดาเมจ (คูลดาวน์ 5 วิ)',
  'tooltip.greatone.future.4': 'ลดดาเมจที่ได้รับ 40%',
  'tooltip.greatone.future.5': 'รางวัลสำหรับผู้ที่จบมังกรเอนเดอร์โดยไม่เคยทำร้ายแกะคู่ใจ',
});
json('lang/en_us.json', en);
json('lang/th_th.json', th);
console.log('done');

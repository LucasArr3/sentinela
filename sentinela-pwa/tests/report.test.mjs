import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DEFAULT_QUARTERS, DEFAULT_POSTS, defaultScale } from '../js/core.js';
import { buildReport, reportText, reportModel, makePdf, dayPostEntries, rowDia, rowNoite } from '../js/report.js';
const Q = DEFAULT_QUARTERS; const qid = (h) => Q.find((q) => q.start.slice(0, 2) === h).id;
const mk = (events) => ({ scale: defaultScale('2026-11-24'), quarters: Q, posts: DEFAULT_POSTS, events, profile: { name: 'Lucas' }, prefs: {} });
const ev = [
  { id: '1', type: 'posto', date: '2026-11-24', post: 'Calibre 12', where: 'Bloco C', from: '08:00', to: '14:00' },
  { id: '2', type: 'posto', date: '2026-11-24', post: 'G1', where: '', from: '14:00', to: '18:00' },
  { id: '3', type: 'quarto', date: '2026-11-24', slot: qid('18'), post: 'G1' }, { id: '4', type: 'quarto', date: '2026-11-24', slot: qid('20'), post: 'G1' }, { id: '5', type: 'quarto', date: '2026-11-24', slot: qid('00'), post: 'G2' },
  { id: '6', type: 'posto', date: '2026-11-28', post: 'Chefe de bloco', where: 'Bloco A', from: '08:00', to: '18:00' },
  { id: '7', type: 'extra', date: '2026-11-26', turno: 'diurna', value: 219 },
];
test('posto do dia com horário padrão 08–18 não mostra horário', () => {
  const e = dayPostEntries(mk(ev), '2026-11-24'); assert.equal(e[0].min, 360);
  const r = buildReport(mk(ev), 2026, 10); const d24 = r.rows.find((x) => x.date === '2026-11-24'); const d28 = r.rows.find((x) => x.date === '2026-11-28');
  assert.equal(rowDia(d28), 'Bloco A · Chefe de bloco'); assert.equal(rowDia(d24), 'Bloco C · Calibre 12 (08:00–14:00) / G1 (14:00–18:00)');
  assert.equal(rowNoite(d24), 'G1 18:00–20:00 · 20:00–22:00 · G2 00:00–02:00');
});
test('lista só dias de plantão ou com posto, sem extras', () => {
  const r = buildReport(mk(ev), 2026, 10); assert.ok(r.rows.every((x) => x.worked || x.dia.length || x.noite.length)); assert.equal(r.rows.find((x) => x.date === '2026-11-26'), undefined);
  assert.ok(r.plantoes >= 2);
});
test('texto do WhatsApp: sem emoji, blocos de diurno e noturno e observações', () => {
  const e2 = [...ev, { id: '9', type: 'obs', date: '2026-11-28', note: 'Troca de posto às 13h' }];
  const t = reportText(buildReport(mk(e2), 2026, 10), { name: 'Lucas', unit: 'Unidade X' });
  assert.match(t, /\*RELATÓRIO DE POSTOS · NOVEMBRO DE 2026\*/); assert.ok(!/[\u{1F300}-\u{1FAFF}\u2600-\u27BF]/u.test(t));
  assert.match(t, /\*POSTO DIURNO\*\n```\n/); assert.match(t, /28\/11 sáb {2}Chefe de bloco · Bloco A/);
  assert.match(t, /\*POSTO NOTURNO\*/); assert.match(t, /24\/11 ter {2}18–20 G1 · 20–22 G1 · 00–02 G2/);
  assert.match(t, /\*OBSERVAÇÕES\*\n28\/11 sáb — Troca de posto às 13h/);
});
test('modelo do relatório: função e local separados, noturno com horário e posto, observação por dia', () => {
  const m = reportModel(buildReport(mk([...ev, { id: '9', type: 'ocorrencia', date: '2026-11-24', title: 'Falha na câmera' }]), 2026, 10), { name: 'Lucas' });
  const r = m.rows.find((x) => x.date === '2026-11-24'); assert.equal(r.dia[0].func, 'Calibre 12'); assert.equal(r.dia[0].where, ''); assert.ok(r.info.some((o) => o.post && /Bloco C/.test(o.text)));
  assert.deepEqual(r.noite.map((n) => `${n.time} ${n.post}`), ['18–20 G1', '20–22 G1', '00–02 G2']); assert.equal(r.obs[0].text, 'Falha na câmera'); assert.equal(r.obs[0].kind, 'Ocorrência');
});
test('PDF válido a partir de JPEGs', () => {
  const jpg = new Uint8Array([0xff, 0xd8, 0xff, 0xd9]); const pdf = makePdf([{ bytes: jpg, w: 10, h: 10 }]); const s = Buffer.from(pdf).toString('latin1'); assert.ok(s.startsWith('%PDF-1.4')); assert.ok(s.trimEnd().endsWith('%%EOF')); assert.match(s, /\/Count 1/);
});
test('Alvorada vira alarme solto, desligado e editável', async () => {
  const { Store, defaultData } = await import('../js/store.js');
  const d = defaultData('x'); Store.save('u1', d); const l = Store.load('u1');
  assert.equal(l.alarmGroups.length, 0); const a = l.alarms.find((x) => x.id === 'alvorada');
  assert.equal(a.on, false); assert.equal(a.time, '06:00'); assert.equal(l.prefs.alvorada, false);
  l.alarms = []; Store.save('u1', l); assert.equal(Store.load('u1').alarms.length, 0); // excluído não volta
  const o = defaultData('y'); o.prefs.alvMig = true; o.alarmGroups = [{ id: 'geral', name: 'Alarme geral', on: true, alarms: [{ id: 'alvorada', name: 'Alvorada', time: '05:40', rep: 'apos', on: false }] }]; Store.save('u2', o);
  const m = Store.load('u2'); assert.equal(m.alarmGroups.length, 0); assert.equal(m.alarms[0].time, '05:40');
});
test('alarme comum leva vibração e soneca próprias para o Android', async () => {
  const { alarmsBetween } = await import('../js/reminders.js'); const { defaultData } = await import('../js/store.js');
  const d = defaultData('z'); d.prefs.reminders = true; d.alarms = [{ id: 'a1', name: 'X', time: '10:00', rep: 'todos', on: true, vib: false, snooze: 0 }, { id: 'a2', name: 'Y', time: '11:00', rep: 'todos', on: true }];
  const l = alarmsBetween(d, new Date(2026, 11, 1, 0, 0), new Date(2026, 11, 1, 23, 59)).filter((x) => x.kind === 'custom');
  const x = l.find((a) => a.title === 'X'), y = l.find((a) => a.title === 'Y'); assert.equal(x.vib, 0); assert.equal(x.snooze, 0); assert.equal(y.vib, -1); assert.equal(y.snooze, -1);
});

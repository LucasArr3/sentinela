// Relatório detalhado do mês: horários, postos, extras e ocorrências.
// buildReport/reportText são puros (testáveis). renderReport/makePdf geram imagem e PDF sem bibliotecas.
import { monthDays, dayInfo, quartosOn, qLabel, fmtShort, WD3, MONTHS } from './core.js';

const rpMin = (t) => { const [h, m] = String(t).split(':').map(Number); return h * 60 + (m || 0); };
export const rpHours = (min) => { const h = Math.floor(min / 60), m = min % 60; return m ? `${h}h${String(m).padStart(2, '0')}` : `${h}h`; };
const rpHM = (min) => `${String(Math.floor(min / 60) % 24).padStart(2, '0')}:${String(min % 60).padStart(2, '0')}`;
const rpWhere = (e) => (e.where ? `${e.where} · ${e.post}` : e.post);

// Postos do dia com horário calculado (sem horário = do início do plantão até as 18h)
export function dayPostEntries(state, date) {
  const list = state.events.filter((x) => x.type === 'posto' && x.date === date).sort((a, b) => (a.from || '').localeCompare(b.from || ''));
  const base = rpMin(state.scale.start || '07:00');
  return list.map((e, i) => {
    const s = e.from ? rpMin(e.from) : base; const next = list[i + 1] && list[i + 1].from ? rpMin(list[i + 1].from) : 0;
    const en = e.to ? rpMin(e.to) : (next > s ? next : 18 * 60);
    return { label: rpWhere(e), where: e.where || '', func: e.post, from: rpHM(s), to: rpHM(en), min: Math.max(0, en - s), allDay: !e.from && !e.to };
  });
}
function rpSlotMin(q) { let d = rpMin(q.end) - rpMin(q.start); if (d <= 0) d += 1440; return d; }

const DEF = { from: '08:00', to: '18:00' };
// Relatório simples: uma linha por dia com o posto do dia e os quartos da noite
export function buildReport(state, y, m) {
  const rows = []; let plantoes = 0;
  for (const date of monthDays(y, m)) {
    const info = dayInfo(date, state); const worked = info.status === 'plantao' || info.status === 'permuta_in';
    const dia = dayPostEntries(state, date).map((e) => ({ post: e.label, where: e.where, func: e.func, time: e.allDay || (e.from === DEF.from && e.to === DEF.to) ? '' : `${e.from}–${e.to}` }));
    const nights = new Map();
    for (const e of quartosOn(state, date)) { const q = state.quarters.find((x) => x.id === e.slot); if (!q) continue; const key = e.post || 'Sem posto'; const o = nights.get(key) || { post: key, slots: [] }; o.slots.push(qLabel(q)); nights.set(key, o); }
    const noite = [...nights.values()].map((o) => ({ post: o.post, slots: o.slots.join(' · ') }));
    const qIdx = (id) => state.quarters.findIndex((x) => x.id === id);
    const quartos = quartosOn(state, date).map((e) => ({ i: qIdx(e.slot), q: state.quarters[qIdx(e.slot)], post: e.post || 'Sem posto' })).filter((x) => x.q).sort((a, b) => a.i - b.i).map((x) => ({ time: qLabel(x.q), post: x.post }));
    const obs = state.events.filter((e) => (e.type === 'obs' || e.type === 'ocorrencia') && e.date === date).map((e) => ({ kind: e.type === 'ocorrencia' ? 'Ocorrência' : 'Observação', text: [e.title, e.note].filter(Boolean).join(' — ') || (e.type === 'ocorrencia' ? 'Ocorrência registrada' : 'Anotação'), time: e.time || '' }));
    if (worked) plantoes++;
    if (worked || dia.length || noite.length || obs.length) rows.push({ date, dow: WD3[new Date(`${date}T12:00:00`).getDay()], worked, dia, noite, quartos, obs });
  }
  const TUR = { diurna: 'Extra diurna', noturna: 'Extra noturna', h24: 'Extra 24h' };
  const extras = state.events.filter((e) => e.type === 'extra' && e.date.startsWith(`${y}-${String(m + 1).padStart(2, '0')}`)).sort((a, b) => a.date.localeCompare(b.date)).map((e) => ({ date: e.date, dow: WD3[new Date(`${e.date}T12:00:00`).getDay()], turno: TUR[e.turno] || 'Extra' }));
  return { y, m, title: `${MONTHS[m]} de ${y}`, plantoes, rows, extras };
}
export const rowDia = (r) => r.dia.map((d) => d.post + (d.time ? ` (${d.time})` : '')).join(' / ') || (r.worked ? '—' : '');
export const rowNoite = (r) => r.noite.map((n) => `${n.post} ${n.slots}`).join(' · ');

/** Relatório simples e fixo: tabela única com Data, Diurno (função e local) e Noturno (quarto de hora e posto). */
export const REPORT_DEFAULT = {};
export const REPORT_PRESETS = { padrao: {} };
export const reportOpts = () => ({});
const short = (t) => String(t || '').replace(/:00/g, '');
const dowOf = (date) => WD3[new Date(`${date}T12:00:00`).getDay()].toLowerCase();

/** Modelo único: o app, o texto do WhatsApp, a imagem e o PDF saem dele. */
export function reportModel(rep, profile = {}) {
  const rows = rep.rows.map((r) => ({
    date: r.date, dow: dowOf(r.date),
    dia: r.dia.slice(0, 1).map((d) => ({ func: d.func || d.post, where: '', time: '' })),
    noite: r.quartos.map((n) => ({ time: short(n.time), post: n.post })),
    obs: r.obs || [],
    info: [...(r.dia.length > 1 || r.dia.some((d) => d.where || d.time) ? r.dia.map((d) => ({ kind: 'Posto do dia', post: true, text: (d.where ? `${d.func || d.post} · ${d.where}` : (d.func || d.post)) + (d.time ? ` (${d.time})` : '') })) : []), ...(r.obs || [])],
  }));
  const who = [profile.name, profile.rank, profile.unit].filter(Boolean).join(' · ');
  const count = `${rep.plantoes} ${rep.plantoes === 1 ? 'plantão' : 'plantões'}`;
  return { title: 'Relatório de postos', month: `${MONTHS[rep.m]} de ${rep.y}`, who, count, rows, empty: !rows.length };
}
const diaTxt = (d) => (d.where ? `${d.func} · ${d.where}` : d.func) + (d.time ? ` (${d.time})` : '');

/** Texto para o WhatsApp: sem emoji, datas alinhadas em bloco de texto fixo. */
export function reportText(rep, profile = {}) {
  const M = reportModel(rep, { name: profile.name, unit: profile.unit });
  const L = [`*RELATÓRIO DE POSTOS · ${M.month.toUpperCase()}*`]; if (M.who) L.push(M.who); L.push(M.count);
  const dTxt = (r) => { const ps = r.info.filter((o) => o.post); return ps.length ? ps.map((o) => o.text).join(' / ') : r.dia.map((d) => d.func).join(' / '); };
  const dia = M.rows.filter((r) => r.dia.length); const noi = M.rows.filter((r) => r.noite.length); const obs = M.rows.filter((r) => r.obs.length);
  const fx = (r) => `${fmtShort(r.date)} ${r.dow}`;
  if (dia.length) { L.push('', '*POSTO DIURNO*', '```'); for (const r of dia) L.push(`${fx(r)}  ${dTxt(r)}`); L.push('```'); }
  if (noi.length) { L.push('', '*POSTO NOTURNO*', '```'); for (const r of noi) L.push(`${fx(r)}  ${r.noite.map((n) => `${n.time} ${n.post}`).join(' · ')}`); L.push('```'); }
  if (obs.length) { L.push('', '*OBSERVAÇÕES*'); for (const r of obs) for (const o of r.obs) L.push(`${fx(r)} — ${o.text}`); }
  if (M.empty) L.push('', 'Nenhum registro neste mês.');
  return L.join('\n');
}

// ---------------- imagem (canvas) ----------------
const W = 1240, PH = 1754, M = 76;
export function renderReport(rep, profile = {}, { paged = true } = {}) {
  const model = reportModel(rep, profile); const pages = []; let cv, c, y;
  const F = (w, s) => `${w} ${s}px "Helvetica Neue", Helvetica, Arial, sans-serif`;
  const mk = (h) => { cv = document.createElement('canvas'); cv.width = W; cv.height = h; c = cv.getContext('2d'); c.fillStyle = '#fff'; c.fillRect(0, 0, W, h); pages.push(cv); y = M; };
  const txt = (t, x, yy, font, color = '#111827', align = 'left') => { c.font = font; c.fillStyle = color; c.textAlign = align; c.fillText(t, x, yy); };
  const wrap = (t, max, font) => { c.font = font; const out = []; let cur = ''; for (const w of String(t).split(' ')) { const tt = cur ? cur + ' ' + w : w; if (c.measureText(tt).width > max && cur) { out.push(cur); cur = w; } else cur = tt; } if (cur) out.push(cur); return out; };
  const XD = M, XF = M + 230, XQ = M + 640, XP = M + 830; const COLW = XQ - XF - 30; const LH = 36;
  c = document.createElement('canvas').getContext('2d');
  const meas = model.rows.map((r) => {
    const dl = []; for (const d of r.dia) { for (const w of wrap(d.func + (d.time ? ` (${d.time})` : ''), COLW, F('800', 27))) dl.push({ t: w, f: true }); if (d.where) dl.push({ t: d.where, f: false }); }
    const nh = r.noite.length * LH; const dh = dl.reduce((n, l) => n + (l.f ? LH : 30), 0);
    const ol = []; for (const o of r.obs) for (const w of wrap(`${o.kind}: ${o.text}`, W - 2 * M - 230, F('', 23))) ol.push(w);
    return { dl, h: Math.max(nh, dh, 40) + 28 + ol.length * 30, ol, base: Math.max(nh, dh, 40) };
  });
  const totalH = M + 300 + meas.reduce((a, b) => a + b.h, 0) + 160;
  mk(paged ? PH : Math.max(900, totalH));
  const foot = () => { txt(`${model.month} · Sentinela Tático`, M, cv.height - 52, F('', 21), '#94a3b8'); if (paged) txt(`Página ${pages.length}`, W - M, cv.height - 52, F('', 21), '#94a3b8', 'right'); };
  const head = () => { txt('DATA', XD, y, F('800', 20), '#64748b'); txt('DIURNO', XF, y, F('800', 20), '#64748b'); txt('NOTURNO', XQ, y, F('800', 20), '#64748b'); y += 14; c.fillStyle = '#cbd5e1'; c.fillRect(M, y, W - 2 * M, 2); y += 4; };
  txt(model.title, M, y + 34, F('800', 48), '#0f172a'); y += 82; txt(`${model.month} · ${model.count}`, M, y, F('600', 28), '#475569'); y += 38;
  if (model.who) { txt(model.who, M, y, F('', 25), '#64748b'); y += 30; }
  y += 44;
  if (model.empty) { txt('Nenhum registro neste mês.', M, y, F('', 26), '#64748b'); }
  else head();
  model.rows.forEach((r, i) => {
    const mm = meas[i]; if (paged && y + mm.h > PH - 110) { foot(); mk(PH); y += 20; head(); }
    if (i % 2 === 0) { c.fillStyle = '#f8fafc'; c.fillRect(M - 12, y, W - 2 * M + 24, mm.h); }
    const at = (own) => y + 18 + (mm.base - own) / 2 + 26; const top = at(LH); txt(fmtShort(r.date), XD, top, F('800', 28)); txt(r.dow, XD + 104, top, F('600', 22), '#94a3b8');
    let yy = at(mm.dl.reduce((n, l) => n + (l.f ? LH : 30), 0)); for (const l of mm.dl) { txt(l.t, XF, yy, l.f ? F('800', 27) : F('', 23), l.f ? '#0f172a' : '#64748b'); yy += l.f ? LH : 30; if (!l.f) yy -= 0; }
    const nt = at(r.noite.length * LH); r.noite.forEach((n, k) => { txt(n.time, XQ, nt + k * LH, F('600', 26), '#64748b'); txt(n.post, XP, nt + k * LH, F('800', 27), '#0f172a'); });
    mm.ol.forEach((l, k) => txt(l, XF, y + 18 + mm.base + 14 + 22 + k * 30 - 8, F('', 23), '#64748b'));
    y += mm.h;
  });
  foot(); if (!paged) { const out = document.createElement('canvas'); out.width = W; out.height = Math.min(cv.height, Math.ceil(y + 100)); out.getContext('2d').drawImage(cv, 0, 0); return [out]; }
  return pages;
}

// ---------------- PDF (páginas em JPEG) ----------------
const enc = new TextEncoder();
const cat = (parts) => { let n = 0; for (const p of parts) n += p.length; const o = new Uint8Array(n); let k = 0; for (const p of parts) { o.set(p, k); k += p.length; } return o; };
export function makePdf(jpegs) { // jpegs: [{ bytes: Uint8Array, w, h }]
  const objs = []; const PW = 595.28, PHt = 841.89; const N = jpegs.length;
  const add = (b) => { objs.push(b); return objs.length; };
  add(enc.encode('<< /Type /Catalog /Pages 2 0 R >>')); add(enc.encode(`<< /Type /Pages /Kids [${jpegs.map((_, i) => `${3 + i * 3} 0 R`).join(' ')}] /Count ${N} >>`));
  jpegs.forEach((j, i) => {
    const pg = 3 + i * 3; add(enc.encode(`<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${PW} ${PHt}] /Resources << /XObject << /Im0 ${pg + 2} 0 R >> >> /Contents ${pg + 1} 0 R >>`));
    const sc = Math.min(PW / j.w, PHt / j.h); const w = j.w * sc, h = j.h * sc; const cs = `q ${w.toFixed(2)} 0 0 ${h.toFixed(2)} 0 ${(PHt - h).toFixed(2)} cm /Im0 Do Q`;
    add(enc.encode(`<< /Length ${cs.length} >>\nstream\n${cs}\nendstream`));
    add(cat([enc.encode(`<< /Type /XObject /Subtype /Image /Width ${j.w} /Height ${j.h} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${j.bytes.length} >>\nstream\n`), j.bytes, enc.encode('\nendstream')]));
  });
  const parts = [enc.encode('%PDF-1.4\n')]; const offs = []; let pos = parts[0].length;
  objs.forEach((b, i) => { offs.push(pos); const head = enc.encode(`${i + 1} 0 obj\n`), tail = enc.encode('\nendobj\n'); parts.push(head, b, tail); pos += head.length + b.length + tail.length; });
  let xr = `xref\n0 ${objs.length + 1}\n0000000000 65535 f \n`; offs.forEach((o) => { xr += `${String(o).padStart(10, '0')} 00000 n \n`; });
  xr += `trailer\n<< /Size ${objs.length + 1} /Root 1 0 R >>\nstartxref\n${pos}\n%%EOF`; parts.push(enc.encode(xr));
  return cat(parts);
}
export const dataUrlBytes = (u) => { const b = atob(u.split(',')[1]); const o = new Uint8Array(b.length); for (let i = 0; i < b.length; i++) o[i] = b.charCodeAt(i); return o; };
export const bytesB64 = (u8) => { let s = ''; const CH = 0x8000; for (let i = 0; i < u8.length; i += CH) s += String.fromCharCode.apply(null, u8.subarray(i, i + CH)); return btoa(s); };

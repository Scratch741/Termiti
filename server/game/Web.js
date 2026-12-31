'use strict';

/**
 * Společný vzhled stránek serveru (žebříček, sezóny, správa, záznamy her, pády): stejný kámen, bronz a písmo
 * jako ve hře. Obrázky a písmo jsou v server/web a posílá je /web/<soubor>.
 */

function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

const BASE = `
  @font-face{font-family:Cinzel;src:url(/web/cinzel.ttf);font-weight:400 900;font-display:swap}
  :root{--text:#eadec8;--muted:#a59782;--gold:#e2bc76;--line:#4a3a2a;--ok:#8fce8a;--bad:#e8806a;--blue:#8fb4e0;--ember:#ec8a55}
  *{box-sizing:border-box}
  html{background:#0b0a0c}
  a{color:var(--gold);text-decoration-color:#e2bc7666;text-underline-offset:3px}a:hover{color:#ffe2a8}
  :focus-visible{outline:2px solid var(--gold);outline-offset:2px}
`;

const CSS = BASE + `
  body{margin:0;color:var(--text);font:16px/1.5 "Palatino Linotype","Book Antiqua",Palatino,Georgia,serif;font-variant-numeric:lining-nums tabular-nums;
    background:#0b0a0c url(/web/menu_scena.webp) center top/max(1500px,100%) auto no-repeat}
  body::before{content:"";position:absolute;inset:0;z-index:-1;background:linear-gradient(#0b0a0c33,#0b0a0cb0 380px,#0b0a0c 660px)}
  body{position:relative;z-index:0}
  header{text-align:center;padding:34px 16px 0}
  header img{width:min(430px,78vw);height:auto;display:block;margin:0 auto}
  nav{display:flex;flex-wrap:wrap;justify-content:center;gap:4px 26px;margin:16px 0 26px;text-shadow:0 2px 6px #000,0 0 12px #000}
  nav a{font:600 16px Cinzel,serif;letter-spacing:.04em;color:var(--text);text-decoration:none;padding:8px 2px;border-bottom:2px solid transparent}
  nav a:hover{color:#ffe2a8}nav a[aria-current]{color:var(--gold);border-color:var(--gold)}
  main{max-width:1240px;margin:0 auto;padding:0 16px 60px}
  main.wide{max-width:1320px}
  .slab{border:22px solid transparent;border-image:url(/web/ram_tichy.webp) 26 / 22px stretch;margin:0 0 26px;position:relative;
    background:linear-gradient(#141014d9,#0e0b0ef0),url(/web/kov_kamen.webp);background-clip:padding-box;box-shadow:0 14px 40px #000a}
  .slab>.in{padding:6px 14px 16px}
  h1,h2{font-family:Cinzel,serif;color:var(--gold);line-height:1.2;text-shadow:0 2px 4px #000;margin:0}
  h1{font-size:28px;font-weight:700;text-align:center;margin-bottom:18px}
  h2{font-size:20px;font-weight:700;padding:8px 0 10px}
  .cols{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,480px),1fr));gap:0 26px;align-items:start}
  .scroll{overflow-x:auto}
  table{width:100%;border-collapse:collapse;font-size:15px}
  th{color:var(--muted);font-weight:400;font-size:14px;text-align:left;padding:4px 8px;border-bottom:1px solid var(--line);white-space:nowrap}
  td{padding:7px 8px;border-bottom:1px solid #33291f;vertical-align:middle}
  tr:last-child td{border-bottom:0}tbody tr:hover td{background:#e2bc760d}
  .n{text-align:right;white-space:nowrap}
  .big{font:700 18px Cinzel,serif;color:var(--gold)}
  .who{display:flex;align-items:center;gap:10px;min-width:0}
  .who img{width:38px;height:38px;border:1px solid #7a5b38;box-shadow:0 0 0 2px #0a080a;flex:none}
  .who b{white-space:nowrap}.who span{display:block;line-height:1.2}
  .rank{font:700 17px Cinzel,serif;color:var(--muted);width:2.2em;text-align:center}
  .top .rank{font-size:23px;color:var(--gold)}.top .who img{width:50px;height:50px;border-color:var(--gold)}.top b{font-size:18px}
  td .muted{white-space:nowrap}
  .muted{color:var(--muted);font-size:14px}
  .on{color:var(--ok)}.ban{color:var(--bad);font-weight:bold}
  .note{padding:10px 14px;margin:0 0 18px;background:#0e0b0ee6;border:1px solid}.ok{border-color:#6d9c62;color:var(--ok)}.err{border-color:#a4503e;color:var(--bad)}
  .status{text-align:center;margin:0 0 20px;text-shadow:0 1px 4px #000}
  input,select{font:inherit;font-size:15px;color:var(--text);background:#080608;border:1px solid #6a4f33;padding:6px 9px;max-width:100%}
  input::placeholder{color:#8d806d}
  button{font:600 14px Cinzel,serif;color:var(--gold);cursor:pointer;padding:3px 10px;min-height:38px;border:9px solid transparent;
    border-image:url(/web/btn_kov.webp) 40 fill / 14px stretch;background:none;text-shadow:0 1px 3px #000;white-space:nowrap}
  button:hover{filter:brightness(1.35)}button.danger{border-image-source:url(/web/btn_kov_zar.webp);color:#ffe6c4}
  form.inline{display:inline-flex;flex-wrap:wrap;gap:6px;align-items:center;margin:3px 8px 3px 0}
  form.row{display:flex;flex-wrap:wrap;gap:8px;align-items:center;margin:12px 0 4px}
  pre{white-space:pre-wrap;overflow-wrap:anywhere;font:13px/1.55 Consolas,monospace;margin:0;color:#d8ccb6}
  dl{display:grid;grid-template-columns:max-content 1fr;gap:4px 18px;margin:0}dt{color:var(--muted)}dd{margin:0;overflow-wrap:anywhere}
  @media(max-width:560px){header{padding-top:22px}.slab{border-width:14px;border-image-width:14px}.slab>.in{padding:2px 4px 8px}.wl{display:none}dl{grid-template-columns:1fr}dd{margin-bottom:6px}}
`;

const LINKS = [['/', 'Žebříček'], ['/season', 'Sezóny']];
const ADMIN_LINKS = [['/replays', 'Záznamy her'], ['/crash-logs', 'Pády aplikace'], ['/admin', 'Správa']];

/** Celá stránka. [here] = cesta otevřené stránky, [admin] = ukázat i odkazy správce. */
function page({ title, here, admin, wide, body }) {
  const nav = [...LINKS, ...(admin ? ADMIN_LINKS : [])]
    .map(([href, label]) => `<a href="${href}"${href === here ? ' aria-current="page"' : ''}>${label}</a>`).join('');
  return `<!DOCTYPE html><html lang="cs"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Darkmage – ${esc(title)}</title><link rel="icon" href="/web/trophy_icon.webp"><style>${CSS}</style></head><body>
<header><a href="/"><img src="/web/logo_darkmage_text.webp" width="863" height="170" alt="Darkmage"></a><nav>${nav}</nav></header>
<main${wide ? ' class="wide"' : ''}>${body}</main></body></html>`;
}

/** Kamenná deska s rámem. */
const slab = (title, body) => `<section class="slab"><div class="in">${title ? `<h2>${title}</h2>` : ''}${body}</div></section>`;

/** Žebříček jednoho módu; [avatarOf] vrátí obrázek hráče podle kódu (nepovinné). */
function ranking(title, list, avatarOf) {
  if (!list.length) return slab(title, '<p class="muted">Zatím nikdo nehrál.</p>');
  const row = p => {
    const icon = avatarOf && /^player_icon_\d+$/.test(avatarOf(p.code)) ? `<img src="/web/${avatarOf(p.code)}.webp" alt="" loading="lazy">` : '';
    const pct = p.games ? Math.round(p.wins / p.games * 100) : 0;
    return `<tr${p.rank <= 3 ? ' class="top"' : ''}><td class="rank">${p.rank}</td>
      <td><div class="who">${icon}<div><b>${esc(p.name)}</b>${p.code ? `<span class="muted">#${p.code}</span>` : ''}</div></div></td>
      <td class="n big">${p.rating}</td><td class="n wl">${p.wins} / ${p.losses}</td><td class="n wl">${pct} %</td></tr>`;
  };
  return slab(title, `<div class="scroll"><table><thead><tr><th></th><th>Hráč</th><th class="n">Rating</th><th class="n wl">Výhry / prohry</th><th class="n wl">Úspěšnost</th></tr></thead><tbody>${list.map(row).join('')}</tbody></table></div>`);
}

module.exports = { esc, page, slab, ranking, BASE };

'use strict';

/**
 * Společný vzhled veřejného webu a správy Darkmage.
 * Veškerá grafika a písmo pocházejí ze hry.
 */

function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g, c => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  }[c]));
}

const BASE = `
  @font-face{
    font-family:Cinzel;
    src:url(/web/cinzel.ttf) format("truetype");
    font-weight:400 900;
    font-display:swap
  }

  :root{
    color-scheme:dark;
    --text:#eadec8;
    --muted:#bcad96;
    --gold:#e2bc76;
    --light-gold:#f5d99e;
    --line:#4a3a2a;
    --ok:#8fce8a;
    --bad:#e8806a;
    --blue:#8fb4e0;
    --ember:#ec8a55;
    --display:Cinzel,Georgia,serif;
    --body:"Palatino Linotype","Book Antiqua",Palatino,Georgia,serif
  }

  *{box-sizing:border-box}
  html{background:#0b0a0c;scroll-padding-top:20px}
  a{color:var(--gold);text-decoration-color:#e2bc7680;text-underline-offset:3px}
  a:hover{color:#ffe2a8}
  :focus-visible{outline:2px solid #ffdc91;outline-offset:4px}
  [hidden]{display:none!important}
  ::selection{background:#76542d;color:#fff4d8}

  .sr-only{
    position:absolute;
    width:1px;
    height:1px;
    padding:0;
    margin:-1px;
    overflow:hidden;
    clip-path:inset(50%);
    white-space:nowrap;
    border:0
  }

  @media(prefers-reduced-motion:reduce){
    *,*::before,*::after{
      animation:none!important;
      transition:none!important;
      scroll-behavior:auto!important
    }
  }
`;

const CSS = BASE + `
  body{
    position:relative;
    isolation:isolate;
    min-height:100vh;
    margin:0;
    color:var(--text);
    font:16px/1.5 var(--body);
    font-variant-numeric:lining-nums tabular-nums;
    background:#0b0a0c url(/web/menu_scena.webp) center top/max(1500px,100%) auto no-repeat
  }

  body::before{
    content:"";
    position:absolute;
    inset:0;
    z-index:-1;
    pointer-events:none;
    background:linear-gradient(
      #08090ac2 0,
      #09090b65 190px,
      #0b0a0cb8 480px,
      #0b0a0c 850px
    )
  }

  .skip-link{
    position:absolute;
    z-index:20;
    top:10px;
    left:10px;
    padding:10px 18px;
    background:#131014;
    transform:translateY(-160%)
  }

  .skip-link:focus{transform:none}

  header{text-align:center;padding:24px 16px 0}
  header>a{display:inline-block;vertical-align:top}
  header img{
    width:min(390px,78vw);
    height:auto;
    display:block;
    margin:0 auto;
    filter:drop-shadow(0 4px 8px #000b)
  }

  nav{
    position:relative;
    display:flex;
    flex-wrap:wrap;
    justify-content:center;
    align-items:center;
    gap:2px 30px;
    max-width:1100px;
    margin:10px auto 28px;
    padding:0 0 12px;
    text-shadow:0 2px 6px #000,0 0 12px #000
  }

  nav::after,.rule{
    content:"";
    display:block;
    height:1px;
    background:linear-gradient(
      90deg,transparent,#735838 22%,#b28a52 50%,#735838 78%,transparent
    )
  }

  nav::after{position:absolute;bottom:0;left:0;right:0}

  nav a{
    font:600 16px/1.35 var(--display);
    letter-spacing:.04em;
    color:var(--text);
    text-decoration:none;
    padding:11px 2px 9px;
    border-bottom:2px solid transparent
  }

  nav a:hover{color:#ffe2a8}
  nav a[aria-current]{color:var(--gold);border-color:var(--gold)}

  main{max-width:1240px;margin:0 auto;padding:0 16px 60px}
  main.wide{max-width:1320px}
  main.public{max-width:1440px;padding-inline:clamp(16px,3vw,48px)}
  main:focus{outline:none}

  /* Kamenné desky a původní prvky správy */

  .slab{
    border:22px solid transparent;
    border-image:url(/web/ram_tichy.webp) 26 / 22px stretch;
    margin:0 0 26px;
    position:relative;
    min-width:0;
    background:linear-gradient(#141014d9,#0e0b0ef0),url(/web/kov_kamen.webp);
    background-clip:padding-box;
    box-shadow:0 14px 40px #000a
  }

  .slab>.in{padding:6px 14px 16px}

  h1,h2{
    font-family:var(--display);
    color:var(--gold);
    line-height:1.2;
    text-shadow:0 2px 4px #000;
    margin:0
  }

  h1{font-size:28px;font-weight:700;text-align:center;margin-bottom:18px}
  h2{font-size:20px;font-weight:700;padding:8px 0 10px}

  .cols{
    display:grid;
    grid-template-columns:repeat(auto-fit,minmax(min(100%,480px),1fr));
    gap:0 26px;
    align-items:start
  }

  .scroll{overflow-x:auto}
  table{width:100%;border-collapse:collapse;font-size:15px}

  th{
    color:var(--muted);
    font-weight:400;
    font-size:14px;
    text-align:left;
    padding:4px 8px;
    border-bottom:1px solid var(--line);
    white-space:nowrap
  }

  td{padding:7px 8px;border-bottom:1px solid #33291f;vertical-align:middle}
  tr:last-child td{border-bottom:0}
  tbody tr:hover td{background:#e2bc760d}

  .n{text-align:right;white-space:nowrap}
  .big{font:700 18px var(--display);color:var(--gold)}

  .who{display:flex;align-items:center;gap:10px;min-width:0}
  .who img{
    width:38px;
    height:38px;
    object-fit:cover;
    border:1px solid #7a5b38;
    box-shadow:0 0 0 2px #0a080a;
    flex:none
  }

  .who b{white-space:nowrap}
  .who span{display:block;line-height:1.2}
  .rank{font:700 17px var(--display);color:var(--muted);width:2.2em;text-align:center}
  .top .rank{font-size:23px;color:var(--gold)}
  .top .who img{width:50px;height:50px;border-color:var(--gold)}
  .top b{font-size:18px}

  td .muted{white-space:nowrap}
  .muted{color:var(--muted);font-size:14px}
  .on{color:var(--ok)}
  .ban{color:var(--bad);font-weight:bold}

  .note{
    padding:10px 14px;
    margin:0 0 18px;
    background:#0e0b0ee6;
    border:1px solid
  }

  .ok{border-color:#6d9c62;color:var(--ok)}
  .err{border-color:#a4503e;color:var(--bad)}
  .status{text-align:center;margin:0 0 20px;text-shadow:0 1px 4px #000}

  input,select{
    font:inherit;
    font-size:15px;
    color:var(--text);
    background:#080608;
    border:1px solid #80613d;
    padding:6px 9px;
    max-width:100%
  }

  input::placeholder{color:#aa9a83}

  button,.metal-link{
    font:600 14px/1.4 var(--display);
    color:var(--gold);
    cursor:pointer;
    padding:3px 10px;
    min-height:38px;
    border:9px solid transparent;
    border-image:url(/web/btn_kov.webp) 40 fill / 14px stretch;
    background:none;
    text-shadow:0 1px 3px #000;
    white-space:nowrap
  }

  button:hover,.metal-link:hover{filter:brightness(1.3)}
  button.danger{border-image-source:url(/web/btn_kov_zar.webp);color:#ffe6c4}

  form.inline{display:inline-flex;flex-wrap:wrap;gap:6px;align-items:center;margin:3px 8px 3px 0}
  form.row{display:flex;flex-wrap:wrap;gap:8px;align-items:center;margin:12px 0 4px}

  pre{
    white-space:pre-wrap;
    overflow-wrap:anywhere;
    font:13px/1.55 Consolas,monospace;
    margin:0;
    color:#d8ccb6
  }

  dl{display:grid;grid-template-columns:max-content 1fr;gap:4px 18px;margin:0}
  dt{color:var(--muted)}
  dd{margin:0;overflow-wrap:anywhere}

  /* Veřejná úvodní stránka */

  .intro{
    display:grid;
    grid-template-columns:minmax(0,1fr) minmax(0,1.08fr);
    gap:clamp(28px,5vw,80px);
    align-items:center;
    padding:clamp(18px,3vw,46px) clamp(0px,2vw,32px) 54px
  }

  .intro-copy{
    position:relative;
    isolation:isolate;
    text-shadow:0 2px 6px #000,0 0 14px #000
  }

  .intro-copy::before{
    content:"";
    position:absolute;
    z-index:-1;
    inset:-32px -14px;
    background:radial-gradient(ellipse at center,#09090bc9 10%,#09090b80 52%,transparent 75%);
    pointer-events:none
  }

  .eyebrow{
    margin:0 0 12px;
    color:var(--gold);
    font:600 13px/1.5 var(--display);
    letter-spacing:.16em;
    text-transform:uppercase
  }

  .intro h1{
    text-align:left;
    font-size:clamp(34px,3.55vw,56px);
    line-height:1.14;
    color:var(--light-gold);
    margin:0 0 20px;
    text-wrap:balance
  }

  .intro p:not(.eyebrow){
    font-size:clamp(17px,1.25vw,20px);
    line-height:1.55;
    margin:0 0 15px;
    max-width:56ch
  }

  .intro strong{color:#f3d9a8}
  .intro .availability{color:var(--muted);font-style:italic}
  .intro p.availability{font-size:16px;margin:13px 0 0}

  .actions{
    display:flex;
    align-items:center;
    flex-wrap:wrap;
    gap:10px 24px;
    margin-top:23px
  }

  .metal-link{
    display:inline-flex;
    align-items:center;
    justify-content:center;
    min-height:50px;
    padding:6px 18px;
    text-decoration:none;
    font-size:16px;
    color:#f4d398
  }

  .plain-link{font:600 15px/1.4 var(--display);padding:10px 0}

  .showcase{min-width:0;text-align:center}

  .showcase h2{
    padding:0 0 15px;
    font-size:15px;
    letter-spacing:.12em;
    color:var(--muted)
  }

  .hand{
    display:grid;
    grid-template-columns:repeat(3,minmax(0,1fr));
    align-items:start;
    gap:0;
    padding:34px 3% 30px;
    isolation:isolate
  }

  .sample{
    display:block;
    position:relative;
    min-width:0;
    color:var(--text);
    text-decoration:none;
    transform-origin:50% 95%;
    transition:transform .22s ease,filter .22s ease;
    filter:drop-shadow(0 12px 12px #000b)
  }

  .sample:first-child{transform:translateX(7%) rotate(-9deg)}
  .sample:nth-child(2){z-index:2;transform:translateY(-24px)}
  .sample:nth-child(3){transform:translateX(-7%) rotate(9deg)}

  .sample:hover,.sample:focus-visible{
    z-index:4;
    transform:translateY(-34px) scale(1.04);
    filter:drop-shadow(0 14px 15px #000)
  }

  .sample-inner{
    display:block;
    background:linear-gradient(#231c16c9,#0f0b0ef5),url(/web/kov_kamen.webp);
    background-clip:padding-box;
    border:13px solid transparent;
    border-image:url(/web/ram_tichy.webp) 26 / 13px stretch;
    padding:4px
  }

  .sample-art{
    display:block;
    width:100%;
    aspect-ratio:3/4;
    object-fit:cover;
    background:#171215;
    box-shadow:0 0 0 1px #87653d,0 0 0 3px #0b0809
  }

  .sample-name{
    display:flex;
    align-items:center;
    justify-content:center;
    min-height:3.3em;
    font:700 clamp(13px,1.18vw,18px)/1.22 var(--display);
    color:var(--light-gold);
    overflow-wrap:anywhere;
    padding:8px 0 2px
  }

  .sample .cost{justify-content:center;padding-bottom:5px;font-size:16px}
  .sample .cost img{width:22px;height:22px}

  .materials{
    display:flex;
    flex-wrap:wrap;
    align-items:center;
    justify-content:center;
    gap:10px 24px;
    margin:12px 0 0;
    padding:0;
    list-style:none
  }

  .materials li{
    display:flex;
    gap:7px;
    align-items:center;
    font:600 15px/1.3 var(--display);
    color:var(--text);
    text-shadow:0 2px 4px #000
  }

  .materials img{width:30px;height:30px;object-fit:contain;filter:drop-shadow(0 2px 3px #000)}

  .section-heading{
    display:flex;
    align-items:center;
    justify-content:center;
    gap:20px;
    margin:0 auto 10px;
    text-align:center
  }

  .section-heading::before,.section-heading::after{
    content:"";
    flex:1;
    height:1px;
    background:linear-gradient(90deg,transparent,#997442)
  }

  .section-heading::after{transform:scaleX(-1)}

  .section-heading h2{
    padding:0;
    font-size:clamp(23px,2.4vw,34px);
    text-wrap:balance
  }

  .season-info{
    display:flex;
    justify-content:center;
    align-items:center;
    flex-wrap:wrap;
    gap:6px 24px;
    margin:0 0 24px;
    text-align:center;
    font-size:17px
  }

  .season-info .muted{font-size:17px}
  .season-info strong{font-weight:700}

  /* Žebříčky */

  .leaderboards{
    display:grid;
    grid-template-columns:repeat(2,minmax(0,1fr));
    gap:0 24px;
    align-items:start
  }

  .standings{min-width:0}
  .standings .slab>.in{padding-inline:6px}
  .standings h2{text-align:center;padding-bottom:18px;font-size:23px}
  .standings .empty{text-align:center;font-size:16px;margin:10px 0 24px}

  .ranking th,.ranking td{padding-inline:7px}
  .ranking th{font-size:14px}
  .ranking .rank{width:40px}
  .ranking .who{min-width:0}
  .ranking .who>div{min-width:0}
  .ranking .who b{white-space:normal;overflow-wrap:anywhere}
  .ranking .who .muted{white-space:normal;overflow-wrap:anywhere}
  .ranking .big{font-size:17px}

  .ranking .top{
    --place:#dac6a9;
    --tint:#ad98721a;
    background:linear-gradient(90deg,var(--tint),transparent 90%)
  }

  .ranking .place-1{--place:#f4cf7d;--tint:#c091392e}
  .ranking .place-2{--place:#d3d9df;--tint:#b4becb1c}
  .ranking .place-3{--place:#dfa073;--tint:#b76f4426}

  .ranking .top td{padding-block:12px}
  .ranking .top .rank{
    color:var(--place);
    box-shadow:inset 3px 0 var(--place);
    text-shadow:0 2px 4px #000
  }

  .ranking .top .who img{border-color:var(--place)}
  .ranking .top b{color:var(--place);font-size:17px}
  .ranking .place-1 .big{color:#f6d991;font-size:20px}
  .ranking .compact-stats{display:none}

  /* Katalog karet */

  .catalog-head{text-align:center;margin:0 auto 28px;text-shadow:0 2px 6px #000}
  .catalog-head h1{font-size:clamp(32px,3.6vw,48px);margin-bottom:10px}
  .catalog-head p{font-size:18px;margin:0;color:var(--text)}

  .catalog-tools .slab{margin-bottom:16px}
  .catalog-tools .slab>.in{padding:6px 12px 10px}

  .filters{
    display:grid;
    grid-template-columns:1.5fr 1fr 1fr auto;
    gap:14px 20px;
    align-items:end
  }

  .filters label{
    display:flex;
    flex-direction:column;
    gap:6px;
    min-width:0;
    font:600 15px/1.4 var(--display);
    color:var(--gold)
  }

  .filters input,.filters select{
    width:100%;
    min-width:0;
    height:46px;
    padding:8px 12px;
    font:17px/1.3 var(--body);
    border-radius:0;
    background-color:#0a080a;
    box-shadow:inset 0 2px 8px #0009
  }

  .filters button{min-height:46px}
  .filters select{cursor:pointer}

  .catalog-result{
    display:flex;
    align-items:center;
    justify-content:space-between;
    gap:12px;
    flex-wrap:wrap;
    color:var(--muted);
    padding:0 6px 18px;
    font-size:16px
  }

  .catalog-result p{margin:0}
  .catalog-result strong{color:var(--gold)}
  .catalog-result a{font-size:15px}

  .card-grid{
    display:grid;
    grid-template-columns:repeat(4,minmax(0,1fr));
    gap:36px 26px;
    padding:0;
    margin:0;
    list-style:none
  }

  .card-entry{min-width:0;scroll-margin-top:24px}

  .game-card{
    position:relative;
    height:100%;
    display:flex;
    flex-direction:column;
    min-width:0;
    background:linear-gradient(#211a17d9,#100d0ff2),url(/web/kov_kamen.webp);
    background-clip:padding-box;
    border:16px solid transparent;
    border-image:url(/web/ram_tichy.webp) 26 / 16px stretch;
    box-shadow:0 10px 24px #0009
  }

  .card-entry:target .game-card{
    outline:2px solid var(--gold);
    outline-offset:5px;
    box-shadow:0 0 32px #c08d3b55
  }

  .card-picture{
    position:relative;
    margin:5px 5px 0;
    background:#0c090b;
    box-shadow:0 0 0 1px #927044,0 0 0 3px #090709;
    overflow:hidden
  }

  .card-picture>img{
    display:block;
    width:100%;
    aspect-ratio:4/3;
    object-fit:cover;
    object-position:center;
    transition:transform .35s ease
  }

  @media(hover:hover) and (prefers-reduced-motion:no-preference){
    .game-card:hover .card-picture>img{transform:scale(1.045)}
  }

  .card-info{padding:14px 9px 10px;flex:1;display:flex;flex-direction:column}

  .card-info h2{
    font-size:clamp(17px,1.42vw,21px);
    line-height:1.28;
    color:var(--light-gold);
    padding:0;
    text-align:center;
    overflow-wrap:anywhere;
    text-wrap:balance
  }

  .card-meta{
    display:flex;
    align-items:center;
    justify-content:space-between;
    gap:5px 12px;
    flex-wrap:wrap;
    margin:12px 0 10px;
    padding-bottom:10px;
    border-bottom:1px solid #644a2d
  }

  .cost{
    display:inline-flex;
    align-items:center;
    gap:5px;
    color:var(--text);
    font:600 16px/1.3 var(--display);
    font-variant-numeric:lining-nums tabular-nums
  }

  .cost img{
    display:block;
    flex:none;
    width:26px;
    height:26px;
    object-fit:contain;
    filter:drop-shadow(0 2px 2px #000)
  }

  .cost strong{font-size:20px;color:#f5e5c4}
  .cost .resource-name{font:15px/1.2 var(--body)}

  .rarity{
    font:600 12px/1.4 var(--display);
    letter-spacing:.045em;
    color:var(--muted)
  }

  .rarity-common{color:#c4c0ac}
  .rarity-rare{color:#9fc6e5}
  .rarity-epic{color:#d5b3e1}
  .rarity-legendary{color:#f2bd66}

  .card-description{
    color:var(--text);
    margin:0;
    font-size:16px;
    line-height:1.48;
    overflow-wrap:anywhere
  }

  .card-description strong{color:#f3d79c}
  .card-description.missing{color:var(--muted);font-style:italic;font-size:15px}

  .no-results{
    margin:40px auto;
    text-align:center;
    font-size:19px;
    color:var(--muted)
  }

  .back-top{text-align:center;margin:44px 0 0}
  .back-top a{display:inline-block;padding:10px;font:600 15px var(--display)}

  .public-footer{
    margin:48px auto 0;
    max-width:900px;
    text-align:center;
    color:var(--muted);
    font-size:15px
  }

  .public-footer p{margin:16px 0 0}

  @media(min-width:1650px){
    main.public{max-width:1540px}
    .card-grid{grid-template-columns:repeat(5,minmax(0,1fr))}
    .intro{padding-top:46px;padding-bottom:74px}
    .intro h1{font-size:58px}
    .intro p:not(.eyebrow){font-size:21px}
    .intro p.availability{font-size:17px}
    .ranking{font-size:16px}
  }

  @media(max-width:1190px){
    .leaderboards{grid-template-columns:minmax(0,1fr)}
    .standings .slab>.in{padding-inline:14px}
    .card-grid{grid-template-columns:repeat(3,minmax(0,1fr))}
    .intro{gap:30px;padding-inline:0}
    .materials{gap:10px 16px}
    .materials li{font-size:14px}
    .materials img{width:26px;height:26px}
  }

  @media(max-width:900px){
    .intro{grid-template-columns:minmax(0,1fr);gap:34px;padding-top:12px}
    .intro-copy{text-align:center;max-width:680px;margin:auto}
    .intro h1{text-align:center;font-size:clamp(32px,6vw,46px)}
    .intro p:not(.eyebrow){margin-inline:auto}
    .actions{justify-content:center}
    .showcase{width:100%;max-width:590px;margin:auto}
    .sample-name{font-size:17px}
    .filters{grid-template-columns:1fr 1fr}
    .filters .search-field{grid-column:1/-1}
    .filters button{grid-column:1/-1;justify-self:center;min-width:180px}
    .card-grid{gap:26px 18px}
    .game-card{border-width:13px;border-image-width:13px}
    .card-info{padding-inline:6px}
  }

  @media(max-width:760px){
    .card-grid{grid-template-columns:repeat(2,minmax(0,1fr))}
    .card-info h2{font-size:19px}
    nav{gap:2px 20px}
    nav a{font-size:15px}
  }

  @media(max-width:560px){
    header{padding:20px 10px 0}
    header img{width:min(310px,80vw)}
    nav{margin:7px auto 20px;gap:0 16px;padding-bottom:8px}
    nav a{font-size:14px;letter-spacing:.015em}
    main,main.public{padding-inline:12px}
    .slab{border-width:14px;border-image-width:14px;margin-bottom:20px}
    .slab>.in{padding:2px 4px 8px}
    .wl{display:none}
    dl{grid-template-columns:1fr}
    dd{margin-bottom:6px}

    .intro{padding:8px 3px 38px;gap:32px}
    .intro h1{font-size:clamp(29px,8vw,38px);margin-bottom:16px}
    .eyebrow{font-size:12px;letter-spacing:.1em}
    .intro p:not(.eyebrow){font-size:17px;line-height:1.48}
    .intro p.availability{font-size:15px}
    .actions{gap:4px 18px;margin-top:18px}
    .metal-link{font-size:15px;padding-inline:12px}
    .showcase h2{font-size:14px;padding-bottom:8px}
    .hand{padding:25px 3% 18px}
    .sample-inner{border-width:8px;border-image-width:8px;padding:2px}
    .sample-name{font-size:clamp(11px,3.1vw,15px);min-height:3.8em}
    .sample .cost{gap:3px;padding-bottom:2px}
    .sample .cost img{width:18px;height:18px}
    .sample .cost strong{font-size:16px}
    .sample:nth-child(2){transform:translateY(-15px)}
    .sample:hover,.sample:focus-visible{transform:translateY(-20px)}
    .materials{gap:10px 14px}
    .materials li{font-size:13px;gap:4px}
    .materials img{width:23px;height:23px}
    .section-heading{gap:10px}
    .season-info{font-size:16px;gap:4px 16px;margin-bottom:18px}
    .standings .slab>.in{padding-inline:2px}
    .standings h2{font-size:20px;padding:7px 0 12px}
    .ranking th,.ranking td{padding-inline:5px}
    .ranking .rank{width:30px;font-size:15px}
    .ranking .top .rank{font-size:19px}
    .ranking .who{gap:7px}
    .ranking .who img{width:32px;height:32px}
    .ranking .top .who img{width:38px;height:38px}
    .ranking .top b{font-size:16px}
    .ranking .big,.ranking .place-1 .big{font-size:16px}
    .ranking .who .muted{font-size:13px}
    .ranking .compact-stats{
      display:block;
      margin-top:4px;
      color:var(--muted);
      font:13px/1.35 var(--body)
    }

    .catalog-head{margin-bottom:20px}
    .catalog-head p{font-size:16px}
    .catalog-tools .slab>.in{padding:4px 6px 8px}
    .filters{gap:12px 10px}
    .filters label{font-size:13px}
    .filters input,.filters select{font-size:16px;padding-inline:7px}
    .filters button{min-height:44px}
    .catalog-result{font-size:15px;padding:0 2px 16px}
    .card-grid{gap:20px 12px}
    .game-card{border-width:10px;border-image-width:10px}
    .card-picture{margin:3px 3px 0}
    .card-info{padding:12px 4px 7px}
    .card-info h2{font-size:16px}
    .card-meta{gap:4px 7px;margin:9px 0;padding-bottom:8px}
    .cost{gap:3px}
    .cost img{width:22px;height:22px}
    .cost strong{font-size:17px}
    .cost .resource-name{font-size:14px}
    .rarity{font-size:11px;letter-spacing:0}
    .card-description,.card-description.missing{font-size:15px;line-height:1.42}
    .public-footer{margin-top:32px}
  }

  @media(max-width:379px){
    .card-grid{grid-template-columns:minmax(0,1fr);max-width:310px;margin-inline:auto}
    .game-card{border-width:14px;border-image-width:14px}
    .card-info{padding:14px 9px 10px}
    .card-info h2{font-size:20px}
    .card-description{font-size:16px}
    .filters{grid-template-columns:minmax(0,1fr)}
    .materials{display:grid;grid-template-columns:repeat(2,max-content)}
    .sample-name{font-size:11px}
    .ranking .who img{display:none}
  }

  @media(prefers-reduced-motion:reduce){
    .sample:hover,.sample:focus-visible{transform:none}
    .sample:first-child:hover,.sample:first-child:focus-visible{
      transform:translateX(7%) rotate(-9deg)
    }
    .sample:nth-child(2):hover,.sample:nth-child(2):focus-visible{
      transform:translateY(-24px)
    }
    .sample:nth-child(3):hover,.sample:nth-child(3):focus-visible{
      transform:translateX(-7%) rotate(9deg)
    }
  }

  @media(max-width:560px) and (prefers-reduced-motion:reduce){
    .sample:nth-child(2):hover,.sample:nth-child(2):focus-visible{
      transform:translateY(-15px)
    }
  }

  @media(forced-colors:active){
    .game-card,.sample-inner,.slab,button,.metal-link{
      border-image:none;
      border:2px solid CanvasText
    }
    nav a[aria-current]{border-color:LinkText}
    .ranking .top .rank{border-left:3px solid CanvasText}
  }
`;

const LINKS = [
  ['/', 'Úvod'],
  ['/cards', 'Karty'],
  ['/#leaderboard', 'Žebříček'],
  ['/season', 'Sezóny']
];

const ADMIN_LINKS = [
  ['/replays', 'Záznamy her'],
  ['/crash-logs', 'Pády aplikace'],
  ['/admin', 'Správa']
];

/**
 * Celá HTML stránka.
 * body je již sestavené důvěryhodné HTML, stejně jako v původním rozhraní.
 */
function page({ title, here, admin, wide, body }) {
  const links = [...LINKS, ...(admin ? ADMIN_LINKS : [])];

  const nav = links.map(([href, label]) => {
    const current = href === here ? ' aria-current="page"' : '';
    return `<a href="${esc(href)}"${current}>${esc(label)}</a>`;
  }).join('');

  const isPublic = here === '/' || here === '/cards';
  const classes = [wide ? 'wide' : '', isPublic ? 'public' : '']
    .filter(Boolean)
    .join(' ');

  const description = here === '/'
    ? 'Darkmage je karetní hra pro Android. Znič soupeřův hrad nebo dostav svůj. Prohlédni si karty a žebříčky hráčů.'
    : here === '/cards'
      ? 'Prohlédni si karty Darkmage. Vyhledávej podle názvu, suroviny a vzácnosti.'
      : '';

  return `<!DOCTYPE html>
<html lang="cs">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width,initial-scale=1">
  <meta name="theme-color" content="#0b0a0c">
  ${description ? `<meta name="description" content="${esc(description)}">` : ''}
  <title>Darkmage – ${esc(title)}</title>
  <link rel="icon" href="/web/trophy_icon.webp">
  <style>${CSS}</style>
</head>
<body>
  <a class="skip-link" href="#content">Přejít na obsah</a>
  <header>
    <a href="/" aria-label="Darkmage – úvod">
      <img src="/web/logo_darkmage_text.webp"
           width="863" height="170" alt="Darkmage">
    </a>
    <nav aria-label="Hlavní navigace">${nav}</nav>
  </header>
  <main id="content" tabindex="-1"${classes ? ` class="${esc(classes)}"` : ''}>
    ${body}
  </main>
</body>
</html>`;
}

/**
 * Kamenná deska.
 * title a body mohou obsahovat HTML sestavené serverem.
 * Zachovává kompatibilitu se stávající správou.
 */
const slab = (title, body) =>
  `<section class="slab"><div class="in">${title ? `<h2>${title}</h2>` : ''}${body}</div></section>`;

/**
 * Žebříček jednoho herního módu.
 * avatarOf(code) vrací název obrázku bez přípony.
 */
function ranking(title, list, avatarOf) {
  const safeTitle = esc(title);
  const players = Array.isArray(list) ? list : [];

  if (!players.length) {
    return `<div class="standings">${slab(
      safeTitle,
      '<p class="muted empty">Zatím nikdo nehrál.</p>'
    )}</div>`;
  }

  const row = p => {
    const avatar = typeof avatarOf === 'function' ? avatarOf(p.code) : '';
    const icon = typeof avatar === 'string' && /^player_icon_\d+$/.test(avatar)
      ? `<img src="/web/${esc(avatar)}.webp" width="38" height="38" alt="" loading="lazy" decoding="async">`
      : '';

    const games = Number(p.games);
    const wins = Number(p.wins);
    const pct = games > 0 && Number.isFinite(games) && Number.isFinite(wins)
      ? Math.round(wins / games * 100)
      : 0;

    const rank = Number(p.rank);
    const top = Number.isInteger(rank) && rank >= 1 && rank <= 3;
    const cls = top ? ` class="top place-${esc(rank)}"` : '';

    const code = p.code !== undefined && p.code !== null && p.code !== ''
      ? `<span class="muted">#${esc(p.code)}</span>`
      : '';

    const compact = `<span class="compact-stats">
      <span class="sr-only">Výhry a prohry </span>${esc(p.wins)} / ${esc(p.losses)}
      <span aria-hidden="true"> · </span>
      <span class="sr-only">Úspěšnost </span>${esc(pct)} %
    </span>`;

    return `<tr${cls}>
      <td class="rank">${esc(p.rank)}<span class="sr-only">. místo</span></td>
      <td>
        <div class="who">
          ${icon}
          <div>
            <b>${esc(p.name)}</b>
            ${code}
            ${compact}
          </div>
        </div>
      </td>
      <td class="n big">${esc(p.rating)}</td>
      <td class="n wl">${esc(p.wins)} / ${esc(p.losses)}</td>
      <td class="n wl">${esc(pct)} %</td>
    </tr>`;
  };

  const table = `<div class="scroll">
    <table class="ranking">
      <caption class="sr-only">Žebříček – ${safeTitle}</caption>
      <thead>
        <tr>
          <th scope="col"><span class="sr-only">Pořadí</span></th>
          <th scope="col">Hráč</th>
          <th scope="col" class="n">Rating</th>
          <th scope="col" class="n wl">Výhry / prohry</th>
          <th scope="col" class="n wl">Úspěšnost</th>
        </tr>
      </thead>
      <tbody>${players.map(row).join('')}</tbody>
    </table>
  </div>`;

  return `<div class="standings">${slab(safeTitle, table)}</div>`;
}

module.exports = { esc, page, slab, ranking, BASE };

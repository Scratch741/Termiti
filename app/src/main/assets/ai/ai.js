'use strict';(()=>{const DEF={},MOD={},TICHO=new Proxy(function(){},{get:(t,k)=>k==='prototype'?{}:()=>{},construct:()=>new Proxy({},{get:()=>()=>{}})});
const NAHR={fs:{readFileSync:()=>PRESETY},path:{join:(...a)=>a.join('/')},module:{_load:()=>TICHO},RatingSystem:{ratingSystem:TICHO},GameLogger:{GameLogger:TICHO,compactState:()=>null}};
const global=window,process={argv:[],env:{}},__dirname='';const PRESETY="\n\r\n    \"Útočník\" to mapOf(\r\n        \"166\" to 1,   // Kostlivec\r\n        \"020\" to 1,   // Beranidlo\r\n        \"022\" to 2,   // Přímý zásah\r\n        \"053\" to 1,   // Plamenomet\r\n        \"056\" to 1,   // Nájezdník\r\n        \"098\" to 2,   // Hod cihlou\r\n        \"109\" to 2,   // Rekrut\r\n        \"024\" to 2,   // Berserk\r\n        \"104\" to 2,   // Válečný trénink\r\n        \"023\" to 2,   // Dvojitý úder\r\n        \"054\" to 2,   // Válečný pochod\r\n        \"079\" to 1,   // Obléhání\r\n        \"188\" to 1,   // Lovec duší\r\n        \"078\" to 1,   // Upíří drak\r\n        \"051\" to 1,   // Drak\r\n        \"052\" to 1,   // Démon\r\n        \"C28\" to 1,   // Chaotická trofej\r\n        \"015\" to 2,   // Výcvikový tábor\r\n        \"038\" to 2,   // Vojenský rozkaz\r\n        \"069\" to 1,   // Dvojitý agent\r\n        \"099\" to 1,   // Temný přenos\r\n    )\n\n\r\n    \"Útočník2\" to mapOf(\r\n        \"100\" to 2,\r\n        \"104\" to 2,\r\n        \"143\" to 1,\r\n        \"136\" to 2,\r\n        \"037\" to 2,\r\n        \"078\" to 1,\r\n        \"051\" to 1,\r\n        \"022\" to 2,\r\n        \"076\" to 2,\r\n        \"046\" to 2,\r\n        \"098\" to 2,\r\n        \"056\" to 2,\r\n        \"026\" to 2,\r\n        \"024\" to 2,\r\n        \"052\" to 1,\r\n        \"059\" to 2,\r\n        \"087\" to 2,\r\n    )\n\n\r\n    \"Mágik\" to mapOf(\r\n        \"037\" to 2,\r\n        \"003\" to 2,\r\n        \"076\" to 2,\r\n        \"132\" to 2,\r\n        \"026\" to 2,\r\n        \"025\" to 2,\r\n        \"022\" to 2,\r\n        \"024\" to 2,\r\n        \"104\" to 2,\r\n        \"100\" to 2,\r\n        \"143\" to 1,\r\n        \"078\" to 1,\r\n        \"051\" to 1,\r\n        \"052\" to 1,\r\n        \"084\" to 3,\r\n        \"087\" to 2,\r\n        \"139\" to 1,\r\n    )\n\n\r\n    \"Obránce\" to mapOf(\r\n        \"037\" to 1,   // Rychlá magie\r\n        \"039\" to 1,   // Stavební boom\r\n        \"042\" to 2,   // Velký kamenolom\r\n        \"129\" to 1,   // Příprava\r\n        \"061\" to 2,   // Tunely\r\n        \"092\" to 2,   // Strategická výstavba\r\n        \"095\" to 3,   // Obchod s kamenem\r\n        \"D05\" to 2,   // Stavební plány\r\n        \"172\" to 1,   // Kamenická huť\r\n        \"084\" to 2,   // Velká oprava\r\n        \"089\" to 2,   // Architekt\r\n        \"122\" to 2,   // Stavební posila\r\n        \"086\" to 2,   // Zednická rota\r\n        \"087\" to 2,   // Pevnost\r\n        \"139\" to 1,   // Pohlcení hradeb\r\n        \"149\" to 1,   // Katedrála\r\n        \"060\" to 1,   // Chrám\r\n        \"096\" to 1,   // Nedobytná pevnost\r\n        \"097\" to 1,   // Obnova království\r\n    )\n\n\r\n    \"Sabotér\" to mapOf(\r\n        \"116\" to 1,\r\n        \"139\" to 1,\r\n        \"037\" to 2,\r\n        \"074\" to 2,\r\n        \"026\" to 2,\r\n        \"087\" to 2,\r\n        \"084\" to 2,\r\n        \"022\" to 2,\r\n        \"071\" to 1,\r\n        \"C31\" to 2,\r\n        \"069\" to 1,\r\n        \"016\" to 1,\r\n        \"C29\" to 2,\r\n        \"086\" to 2,\r\n        \"C19\" to 2,\r\n        \"C44\" to 2,\r\n        \"C35\" to 1,\r\n        \"046\" to 2,\r\n    )\n\n\r\n    \"Chaos\" to mapOf(\r\n        \"046\" to 1,   // Goblin\r\n        \"100\" to 2,   // Krvavý úder\r\n        \"C22\" to 2,   // Chaos manufaktura\r\n        \"C35\" to 1,   // Chaotická přeměna\r\n        \"114\" to 2,   // Chaotický mudrc\r\n        \"C44\" to 2,   // Daň z chaosu\r\n        \"C51\" to 1,   // Propadlina\r\n        \"C05\" to 2,   // Chaotický výbuch\r\n        \"C10\" to 1,   // Chaotický drak\r\n        \"L01\" to 1,   // Temný mág\r\n        \"037\" to 2,   // Rychlá magie\r\n        \"C25\" to 2,   // Nestabilní vír\r\n        \"C26\" to 1,   // Krvavá oběť\r\n        \"C24\" to 1,   // Temný rituál\r\n        \"C02\" to 1,   // Entropie\r\n        \"C03\" to 1,   // Chaotický důl\r\n        \"C29\" to 2,   // Bouřlivá mysl\r\n        \"099\" to 1,   // Temný přenos\r\n        \"092\" to 2,   // Strategická výstavba\r\n        \"064\" to 2,   // Zásobník\r\n    )\n\n    \"AI Chaos\" to mapOf(\r\n        \"C25\" to 2,\r\n        \"011\" to 1,\r\n        \"117\" to 2,\r\n        \"C24\" to 1,\r\n        \"C42\" to 1,\r\n        \"C02\" to 1,\r\n        \"C29\" to 1,\r\n        \"C30\" to 1,\r\n        \"100\" to 2,\r\n        \"092\" to 1,\r\n        \"064\" to 2,\r\n        \"083\" to 1,\r\n        \"063\" to 2,\r\n        \"085\" to 1,\r\n        \"139\" to 1,\r\n        \"C22\" to 1,\r\n        \"C35\" to 2,\r\n        \"C44\" to 2,\r\n        \"C11\" to 1,\r\n        \"C08\" to 1,\r\n        \"C05\" to 2,\r\n        \"L01\" to 1,\r\n    )\n\n    \"AI Útočník\" to mapOf(\r\n        \"004\" to 2,\r\n        \"037\" to 2,\r\n        \"C42\" to 1,\r\n        \"038\" to 1,\r\n        \"069\" to 1,\r\n        \"043\" to 2,\r\n        \"099\" to 2,\r\n        \"132\" to 2,\r\n        \"022\" to 2,\r\n        \"098\" to 2,\r\n        \"006\" to 2,\r\n        \"053\" to 1,\r\n        \"104\" to 1,\r\n        \"136\" to 1,\r\n        \"054\" to 2,\r\n        \"023\" to 1,\r\n        \"100\" to 2,\r\n        \"021\" to 1,\r\n        \"078\" to 1,\r\n        \"051\" to 1,\r\n    )\n\n    \"Iluzionista\" to mapOf(\r\n        \"037\" to 2,\r\n        \"111\" to 1,\r\n        \"C42\" to 1,\r\n        \"013\" to 2,\r\n        \"003\" to 2,\r\n        \"C41\" to 2,\r\n        \"C31\" to 2,\r\n        \"118\" to 1,\r\n        \"127\" to 2,\r\n        \"075\" to 2,\r\n        \"099\" to 2,\r\n        \"100\" to 2,\r\n        \"089\" to 2,\r\n        \"122\" to 2,\r\n        \"087\" to 2,\r\n        \"097\" to 1,\r\n        \"116\" to 2,\r\n    )\n\n    \"AI Obránce\" to mapOf(\r\n        \"004\" to 1,\r\n        \"011\" to 1,\r\n        \"037\" to 2,\r\n        \"014\" to 1,\r\n        \"074\" to 1,\r\n        \"042\" to 2,\r\n        \"044\" to 1,\r\n        \"075\" to 1,\r\n        \"099\" to 1,\r\n        \"129\" to 1,\r\n        \"095\" to 3,\r\n        \"005\" to 1,\r\n        \"093\" to 1,\r\n        \"122\" to 2,\r\n        \"089\" to 1,\r\n        \"086\" to 2,\r\n        \"087\" to 2,\r\n        \"032\" to 1,\r\n        \"085\" to 2,\r\n        \"139\" to 1,\r\n        \"097\" to 1,\r\n        \"140\" to 1,\r\n    )\n\n    \"Kolos\" to mapOf(\r\n        \"100\" to 2,\r\n        \"127\" to 2,\r\n        \"139\" to 1,\r\n        \"140\" to 1,\r\n        \"003\" to 2,\r\n        \"D05\" to 2,\r\n        \"092\" to 2,\r\n        \"044\" to 2,\r\n        \"037\" to 2,\r\n        \"095\" to 2,\r\n        \"089\" to 2,\r\n        \"059\" to 2,\r\n        \"087\" to 2,\r\n        \"022\" to 2,\r\n        \"026\" to 2,\r\n        \"011\" to 2,\r\n    )\n\n    \"Nekromant\" to mapOf(\r\n        \"004\" to 2,   // Magie\r\n        \"037\" to 2,   // Rychlá magie\r\n        \"162\" to 2,   // Hvězdná observatoř\r\n        \"167\" to 1,   // Vyvolání nemrtvých\r\n        \"016\" to 2,   // Velký pramen\r\n        \"076\" to 2,   // Vojenská základna\r\n        \"175\" to 1,   // Lich\r\n        \"128\" to 1,   // Archmág\r\n        \"152\" to 2,   // Nekromant\r\n        \"D04\" to 2,   // Bojová taktika\r\n        \"048\" to 2,   // Upír\r\n        \"181\" to 2,   // Kostlivý vojevůdce\r\n        \"169\" to 2,   // Kostěný drak\r\n        \"D05\" to 2,   // Stavební plány\r\n        \"084\" to 2,   // Velká oprava\r\n        \"174\" to 1,   // Oltář světla\r\n        \"087\" to 2,   // Pevnost\r\n    )\n\n    \"Aury\" to mapOf(\r\n        \"160\" to 3,   // Strážní oheň\r\n        \"157\" to 2,   // Cech stavitelů\r\n        \"174\" to 2,   // Oltář světla\r\n        \"172\" to 2,   // Kamenická huť\r\n        \"173\" to 2,   // Věčný plamen\r\n        \"162\" to 1,   // Hvězdná observatoř\r\n        \"037\" to 2,   // Rychlá magie\r\n        \"095\" to 3,   // Obchod s kamenem\r\n        \"042\" to 2,   // Velký kamenolom\r\n        \"089\" to 1,   // Architekt\r\n        \"122\" to 2,   // Stavební posila\r\n        \"086\" to 2,   // Zednická rota\r\n        \"087\" to 2,   // Pevnost\r\n        \"085\" to 2,   // Královská obnova\r\n        \"139\" to 1,   // Pohlcení hradeb\r\n        \"097\" to 1,   // Obnova království\r\n    )\n\n    \"Kletby\" to mapOf(\r\n        \"037\" to 2,   // Rychlá magie\r\n        \"C24\" to 2,   // Temný rituál\r\n        \"095\" to 3,   // Obchod s kamenem\r\n        \"176\" to 2,   // Pijavice\r\n        \"061\" to 1,   // Tunely\r\n        \"107\" to 2,   // Prokletí\r\n        \"089\" to 1,   // Architekt\r\n        \"122\" to 2,   // Stavební posila\r\n        \"C50\" to 1,   // Mor\r\n        \"042\" to 2,   // Velký kamenolom\r\n        \"185\" to 1,   // Temný kodex\r\n        \"183\" to 2,   // Strážní věže\r\n        \"086\" to 2,   // Zednická rota\r\n        \"087\" to 2,   // Pevnost\r\n        \"186\" to 1,   // Prokletá koruna\r\n        \"085\" to 2,   // Královská obnova\r\n        \"139\" to 1,   // Pohlcení hradeb\r\n        \"097\" to 1,   // Obnova království\r\n    )\n\n    \"Upíři\" to mapOf(\r\n        \"048\" to 2,   // Upír\r\n        \"104\" to 1,   // Válečný trénink\r\n        \"179\" to 1,   // Krvácení\r\n        \"023\" to 1,   // Dvojitý úder\r\n        \"100\" to 2,   // Krvavý úder\r\n        \"C45\" to 2,   // Chaotická šipka\r\n        \"C47\" to 1,   // Temná trhlina\r\n        \"004\" to 1,   // Magie\r\n        \"037\" to 2,   // Rychlá magie\r\n        \"C24\" to 2,   // Temný rituál\r\n        \"071\" to 1,   // Špión\r\n        \"C41\" to 1,   // Zrcadlo\r\n        \"016\" to 2,   // Velký pramen\r\n        \"176\" to 2,   // Pijavice\r\n        \"099\" to 2,   // Temný přenos\r\n        \"128\" to 1,   // Archmág\r\n        \"152\" to 1,   // Nekromant\r\n        \"084\" to 1,   // Velká oprava\r\n        \"087\" to 1,   // Pevnost\r\n        \"174\" to 2,   // Oltář světla\r\n        \"085\" to 1,   // Královská obnova\r\n    )\n\n    \"Prokletá pevnost\" to mapOf(\r\n        \"037\" to 2,   // Rychlá magie\r\n        \"137\" to 1,   // Zapomenutá poznámka\r\n        \"173\" to 2,   // Věčný plamen\r\n        \"014\" to 1,   // Kamenolom\r\n        \"039\" to 1,   // Stavební boom\r\n        \"171\" to 1,   // Svatyně\r\n        \"118\" to 1,   // Magický žolík\r\n        \"016\" to 2,   // Velký pramen\r\n        \"042\" to 2,   // Velký kamenolom\r\n        \"156\" to 1,   // Neprůrazná magie\r\n        \"099\" to 1,   // Temný přenos\r\n        \"172\" to 1,   // Kamenická huť\r\n        \"157\" to 2,   // Cech stavitelů\r\n        \"190\" to 2,   // Runový kameník\r\n        \"191\" to 2,   // Prokletá brána\r\n        \"062\" to 1,   // Obranná aliance\r\n        \"087\" to 1,   // Pevnost\r\n        \"174\" to 2,   // Oltář světla\r\n        \"085\" to 1,   // Královská obnova\r\n        \"139\" to 1,   // Pohlcení hradeb\r\n        \"097\" to 1,   // Obnova království\r\n        \"140\" to 1,   // Prastarý kolos\r\n    )\n\n    \"Pekelný nájezd\" to mapOf(\r\n        \"046\" to 1,   // Goblin\r\n        \"047\" to 3,   // Ogr\r\n        \"049\" to 2,   // Jed\r\n        \"007\" to 1,   // Silný úder\r\n        \"104\" to 1,   // Válečný trénink\r\n        \"023\" to 1,   // Dvojitý úder\r\n        \"079\" to 2,   // Obléhání\r\n        \"021\" to 1,   // Dělostřelectvo\r\n        \"051\" to 1,   // Drak\r\n        \"052\" to 1,   // Démon\r\n        \"C01\" to 2,   // Chaotická jiskra\r\n        \"C48\" to 2,   // Krvavý pakt\r\n        \"C49\" to 2,   // Krvavý měsíc\r\n        \"C05\" to 1,   // Chaotický výbuch\r\n        \"C06\" to 2,   // Bouře chaosu\r\n        \"C25\" to 1,   // Nestabilní vír\r\n        \"C28\" to 1,   // Chaotická trofej\r\n        \"015\" to 1,   // Výcvikový tábor\r\n        \"069\" to 1,   // Dvojitý agent\r\n        \"072\" to 1,   // Zbrojnice\r\n        \"C31\" to 1,   // Chaotický výměník\r\n        \"076\" to 1,   // Vojenská základna\r\n    )\n\n    \"Hydra\" to mapOf(\r\n        \"001\" to 1,   // Rychlý útok\r\n        \"132\" to 2,   // Zoufalý žold\r\n        \"136\" to 2,   // Poslední výpad\r\n        \"189\" to 2,   // Praporečník\r\n        \"104\" to 2,   // Válečný trénink\r\n        \"021\" to 1,   // Dělostřelectvo\r\n        \"154\" to 2,   // Hydra\r\n        \"145\" to 2,   // Žoldnéřská skupina\r\n        \"169\" to 2,   // Kostěný drak\r\n        \"012\" to 1,   // Mobilizace\r\n        \"137\" to 2,   // Zapomenutá poznámka\r\n        \"015\" to 2,   // Výcvikový tábor\r\n        \"167\" to 2,   // Vyvolání nemrtvých\r\n        \"168\" to 1,   // Nemrtvá legie\r\n        \"152\" to 1,   // Nekromant\r\n        \"175\" to 1,   // Lich\r\n        \"150\" to 2,   // Tajná zásoba\r\n        \"122\" to 1,   // Stavební posila\r\n        \"190\" to 1,   // Runový kameník\r\n    )\n\n    \"Lovci duší\" to mapOf(\r\n        \"196\" to 3,   // Otrávený šíp\r\n        \"104\" to 2,   // Válečný trénink\r\n        \"179\" to 2,   // Krvácení\r\n        \"188\" to 2,   // Lovec duší\r\n        \"021\" to 2,   // Dělostřelectvo\r\n        \"C35\" to 1,   // Chaotická přeměna\r\n        \"C50\" to 2,   // Mor\r\n        \"C51\" to 1,   // Propadlina\r\n        \"185\" to 1,   // Temný kodex\r\n        \"184\" to 1,   // Sinister\r\n        \"186\" to 1,   // Prokletá koruna\r\n        \"004\" to 1,   // Magie\r\n        \"C04\" to 1,   // Krádež chaosu\r\n        \"C26\" to 1,   // Krvavá oběť\r\n        \"C28\" to 1,   // Chaotická trofej\r\n        \"C24\" to 2,   // Temný rituál\r\n        \"041\" to 1,   // Magické trio\r\n        \"192\" to 2,   // Kniha kleteb\r\n        \"C02\" to 1,   // Entropie\r\n        \"107\" to 2,   // Prokletí\r\n    )\n\n    \"Krysař\" to mapOf(\r\n        \"201\" to 1,   // Krysař\r\n        \"133\" to 2,   // Zamořené krysy\r\n        \"C36\" to 2,   // Skrytá bomba\r\n        \"C44\" to 2,   // Daň z chaosu\r\n        \"C50\" to 2,   // Mor\r\n        \"C24\" to 2,   // Temný rituál\r\n        \"C22\" to 2,   // Chaos manufaktura\r\n        \"C35\" to 2,   // Chaotická přeměna\r\n        \"C29\" to 2,   // Bouřlivá mysl\r\n        \"C03\" to 1,   // Chaotický důl\r\n        \"037\" to 2,   // Rychlá magie\r\n        \"176\" to 2,   // Pijavice\r\n        \"095\" to 2,   // Obchod s kamenem\r\n        \"084\" to 2,   // Velká oprava\r\n        \"087\" to 2,   // Pevnost\r\n        \"085\" to 2,   // Královská obnova\r\n    )\n\n    \"Válečné prapory\" to mapOf(\r\n        \"027\" to 2,   // Válečné bubny\r\n        \"132\" to 1,   // Zoufalý žold\r\n        \"144\" to 2,   // Průlom\r\n        \"161\" to 2,   // Kovárna\r\n        \"189\" to 2,   // Praporečník\r\n        \"104\" to 2,   // Válečný trénink\r\n        \"158\" to 2,   // Polní tábor\r\n        \"054\" to 2,   // Válečný pochod\r\n        \"187\" to 2,   // Válečný kněz\r\n        \"169\" to 2,   // Kostěný drak\r\n        \"051\" to 1,   // Drak\r\n        \"037\" to 2,   // Rychlá magie\r\n        \"153\" to 1,   // Kámen mudrců\r\n        \"173\" to 1,   // Věčný plamen\r\n        \"043\" to 1,   // Výcvikové centrum\r\n        \"168\" to 2,   // Nemrtvá legie\r\n        \"076\" to 1,   // Vojenská základna\r\n        \"175\" to 1,   // Lich\r\n        \"099\" to 1,   // Temný přenos\r\n    )\n\n    \"Poslední z rodu\" to mapOf(\r\n        \"104\" to 1,   // Válečný trénink\r\n        \"188\" to 1,   // Lovec duší\r\n        \"079\" to 1,   // Obléhání\r\n        \"023\" to 1,   // Dvojitý úder\r\n        \"021\" to 1,   // Dělostřelectvo\r\n        \"143\" to 1,   // Velké zemětřesení\r\n        \"169\" to 1,   // Kostěný drak\r\n        \"078\" to 1,   // Upíří drak\r\n        \"051\" to 1,   // Drak\r\n        \"052\" to 1,   // Démon\r\n        \"037\" to 1,   // Rychlá magie\r\n        \"111\" to 1,   // Intuice\r\n        \"C41\" to 1,   // Zrcadlo\r\n        \"118\" to 1,   // Magický žolík\r\n        \"176\" to 1,   // Pijavice\r\n        \"016\" to 1,   // Velký pramen\r\n        \"076\" to 1,   // Vojenská základna\r\n        \"044\" to 1,   // Trifekta dolů\r\n        \"075\" to 1,   // Rozmach těžby\r\n        \"099\" to 1,   // Temný přenos\r\n        \"112\" to 1,   // Stavitel\r\n        \"089\" to 1,   // Architekt\r\n        \"063\" to 1,   // Věž strážní\r\n        \"174\" to 1,   // Oltář světla\r\n        \"032\" to 1,   // Citadela\r\n        \"087\" to 1,   // Pevnost\r\n        \"151\" to 1,   // Živá hradba\r\n        \"085\" to 1,   // Královská obnova\r\n        \"200\" to 1,   // Poslední svého rodu\r\n        \"060\" to 1,   // Chrám\r\n    )";
const req=n=>{n=n.split('/').pop().replace(/\.js$/,'');if(n in NAHR)return NAHR[n];if(MOD[n])return MOD[n].exports;if(!DEF[n])throw new Error('chybí modul '+n);const m=MOD[n]={exports:{}};DEF[n](m,m.exports,req);return m.exports};
DEF["cards"]=(module,exports,require)=>{'use strict';
/**
 * Databáze karet – portováno z Kotlin allCards v Gameviewmodel.kt
 * Formát řádku: [id, name, cost, costType, isCombo, effects[], rarity]
 */

// ── Effect helpers ────────────────────────────────────────────────────────────
const ar = (t,n)    => ({ type:'AddResource',       resType:t, amount:n });
const am = (t,n=1)  => ({ type:'AddMine',           resType:t, amount:n });
const bw = (n)      => ({ type:'BuildWall',          amount:n });
const bc = (n)      => ({ type:'BuildCastle',        amount:n });
const rcw = ()      => ({ type:'ResetCastleWall' });                  // hrad i hradby na hodnoty ze začátku hry (nahoru i dolů)
const uDk = ()      => ({ type:'UniqueDeck' });                       // podmínka: v lízacím balíčku nejsou dvě stejné karty
const cwtc= ()      => ({ type:'ConvertWallToCastle' });
const ap = (n)      => ({ type:'AttackPlayer',       amount:n });
const aw = (n)      => ({ type:'AttackWall',         amount:n });
const ac = (n)      => ({ type:'AttackCastle',       amount:n });
const sr = (t,n)    => ({ type:'StealResource',      resType:t, amount:n });
const dr = (t,n)    => ({ type:'DrainResource',      resType:t, amount:n });
const cd = (c,e)    => ({ type:'ConditionalEffect',  condition:c, effect:e });
const dm = (t,n=1)  => ({ type:'DestroyMine',        resType:t, amount:n });
const sc = (n=1)    => ({ type:'StealCard',          count:n });
const bn = (n=1)    => ({ type:'BurnCard',           count:n });
const ad = (id,n)   => ({ type:'AddCardsToDeck',     cardId:id, count:n });
const bca= (id,n)   => ({ type:'BoostCardAttack',    cardId:id, amount:n });
const aod= (id,n)   => ({ type:'AddToOpponentDeck',  cardId:id, count:n });
const exc= (id,c,w) => ({ type:'ExplodeCards',       cardId:id, castle:c, wall:w });   // Krysař: každá karta [id] v soupeřově ruce a balíčku zmizí a ubere mu hrad a hradby
const tod= (e)      => ({ type:'TrapOnDraw',          effect:e });
const dc = (n=1)    => ({ type:'DrawCard',           count:n });
const dbb= (n=1)    => ({ type:'DrawBoth',           count:n });
const cnp= (n=2)    => ({ type:'CloneNextPlayed',    count:n });
const sca= (n)      => ({ type:'StealCastle',        amount:n });
// X-kost efekty
const xap= (d=2)    => ({ type:'XScaledAttackPlayer', divisor:d });
const xac= (d=2)    => ({ type:'XScaledAttackCastle', divisor:d });
const xbc= (d=2)    => ({ type:'XScaledBuildCastle',  divisor:d });
const xdr= (tA,tB,d=2) => ({ type:'XScaledDualResource', typeA:tA, typeB:tB, divisor:d });
const swh= ()       => ({ type:'SwapHands' });
const rnh= ()       => ({ type:'RandomizeHands' });
const grc= (ct)     => ({ type:'GiveRandomCard', costType:ct });
const mhc= (d,opp=false) => ({ type:'ModifyHandCost', delta:d, ...(opp ? {targetOpponent:true} : {}) });
const dpc= (ct=null)=> ({ type:'DrawPerCardPlayed', ...(ct ? {cardType:ct} : {}) });
const grp= (t,n,ct=null) => ({ type:'GainResourcePerCardPlayed', resType:t, amount:n, ...(ct ? {cardType:ct} : {}) });
const gcp= (n,ct=null)   => ({ type:'GainCastlePerCardPlayed',   amount:n,             ...(ct ? {cardType:ct} : {}) });
const ss = ()            => ({ type:'ShapeShift' });
const cvM= (from,to)     => ({ type:'ConvertMine', from, to });
// Rozhodnutí
const dbo= (n=4)         => ({ type:'DecisionBurnOpponent',  picks:n });
const dct= (ct,n=4,cr=0) => ({ type:'DecisionChooseType',    cardType:ct, picks:n, ...(cr ? {costReduction:cr} : {}) });
const dfd= (n=4)         => ({ type:'DecisionFromDiscard',   picks:n });
const dfk= (n=4)         => ({ type:'DecisionFromDeck',      picks:n });
const dfkd=(n=4,cr=0)    => ({ type:'DecisionDrawFromDeck',  picks:n, ...(cr ? {costReduction:cr} : {}) });
const dmine= ()          => ({ type:'DecisionMine' });
const sj   = ()          => ({ type:'SmartJoker' });
const brk  = (n=1)       => ({ type:'Breakthrough', draw:n });
const ws   = ()          => ({ type:'WallStrike' });                       // útok za vlastní hradby, ty padnou na 0
const apd  = (n=1,every=1,base=0) => ({ type:'AttackPerDiscard', perCard:n, ...(every > 1 ? {every} : {}), ...(base ? {base} : {}) }); // útok za počet karet v odhazovacím balíčku (every = za každé N, base = útok navíc)
const ach  = (id,n)      => ({ type:'AddCardsToHand', cardId:id, count:n });                 // kopie karty rovnou do ruky
const exa  = (t=2)       => ({ type:'ExtendAuras', turns:t });                               // tvé aury vydrží o t kol déle
const rau  = ()          => ({ type:'RandomAura' });
const rcc  = (n,hand)     => ({ type:'RandomCurseCards', count:n, ...(hand ? {toHand:true} : {}) });       // n náhodných karet kleteb do ruky / balíčku
const dca  = (curse) => ({ type:'DecisionCastAura', picks:4, ...(curse ? {curse:true} : {}) }); // vyber auru / kletbu a hned ji spusť
const dsa  = (chaos=3)   => ({ type:'DecisionStealAura', chaos });         // ukradni soupeři auru; nemá-li žádnou, chaos
const dac  = ()          => ({ type:'DrawAuraCard' });                     // lízni kartu s aurou (když není, nelízne nic)
const rac  = (n,hand)    => ({ type:'RandomAuraCard', count:n, toHand:!!hand }); // n náhodných karet s aurou do ruky / balíčku
const rcu  = ()          => ({ type:'RandomCurse' });                                        // náhodná kletba na soupeře (RANDOM_CURSES)                                         // náhodná aura (RANDOM_AURAS v engine.js)
const wrd  = (t=1)       => ({ type:'Ward', turns:t });                    // aura: nemůžeš přijít o hrad ani hradby
const dcv  = ()          => ({ type:'DecisionConvertResource' });          // Kámen mudrců: celá zásoba suroviny → jiná
const dda  = ()          => ({ type:'DecisionDispelAura' });               // (dřív Očista) vyber auru a zruš ji
const ccl  = ()          => ({ type:'CleanseCurses' });                    // Očista: zruš všechny kletby na sobě
const dra  = ()          => ({ type:'DispelRandomAura' });                 // zruš soupeři náhodnou auru (ne kletbu)
const aura = (kind,t,n,opp=false) => ({ type:'AddAura', kind, turns:t, amount:n, ...(opp ? {onOpponent:true} : {}) }); // trvající efekt
const rpw  = (t,per)     => ({ type:'ResourcePerWall', resType:t, per });  // +1 suroviny za každých `per` hradeb
const mma  = (b,bon)     => ({ type:'MomentumAttack', base:b, bonusPerAttack:bon });
const psh  = ()          => ({ type:'PeekAndStealHand' });
const dcr  = (opts)      => ({ type:'DecisionChooseResource', options:opts });
const ddr  = (opts)      => ({ type:'DecisionChooseResource', options:opts, drain:true });   // vybranou surovinu ztratí soupeř
const dce  = (...opts)   => ({ type:'DecisionChooseEffect', options:opts });                 // Válečná rada: vyber jednu z možností (každá = seznam efektů)
const ddc  = (n=2,p=4)   => ({ type:'DecisionDiscardCopies', copies:n, picks:p });          // Kronikář věků: karta z odhazovacího balíčku → n kopií do balíčku

// Conditions
const rA  = (t,v) => ({ type:'ResourceAbove',           resType:t, threshold:v });
const rMO = (t)   => ({ type:'ResourceMoreThanOpponent', resType:t });
const oCu = ()    => ({ type:'OpponentCursed' });   // na soupeři je aspoň 1 kletba (Obří pavouk)
const wA  = (v)   => ({ type:'WallAbove',     threshold:v });
const wB  = (v)   => ({ type:'WallBelow',     threshold:v });
const cA  = (v)   => ({ type:'CastleAbove',   threshold:v });
const cB  = (v)   => ({ type:'CastleBelow',   threshold:v });

// ── Rarity max copies ─────────────────────────────────────────────────────────
const MAX_COPIES = { COMMON:3, RARE:2, EPIC:2, LEGENDARY:1 };

// ── Raw card data ─────────────────────────────────────────────────────────────
// [id, name, cost, costType, isCombo, effects, rarity]
const RAW = [
  // ── Útok (platí ATTACK) ──────────────────────────────────────────────────
  ['001','Rychlý útok',    2,'ATTACK',1,[ap(6)],               'COMMON'],
  ['008','Déšť šípů',      1,'ATTACK',1,[ac(3)],               'COMMON'],
  ['003','Ohnivá koule',   3,'MAGIC', 0,[ac(8)],               'RARE'],
  ['007','Silný úder',     4,'ATTACK',0,[ap(12)],              'COMMON'],
  ['006','Převaha síly',   3,'ATTACK',0,[cd(rMO('ATTACK'), ac(10))],   'RARE'],
  ['017','Válečný sekyrník',4,'ATTACK',0,[ap(8),sr('ATTACK',2)],       'RARE'],

  // ── Stavba (platí STONES) ────────────────────────────────────────────────
  ['002','Kamenná zeď',    3,'STONES',0,[bw(9), ar('STONES',1)],'COMMON'],
  ['010','Palisáda',       2,'STONES',0,[bw(6), ar('STONES',1)],'COMMON'],
  ['005','Posila hradu',   2,'STONES',0,[bc(5)],               'COMMON'],
  ['009','Pevné základy',  4,'STONES',0,[bc(8), ar('STONES',1)],'COMMON'],
  ['018','Mohutná věž',    5,'STONES',0,[bw(15)],              'RARE'],

  // ── Zdroje okamžité (platí MAGIC) ────────────────────────────────────────
  ['004','Magie',          0,'MAGIC', 1,[ar('MAGIC',2)],       'RARE'],
  ['011','Zásoby kamene',  1,'MAGIC', 1,[ar('STONES',3)],      'RARE'],
  ['012','Mobilizace',     1,'MAGIC', 1,[ar('ATTACK',3)],      'RARE'],

  // ── Doly (platí MAGIC) ───────────────────────────────────────────────────
  ['013','Magický pramen', 3,'MAGIC', 0,[am('MAGIC',1)],       'RARE'],
  ['014','Kamenolom',      3,'MAGIC', 0,[am('STONES',1)],      'RARE'],
  ['015','Výcvikový tábor',3,'MAGIC', 0,[am('ATTACK',1)],      'RARE'],
  ['016','Velký pramen',   5,'MAGIC', 0,[am('MAGIC',2)],       'EPIC'],

  // ── Útok – rozšíření ─────────────────────────────────────────────────────
  ['019','Zápalné šípy',   1,'ATTACK',1,[aw(5)],               'COMMON'],
  ['020','Beranidlo',      3,'ATTACK',1,[aw(12)],              'RARE'],
  ['021','Dělostřelectvo', 6,'ATTACK',0,[ap(15), aura('SHELLING',1,0,true)], 'RARE'],
  ['022','Přímý zásah',    3,'ATTACK',0,[ac(8)],               'RARE'],
  ['023','Dvojitý úder',   5,'ATTACK',0,[ac(7), ap(7)],        'EPIC'],
  ['024','Berserk',        4,'ATTACK',0,[cd(wB(5), ac(12))],   'RARE'],
  ['025','Protiútok',      3,'ATTACK',0,[cd(wB(10), ac(10))],  'RARE'],
  ['026','Odstřelovač',     3,'ATTACK',0,[ac(5), cd(rA('ATTACK',5), ac(5))], 'EPIC'],
  ['027','Válečné bubny',  2,'ATTACK',0,[ap(3), aura('DRUMS',2,2)], 'RARE'],

  // ── Stavba – rozšíření ───────────────────────────────────────────────────
  ['028','Záplata',        1,'STONES',1,[bc(3)],               'COMMON'],
  ['029','Opevnění',       2,'STONES',0,[bw(6),bc(3)],          'COMMON'],
  ['030','Kamenný val',    4,'STONES',0,[bw(13)],              'COMMON'],
  ['031','Renovace',       3,'STONES',0,[bc(7)],               'COMMON'],
  ['032','Citadela',       6,'STONES',0,[bc(13)],              'RARE'],
  ['033','Zemní val',      2,'STONES',0,[cd(wB(8), bw(11))],   'RARE'],
  ['034','Opravář',        3,'STONES',0,[cd(wA(15), bc(9))],   'RARE'],
  ['035','Základní kámen', 3,'STONES',0,[bw(6), bc(4)],        'COMMON',false,undefined,false,[ar('STONES',1)]],
  ['036','Hradní příkop',  3,'STONES',0,[bw(7), cd(cB(35), bw(5))], 'RARE'],

  // ── Zdroje – rozšíření ───────────────────────────────────────────────────
  ['037','Rychlá magie',   1,'MAGIC', 1,[ar('MAGIC',4)],       'RARE'],
  ['038','Vojenský rozkaz',3,'MAGIC', 1,[ar('ATTACK',6)],      'RARE'],
  ['039','Stavební boom',  3,'MAGIC', 1,[ar('STONES',6)],      'RARE'],
  ['040','Alchymie',       2,'MAGIC', 0,[cd(rA('MAGIC',4), ar('ATTACK',8))], 'RARE'],
  ['041','Magické trio',   3,'MAGIC', 1,[ar('MAGIC',2), ar('ATTACK',2), ar('STONES',2)], 'RARE'],

  // ── Doly – rozšíření ──────────────────────────────────────────────────────
  ['042','Velký kamenolom',5,'MAGIC', 0,[am('STONES',2)],      'EPIC'],
  ['043','Výcvikové centrum',5,'MAGIC',0,[am('ATTACK',2)],     'EPIC'],
  ['044','Trifekta dolů',  6,'MAGIC', 0,[am('MAGIC',1), am('ATTACK',1), am('STONES',1)], 'EPIC'],
  ['045','Očarované doly', 7,'MAGIC', 0,[am('MAGIC',3)],       'LEGENDARY'],

  // ── Útok – Arcomage / Mravenci inspirace ──────────────────────────────────
  ['046','Goblin',         1,'ATTACK',0,[ap(2), sr('MAGIC',1), ar('CHAOS',1)], 'RARE'],
  ['047','Ogr',            3,'ATTACK',0,[ap(9), ar('ATTACK',1)], 'COMMON'],
  ['048','Upír',           4,'ATTACK',1,[ap(6), ar('MAGIC',3)],        'RARE'],
  ['T48','Upír (zlatý)',   4,'ATTACK',1,[ap(6), ar('MAGIC',3)],        'RARE'],   // test: zlatá karta (úroveň 1)
  ['049','Jed',            3,'ATTACK',0,[ap(3), dr('MAGIC',3), ar('CHAOS',2)], 'RARE'],
  ['050','Podkopání hradeb',4,'ATTACK',0,[ap(8), dr('STONES',4)],       'RARE'],
  ['051','Drak',          11,'ATTACK',0,[ap(14), ac(8), ar('CHAOS',3)],'LEGENDARY'],
  ['052','Démon',         14,'ATTACK',0,[ac(18), ar('CHAOS',4)],       'LEGENDARY'],
  ['053','Plamenomet',     3,'ATTACK',0,[aw(10), ar('ATTACK',2)],      'COMMON'],
  ['054','Válečný pochod', 5,'ATTACK',0,[ap(13), ar('ATTACK',2)],      'RARE'],
  ['055','Poslední vzdor', 2,'ATTACK',0,[ap(3), ar('ATTACK',1), cd(wB(5), ac(8))], 'EPIC'],
  ['056','Nájezdník',      3,'ATTACK',0,[sr('ATTACK',3), ap(4)],       'RARE'],

  // ── Stavba – Arcomage / Mravenci inspirace ────────────────────────────────
  ['057','Bašta',          3,'STONES',0,[bw(3), bc(5)],         'COMMON'],
  ['058','Obranný val',    0,'STONES',1,[bw(4)],               'RARE'],
  ['059','Pevnostní hrad', 4,'STONES',0,[bw(4), bc(6), dr('ATTACK',1)], 'RARE'],
  ['060','Chrám',         10,'STONES',0,[bc(18), ar('STONES',2)], 'EPIC'],
  ['061','Tunely',         2,'STONES',0,[bc(4), aura('TUNNELS',1,0,true)], 'RARE'],
  ['062','Obranná aliance',5,'STONES',0,[bw(7), bc(5), ar('STONES',2)], 'RARE'],
  ['063','Věž strážní',    5,'STONES',0,[bw(11), am('STONES',1)],      'RARE'],
  ['064','Zásobník',       3,'STONES',0,[cd(cB(40), bc(10))],  'RARE'],

  // ── Sabotáž a krádež (platí MAGIC) ────────────────────────────────────────
  ['065','Zloděj',         2,'MAGIC', 0,[sr('ATTACK',4)],      'COMMON'],
  ['066','Kamenná daň',    2,'MAGIC', 0,[sr('STONES',4)],      'COMMON'],
  ['067','Sabotér',        2,'MAGIC', 0,[ddr(['MAGIC','ATTACK','STONES','CHAOS'].map(r => ({ resType:r, amount:4 })))], 'RARE'],
  ['068','Demoralizace',   2,'MAGIC', 0,[dr('ATTACK',4), dc(1)], 'RARE'],
  ['069','Dvojitý agent',  4,'MAGIC', 0,[sr('MAGIC',3), sr('ATTACK',3), ar('CHAOS',2)], 'EPIC'],
  ['070','Krize zásobování',4,'MAGIC',0,[dr('STONES',5), dr('ATTACK',5)], 'RARE'],
  ['071','Špión',          3,'MAGIC', 0,[sr('MAGIC',1), sr('ATTACK',1), sr('STONES',1), sr('CHAOS',1), ar('CHAOS',2)], 'EPIC'],

  // ── Zdroje + doly – Arcomage / Mravenci inspirace ──────────────────────────
  ['072','Zbrojnice',      4,'MAGIC', 0,[ar('ATTACK',2), am('ATTACK',1)], 'RARE'],
  ['073','Škola magie',    4,'MAGIC', 0,[ar('MAGIC',2), am('MAGIC',1)],   'RARE'],
  ['074','Tržiště',        4,'MAGIC', 1,[ar('MAGIC',3), ar('ATTACK',3), ar('STONES',3)], 'RARE'],
  ['075','Rozmach těžby',  6,'MAGIC', 0,[am('MAGIC',2), am('STONES',1)],  'EPIC'],
  ['076','Vojenská základna',6,'MAGIC',0,[am('ATTACK',2), am('STONES',1)],'EPIC'],
  ['077','Přeměna magie',  3,'MAGIC', 0,[cd(rA('MAGIC',8), ar('ATTACK',10))], 'RARE'],
  ['078','Upíří drak',    10,'ATTACK',0,[ac(10), sr('MAGIC',4), sr('ATTACK',4), ar('CHAOS',3)], 'LEGENDARY'],
  ['079','Obléhání',       5,'ATTACK',0,[ap(14), dr('MAGIC',3), ar('CHAOS',2)], 'EPIC'],
  ['080','Velkovýroba',   10,'MAGIC', 0,[am('MAGIC',2), am('ATTACK',2), am('STONES',2)], 'LEGENDARY'],

  // ── Stavba – nové posily (STONES buff) ─────────────────────────────────────
  ['129','Příprava',       1,'STONES',0,[bw(2),bc(2),{ type:'DiscountRandomCard', delta:2, cardType:'Stavba', count:1 }], 'RARE'],
  ['081','Rychlá hradba',  2,'STONES',1,[bw(7)],               'COMMON'],
  ['082','Masivní zeď',    6,'STONES',0,[bw(18)],              'RARE'],
  ['083','Nouzové opevnění',3,'STONES',0,[cd(wB(10), bw(14))], 'RARE'],
  ['084','Velká oprava',   4,'STONES',0,[bw(5), bc(7)],        'COMMON'],
  ['085','Královská obnova',7,'STONES',0,[bc(15)],             'RARE'],
  ['086','Zednická rota',  5,'STONES',0,[bw(8), bc(6)],        'RARE'],
  ['087','Pevnost',        6,'STONES',0,[bw(10), bc(8)],       'RARE'],
  ['088','Zesílené hradby',4,'STONES',0,[bw(10), cd(cA(30), bw(6))], 'RARE'],
  ['089','Architekt',      4,'STONES',0,[bw(5), am('STONES',1)],'RARE'],
  ['090','Rozšíření těžby', 7,'STONES',0,[am('STONES',2)],      'EPIC'],
  ['091','Barikády',       3,'STONES',0,[bw(9), dr('ATTACK',2)],'RARE'],
  ['092','Strategická výstavba',2,'STONES',0,[bw(5), dfkd()], 'EPIC'],
  ['093','Cihla na cihlu', 3,'STONES',1,[bc(5), gcp(3,'Stavba')],'EPIC'],
  ['094','Sklad materiálu',3,'STONES',1,[bw(6), ar('STONES',2)],'RARE'],
  ['095','Obchod s kamenem',2,'STONES',0,[ar('STONES',5)],     'COMMON'],
  ['096','Nedobytná pevnost',10,'STONES',0,[bw(18), bc(8)],    'LEGENDARY'],
  ['097','Obnova království',14,'STONES',0,[bc(25)],           'LEGENDARY'],

  // ── Chaos (platí CHAOS) ──────────────────────────────────────────────────
  ['C01','Chaotická jiskra',0,'CHAOS',1,[ar('CHAOS',2)],       'RARE'],
  ['C02','Entropie',        3,'MAGIC',0,[ar('CHAOS',5), dr('MAGIC',2)], 'RARE'],
  ['C03','Chaotický důl',   3,'MAGIC',0,[am('CHAOS',1)],       'LEGENDARY'],
  ['C04','Krádež chaosu',   1,'MAGIC',1,[sr('CHAOS',3)],       'RARE'],

  // Karty platící Chaosem – silné efekty
  ['C05','Chaotický výbuch',6,'CHAOS',0,[ac(14)],              'EPIC'],
  ['C06','Bouře chaosu',    6,'CHAOS',0,[ap(20)],              'EPIC'],
  ['C07','Chaotický štít',  4,'CHAOS',0,[bw(17)],              'RARE'],
  ['C08','Zázrak chaosu',   5,'CHAOS',0,[bc(15)],              'LEGENDARY'],
  ['C09','Chaotická krize', 7,'CHAOS',0,[aura('FREEZE',2,0,true)], 'LEGENDARY'],
  ['C10','Chaotický drak', 11,'CHAOS',0,[ap(15), ac(12)],      'LEGENDARY'],
  ['C11','Chaos a řád',     4,'CHAOS',0,[bc(8), bw(8)],        'RARE'],
  ['C12','Anarchie',        8,'CHAOS',0,[sr('MAGIC',5), sr('ATTACK',5), sr('STONES',5), sr('CHAOS',5)], 'LEGENDARY'],

  // ── Chaos – ničení dolů ───────────────────────────────────────────────────
  ['C13','Sabotáž',         5,'CHAOS',0,[dm('MAGIC',1),  aura('SABOTAGE',2,0,true)],                           'EPIC'],
  ['C14','Ničení kamenolomu',5,'CHAOS',0,[dm('STONES',1), aura('QUARRY_WRECK',2,0,true)],                          'EPIC'],
  ['C15','Zákeřnost',       5,'CHAOS',0,[dm('ATTACK',1), aura('TREACHERY',2,0,true)],                           'EPIC'],
  ['C16','Velká sabotáž',   7,'CHAOS',0,[dm('MAGIC',1), dm('STONES',1), aura('GREAT_SABOTAGE',2,0,true)], 'LEGENDARY'],

  // ── Chaos – krádež karet ──────────────────────────────────────────────────
  ['C17','Telekineze',      3,'CHAOS',0,[sc(1)],               'EPIC'],
  ['C18','Krádež osudu',    5,'CHAOS',0,[sc(2)],               'LEGENDARY'],
  ['C33','Krádež identity', 8,'CHAOS',0,[swh()],               'LEGENDARY'],
  ['C34','Shapeshifter',    0,'CHAOS',0,[ss()],                'EPIC'],
  ['C35','Chaotická přeměna',2,'CHAOS',0,[cvM('MAGIC','CHAOS')], 'EPIC'],
  ['C36','Skrytá bomba',    4,'CHAOS',0,[aod('C37',3)],          'EPIC'],
  ['C37','Bomba',           0,'CHAOS',0,[tod(ac(5))],             'COMMON', false, 0, true], // placeholder – vkládána pouze efektem C36
  ['C38','Explodovaná bomba',0,'CHAOS',0,[],                      'COMMON', false, 0, true], // placeholder po výbuchu, isPlaceholder:true
  ['C39','Velký zmatek',    7,'CHAOS',0,[rnh()],                  'LEGENDARY'],

  // ── Chaos – ničení karet ──────────────────────────────────────────────────
  ['C19','Spálená knihovna',4,'CHAOS',0,[bn(2)],               'EPIC'],
  ['C20','Prázdná mysl',    7,'CHAOS',0,[bn(3)],               'LEGENDARY'],

  // ── Chaos – přidání karet do balíčku ──────────────────────────────────────
  ['C21','Bezedný toulec',  1,'CHAOS',0,[ad('008',3)],         'RARE'],
  ['C22','Chaos manufaktura',2,'CHAOS',0,[ad('C05',2)],        'EPIC'],
  ['C23','Nepodařený experiment',1,'CHAOS',0,[ad('C34',3)],    'EPIC'],

  // ── Chaos – nové generátory ───────────────────────────────────────────────
  ['C24','Temný rituál',    2,'MAGIC', 1,[ar('CHAOS',5)],       'RARE'],
  ['C25','Nestabilní vír',  1,'MAGIC', 1,[ar('CHAOS',2), ar('MAGIC',2)], 'RARE'],
  ['C26','Krvavá oběť',     1,'MAGIC', 1,[ar('CHAOS',3)],       'RARE'],
  ['C27','Odraz magie',     2,'MAGIC', 0,[cd(rA('MAGIC',5), ar('CHAOS',7))], 'RARE'],
  ['C28','Chaotická trofej',1,'MAGIC', 1,[sr('ATTACK',2), ar('CHAOS',2)], 'RARE'],
  ['C29','Bouřlivá mysl',   5,'MAGIC', 0,[ar('CHAOS',3), am('CHAOS',1)], 'EPIC'],
  ['C30','Chrám chaosu',    7,'MAGIC', 0,[am('CHAOS',2)],       'LEGENDARY'],
  ['C31','Chaotický výměník',4,'MAGIC', 0,[ar('CHAOS',4), dr('MAGIC',2), dr('ATTACK',2), dr('STONES',2), dr('CHAOS',2)], 'EPIC'],
  ['C32','Vzájemná zkáza',  3,'CHAOS', 0,[ac(10), bc(-10)],     'EPIC'],

  // ── Lízni karet ───────────────────────────────────────────────────────────
  ['D01','Průzkumník',     2,'MAGIC', 1,[dc(1), dra()],        'RARE'],
  ['D02','Věštba',         3,'MAGIC', 0,[dc(2)],               'RARE'],
  ['D03','Kronika',        5,'MAGIC', 0,[dc(3)],               'EPIC'],
  ['D04','Bojová taktika', 2,'ATTACK',0,[ap(4), dc(1)],        'COMMON'],
  ['D05','Stavební plány', 2,'STONES',1,[bw(4), dc(1)],        'RARE'],
  ['D06','Elitní zvěd',    4,'ATTACK',0,[ap(8), dc(1)],        'COMMON'],
  ['D07','Tajná knihovna', 5,'MAGIC', 0,[dc(2), am('MAGIC',1)],'EPIC'],
  ['D08','Vize',           2,'MAGIC', 0,[dfkd(4,2)],            'RARE'],
  ['D09','Inspirace',      3,'MAGIC', 1,[dpc('Magie')],              'EPIC'],

  // ── Speciální útočné karty ────────────────────────────────────────────────
  ['098','Hod cihlou',     3,'ATTACK',0,[bw(-4), ap(11)],      'RARE'],
  ['099','Temný přenos',   8,'MAGIC', 0,[sca(10)],             'EPIC'],
  ['100','Krvavý úder',    6,'ATTACK',0,[ap(7), sca(4)],       'EPIC'],
  ['104','Válečný trénink',4,'ATTACK',0,[ap(5), am('ATTACK',1)],'RARE'],
  ['107','Prokletí',       4,'MAGIC', 0,[ap(3), ar('CHAOS',2), aura('HEX',2,2,true)], 'EPIC'],
  ['108','Likvidace',      3,'CHAOS', 0,[dbo()],               'EPIC'],
  ['109','Rekrut',         3,'ATTACK',1,[dct('Útok',4,2)],     'RARE'],
  ['110','Vzpomínka',      2,'MAGIC', 0,[dfd()],               'EPIC'],
  ['111','Intuice',        2,'MAGIC', 0,[dfk()],               'EPIC'],
  ['112','Stavitel',       3,'STONES',1,[dct('Stavba',4,2)],   'RARE'],

  ['113','Goblin šaman',    3,'MAGIC', 1,[dct('Magie',4,2)],   'RARE'],
  ['114','Chaotický mudrc', 3,'CHAOS', 1,[dct('Chaos',4,2)],   'RARE'],
  ['115','Studna vědomostí',2,'MAGIC', 1,[dbb(2)],             'EPIC'],
  ['116','Chaotická replikace',2,'CHAOS',1,[cnp(2)],           'EPIC'],
  ['117','Průzkum dolů',      2,'MAGIC',1,[dmine()],           'EPIC'],
  ['118','Magický žolík',    4,'MAGIC',1,[sj()],              'LEGENDARY'],
  ['119','Válečný pokřik',  4,'ATTACK',1,[ap(7),grc('ATTACK')],'EPIC'],
  ['120','Hromadná sleva',  2,'MAGIC', 0,[mhc(-1)],           'EPIC'],
  ['121','Kletba cen',      2,'CHAOS', 0,[aura('PRICE',1,1,true)], 'EPIC'],
  ['122','Stavební posila', 4,'STONES',1,[bc(7),grc('STONES')],'EPIC'],
  ['123','Momentum',        3,'ATTACK',0,[mma(2,4)],           'EPIC'],
  ['C40','Zákeřný špeh',   4,'CHAOS', 0,[psh()],              'EPIC'],
  ['C41','Zrcadlo',        3,'MAGIC', 1,[{ type:'Mirror' }], 'EPIC'],
  ['C42','Klon',           2,'MAGIC', 1,[{ type:'Clone'  }], 'LEGENDARY'],

  // ── Nové karty (2026) ─────────────────────────────────────────────────────
  ['124','Alchymistova volba', 2,'MAGIC', 1,[dcr([{resType:'MAGIC',amount:4},{resType:'ATTACK',amount:4},{resType:'STONES',amount:4},{resType:'CHAOS',amount:4}])], 'RARE'],
  ['125','Válečný zápal',      2,'ATTACK',0,[ap(5), aura('ZEAL',2,2)], 'RARE'],
  ['126','Magický proud',      2,'MAGIC', 0,[ar('CHAOS',3), aura('FLOW',2,2)], 'EPIC'],
  ['127','Pyroblast',          6,'MAGIC', 0,[ac(10),dr('MAGIC',2)],         'EPIC'],
  ['128','Archmág',            9,'MAGIC', 1,[dc(3),mhc(-2)],         'LEGENDARY'],

  // ── Temný mág – ikonická legenda ──────────────────────────────────────────
  ['L01','Temný mág',         13,'CHAOS', 0,[sr('MAGIC',3),sr('ATTACK',3),sr('STONES',3),ac(18),sca(5)], 'LEGENDARY'],

  // ── Nájezd ────────────────────────────────────────────────────────────────
  ['C43','Nájezd',             1,'ATTACK',1,[ap(2),{ type:'NextCardIsCombo' }], 'EPIC'],
  ['130','Rabování',           0,'ATTACK',1,[ar('ATTACK',2), ar('STONES',-2)],  'RARE'],

  // ── Daň z chaosu ──────────────────────────────────────────────────────────
  // Odměna za chaosovou převahu: základ je slabý úder, ale kdo má víc chaosu
  // než soupeř, urve si navíc kus hradu (poškození + léčení v jednom).
  ['C44','Daň z chaosu',      4,'CHAOS', 0,[ac(7), cd(rMO('CHAOS'), sca(4))], 'EPIC'],

  // ── Chaotická šipka ───────────────────────────────────────────────────────
  // Nejlevnější chaosový útok ve hře a jediná chaosová COMMON karta. Krádež
  // hradu = poškození i léčení, takže rozdíl ve skóre je 6 za jeden chaos –
  // vysoká efektivita na surovinu, ale malý dopad na slot (viz wiki/log.md).
  ['C45','Chaotická šipka',   1,'CHAOS', 1,[sca(3)], 'RARE'],

  // ── Invaze ────────────────────────────────────────────────────────────────
  ['131','Invaze',             7,'ATTACK',0,[ap(9), dm('STONES',1)], 'EPIC'],

  // ── X-kost karty ──────────────────────────────────────────────────────────
  ['101','Náhlá smrt',      0,'ATTACK',0,[xac(2)],             'LEGENDARY', true],
  ['102','Kamenný příval',  0,'STONES',0,[xbc(2)],             'LEGENDARY', true],
  ['103','Magické rozdělení',0,'MAGIC',0,[xdr('ATTACK','STONES',2)], 'LEGENDARY', true],

  // ── Mechanika "Zahození" (testovací karty) ──────────────────────────────────
  // discardEffects (11. pozice) = alternativní efekt spuštěný MÍSTO effects,
  // pokud hráč kartu zahodí místo zahraje. Viz wiki/mechanics/discard.md.
  ['132','Zoufalý žold',    2,'ATTACK',0,[ap(6)],              'RARE', false, undefined, false, [ar('ATTACK',3)]],

  // ── Mechanika "Zahození" (ostré karty) ───────────────────────────────────────
  ['133','Zamořené krysy',  3,'CHAOS', 0,[aod('134',3)],       'EPIC',   false, undefined, false, []],
  ['134','Zamořená Krysa',  3,'CHAOS', 0,[],                   'COMMON', false, 0,         true, [bc(-4),bw(-4)]], // placeholder – vkládána pouze efektem 133; bez play efektu, jen ukončí tah
  ['135','Osudová mince',   1,'CHAOS', 0,[sr('CHAOS',3)],      'EPIC',   false, undefined, false, [ar('CHAOS',2)]],
  ['136','Poslední výpad',  3,'ATTACK',0,[ap(10)],             'RARE',   false, undefined, false, [bw(-4)]],
  ['137','Zapomenutá poznámka',1,'MAGIC',0,[ar('MAGIC',2)],    'RARE', false, undefined, false, [dc(1)]],
  ['138','Podkopané valy',  3,'STONES',0,[bw(7),dr('STONES',3)],'RARE',  false, undefined, false, [bw(-5)]],
  ['139','Pohlcení hradeb', 8,'STONES',0,[cwtc()],             'LEGENDARY', false, undefined, false, [bc(-8)]],

  // ── Rituál kolosu: 3 kroky, každý zamíchá další do vlastního balíčku ─────────
  // 141 a 142 jsou placeholdery (nesbíratelné) – vkládá je jen předchozí krok.
  ['140','Prastarý kolos',  20,'STONES',0,[bw(15), bc(10), ad('141',1)], 'LEGENDARY'],
  ['141','Probuzení kolosu',20,'MAGIC', 0,[am('MAGIC'), am('ATTACK'), am('STONES'), ad('142',1)], 'LEGENDARY', false, 0, true],
  ['142','Úder kolosu',     20,'ATTACK',0,[ap(70)],              'LEGENDARY', false, 0, true],
  // Velké zemětřesení: zboří hradby OBĚMA stranám (40 = strop hradeb), pak útok 10 dopadne na hrad.
  ['143','Velké zemětřesení', 8,'ATTACK',0,[aw(40), bw(-40), ap(10)], 'LEGENDARY'],
  // 0.10.3
  ['144','Průlom', 3,'ATTACK',0,[ap(7), brk(1)], 'EPIC'],
  ['145','Žoldnéřská skupina', 7,'ATTACK',0,[ap(17)], 'RARE', false, undefined, false, [ar('ATTACK',3)]],
  ['146','Lámač bran', 6,'ATTACK',0,[aw(18), ap(6)], 'RARE'],
  ['147','Meteor', 7,'MAGIC',0,[aw(14), ac(8)], 'EPIC'],
  ['148','Obléhací věž', 8,'STONES',0,[bw(12), ap(10)], 'EPIC'],
  ['149','Katedrála', 9,'STONES',0,[bc(15), dc(2)], 'EPIC'],
  ['150','Tajná zásoba', 2,'STONES',0,[bw(6)], 'RARE', false, undefined, false, [dc(1)]],
  ['C46','Entropická vlna', 6,'CHAOS',0,[ac(7), dr('MAGIC',3), dr('ATTACK',3), dr('STONES',3), dr('CHAOS',3)], 'RARE'],
  ['C47','Temná trhlina', 9,'CHAOS',0,[ap(16), sca(6)], 'EPIC'],
  ['C48','Krvavý pakt',    1,'CHAOS',1,[bc(-4), ar('CHAOS',4), dc(1)], 'EPIC'],
  ['151','Živá hradba',    7,'STONES',0,[ws()], 'LEGENDARY', false, undefined, false, [bw(-8)]],
  ['152','Nekromant',     10,'MAGIC', 0,[apd(1)], 'EPIC'],
  ['153','Kámen mudrců',   2,'MAGIC', 1,[dcv()], 'LEGENDARY'],
  ['154','Hydra',          6,'ATTACK',0,[ap(15)], 'EPIC',   false, undefined, false, [ad('155',3)]],
  ['155','Hlava hydry',    2,'ATTACK',1,[ap(8)], 'COMMON', false, 0,         true,  []], // placeholder – vkládána jen zahozením Hydry
  ['156','Neprůrazná magie',5,'MAGIC',0,[wrd(1)], 'EPIC'],
  ['157','Cech stavitelů', 4,'STONES',0,[aura('MASONS',3,7)], 'RARE'],
  ['158','Polní tábor',    4,'ATTACK',0,[ap(5), aura('CAMP',2,5)], 'RARE'],
  ['C49','Krvavý měsíc',   4,'CHAOS', 0,[ap(8), aura('BLOOD_MOON',2,3)], 'EPIC'],
  ['159','Očista',         2,'MAGIC', 0,[ccl()], 'RARE', false, undefined, false, [ar('MAGIC',2)]],
  ['C50','Mor',            4,'CHAOS', 0,[ac(5), aura('PLAGUE',3,3,true)], 'RARE'],
  ['160','Strážní oheň',   3,'STONES',0,[bc(4), aura('BONFIRE',2,3)], 'COMMON'],
  ['161','Kovárna',        3,'ATTACK',0,[aura('FORGE',3,3)], 'COMMON'],
  ['162','Hvězdná observatoř',4,'MAGIC',0,[aura('OBSERVATORY',3,1)], 'RARE'],
  ['C51','Propadlina',     4,'CHAOS', 0,[ac(6), aura('SINKHOLE',3,6,true)], 'RARE'],
  ['163','Ochromení',      3,'MAGIC', 0,[aura('CRIPPLE',2,3,true)], 'RARE'],
  ['164','Válečná rada',   3,'ATTACK',1,[dce([ap(6)], [bw(8)], [ar('ATTACK',5)])], 'RARE'],
  ['165','Kronikář věků',  3,'MAGIC', 0,[ddc(2)], 'EPIC'],
  // 0.10.9 – archetypy Nekromant (kostlivci) a Aury
  ['166','Kostlivec',      1,'ATTACK',1,[ap(4)], 'COMMON'], // běžná karta (3 kopie); vkládají ji i Vyvolání nemrtvých, Nemrtvá legie, Kostěný drak, Lich
  ['167','Vyvolání nemrtvých',3,'MAGIC',0,[ach('166',3)], 'EPIC', false, undefined, false, [ad('166',2)]],
  ['168','Nemrtvá legie',  5,'MAGIC', 0,[aura('LEGION',3,5)], 'EPIC'],
  ['169','Kostěný drak',   8,'ATTACK',0,[apd(1,2,10)], 'EPIC'],
  ['170','Kniha zaklínadel',3,'MAGIC',1,[dct('AURA',4,2)], 'RARE'],
  ['171','Svatyně',        3,'MAGIC', 0,[aura('SHRINE',3,3)], 'COMMON'],
  ['172','Kamenická huť',  3,'STONES',0,[aura('QUARRY',3,3)], 'COMMON'],
  ['173','Věčný plamen',   2,'MAGIC', 1,[exa(2)], 'EPIC',   false, undefined, false, [rau()]],
  ['174','Oltář světla',   6,'STONES',0,[bc(6), aura('ALTAR',3,3)], 'EPIC'],
  ['176','Pijavice',       5,'MAGIC', 0,[aura('LEECH',3,3,true)], 'EPIC'],
  ['177','Prokletý idol',  2,'CHAOS', 0,[ap(3), rcu()], 'EPIC'],
  // 0.10.11 – karty do slabých cen (Kámen 1, Útok 2, Chaos 2, Útok 5, Kámen 5)
  ['178','Stavbyvedoucí',  1,'STONES',0,[bc(3), aura('FOREMAN',3,1)], 'RARE'],
  ['179','Krvácení',       4,'ATTACK',0,[ap(4), aura('BLEED',3,3,true)], 'RARE'],
  ['180','Krysí doupě',    2,'CHAOS', 0,[ac(4), aod('134',1)], 'RARE'],
  ['181','Kostlivý vojevůdce',5,'ATTACK',0,[ap(11), ach('166',2)], 'EPIC'],
  ['182','Hradní kaple',   5,'STONES',0,[bc(9), ccl()], 'RARE'],
  ['183','Strážní věže',   5,'STONES',0,[bw(13), aura('WATCH',2,3,true)], 'RARE'],
  // Sinister – hlavní záporák hráčovy staré hry „Sinister – Chaos a tma“ (Minecraft RPG server)
  ['184','Sinister',       6,'CHAOS', 0,[ap(8), rcu(), rcu(), rcu()], 'LEGENDARY'],
  // Archetyp kleteb: trvalé aury (∞) posilující kletby, které hráč sešle (castCurse v engine.js)
  ['185','Temný kodex',    5,'CHAOS', 0,[aura('CODEX',1,1), rcc(2,true)], 'LEGENDARY'],
  ['186','Prokletá koruna',7,'CHAOS', 0,[aura('CROWN',1,2), rcu(), rcc(3,false)], 'LEGENDARY'],
  ['187','Válečný kněz',   5,'ATTACK',0,[ap(9), rau()], 'EPIC'],   // archetyp aur: útok + náhodná aura (hratelný i sám v Super náhodném)
  // Podpora aur a kleteb (2026-12-22)
  ['188','Lovec duší',     5,'ATTACK',0,[ap(10), dca(true)], 'EPIC'],
  ['189','Praporečník',    3,'ATTACK',0,[ap(8), dac()], 'RARE',  false, undefined, false, [rac(1,true)]],
  ['190','Runový kameník', 4,'STONES',0,[bw(5), dca(false)], 'EPIC'],
  ['191','Prokletá brána', 4,'STONES',0,[bw(8), aura('CURSED_GATE',2,1)], 'EPIC'],
  ['192','Kniha kleteb',   3,'MAGIC', 1,[dct('CURSE',4,2)], 'RARE'],
  ['193','Probuzení run',  4,'MAGIC', 0,[dca(false)], 'EPIC',   false, undefined, false, [rac(2,false)]],
  ['194','Bořitel svatyní',3,'ATTACK',1,[ap(7), dra()], 'RARE'],
  ['195','Zloděj run',     4,'MAGIC', 0,[dsa(3)], 'EPIC'],
  // Běžné kletby (2026-12-23)
  ['196','Otrávený šíp',   2,'ATTACK',0,[ap(3), aura('POISON',2,2,true)], 'COMMON'],
  ['197','Rozbahněná cesta',3,'STONES',0,[bw(6), aura('MUD',2,2,true)], 'COMMON'],
  // Pavouci (2026-12-23)
  ['198','Obří pavouk',    4,'ATTACK',0,[ap(9), cd(oCu(), ap(7))], 'EPIC', false, undefined, false, [rcc(1,false)]],
  ['199','Pavoučí síť',    2,'ATTACK',0,[ap(4), aura('WEB',2,1,true)], 'EPIC'],
  ['200','Poslední svého rodu', 8,'STONES',0,[cd(uDk(), rcw())], 'LEGENDARY'],
  ['201','Krysař',         5,'CHAOS', 0,[aod('134',4), ad('202',1)], 'LEGENDARY'],
  ['202','Výbuch krys',    2,'CHAOS', 0,[exc('134',4,4)],       'LEGENDARY', false, 0, true], // zamíchá jen Krysař
  ['175','Lich',           7,'MAGIC', 0,[ap(8), ad('166',3), aura('LICH',1,4)], 'LEGENDARY'],
  // Karty jen pro bosse kampaně (isPlaceholder: nejsou ve sbírce, náhodných balíčcích ani nabídkách; v souboji je hráč může ukrást či zkopírovat)
  ['B01','Ohnivý kruh',4,'STONES',0,[bw(9), aura('CAMP',2,3)], 'EPIC', false, 0, true],
  ['B02','Shinta a Zage',5,'ATTACK',0,[ap(6), ap(6), aura('POISON',2,2,true)], 'EPIC', false, 0, true],
  ['B03','Dimenze stínů',5,'MAGIC',0,[aura('CRIPPLE',2,4,true), ach('166',2)], 'EPIC', false, 0, true],
  ['B04','Živým vstup zakázán',3,'CHAOS',0,[bn(1), aura('WEB',1,1,true)], 'EPIC', false, 0, true],
  ['B05','Nikam neutečeš',6,'ATTACK',0,[ap(15), aura('WEB',1,1,true)], 'EPIC', false, 0, true],
  ['B06','Krevní pečeť',7,'MAGIC',0,[sca(4), aura('LEECH',3,3,true)], 'LEGENDARY', false, 0, true],
  ['B07','Sinisterova pomoc',5,'STONES',0,[bc(9), aura('BONFIRE',2,3)], 'LEGENDARY', false, 0, true],
  ['B08','Morová cela',6,'CHAOS',0,[ac(6), aura('PLAGUE',3,3,true), aod('134',2)], 'EPIC', false, 0, true],
  ['B09','Budeme si hrát',4,'CHAOS',0,[aod('C37',2), ach('166',2)], 'EPIC', false, 0, true],
  ['B10','Pomsti mě, bratře',5,'ATTACK',0,[ap(9), cd(cB(25), ac(9))], 'EPIC', false, 0, true],
  ['B11','Černá ruka',6,'ATTACK',0,[ac(8), aura('PLAGUE',3,3,true)], 'EPIC', false, 0, true],
  ['B12','Povstaňte, bratři',5,'MAGIC',0,[ach('B17',1), ach('B18',1), rcu()], 'LEGENDARY', false, 0, true],
  ['B13','Čtyři akolyté',7,'CHAOS',0,[bc(5), ac(5), aura('CRIPPLE',2,3,true), rcu()], 'EPIC', false, 0, true],
  ['B14','Vysátá duše',5,'CHAOS',0,[sc(1), sca(4)], 'EPIC', false, 0, true],
  ['B15','Ash\'tor in\'ferno',7,'CHAOS',0,[ac(11), sr('MAGIC',2), sr('ATTACK',2), sr('STONES',2), sr('CHAOS',2)], 'LEGENDARY', false, 0, true],
  ['B16','Absolutní moc',5,'CHAOS',0,[bc(-6), am('MAGIC'), am('ATTACK'), am('STONES'), aura('BLOOD_MOON',2,3)], 'LEGENDARY', false, 0, true],
  ['B17','Duch Deathhanda',2,'ATTACK',1,[sca(4)], 'EPIC', false, 0, true],
  ['B20','Z jiné dimenze',7,'CHAOS',0,[ap(11), sc(1)], 'EPIC', false, 0, true],
  ['B19','Naštvaný Astaroth',6,'ATTACK',0,[ap(9), cd(cB(25), bc(12)), aura('CRIPPLE',2,3,true)], 'EPIC', false, 0, true],
  ['B18','Duch Blackhanda',2,'ATTACK',1,[ac(6)], 'EPIC', false, 0, true],
];

// ── Sestavení mapy ────────────────────────────────────────────────────────────
// discardEffects (11. pozice, volitelné): mechanika "Zahození" – efekty spuštěné
// MÍSTO [effects], pokud hráč kartu zahodí (swipe-to-discard) místo zahrání.
const ALL_CARDS = RAW.map(([id, name, cost, costType, isCombo, effects, rarity, isXCost, maxCopiesOverride, isPlaceholder, discardEffects]) => ({
  id, name, cost, costType, isCombo: !!isCombo, effects,
  rarity: rarity || 'COMMON',
  maxCopies: maxCopiesOverride !== undefined ? maxCopiesOverride : (MAX_COPIES[rarity || 'COMMON'] || 4),
  isXCost: !!isXCost,
  isPlaceholder: !!isPlaceholder,
  discardEffects: discardEffects || [],
  baseId: id    // pro instance je baseId = id šablony
}));

const CARD_MAP = new Map(ALL_CARDS.map(c => [c.id, c]));

/**
 * Karta, kterou rozhodnutí nad hromádkou (balíček, odhozené, ruka) nenabízí:
 * past (Bomba) nebo mrtvá karta bez efektu zahrání (Krysa, Explodovaná bomba).
 * Nesbíratelné kroky řetězu (Probuzení/Úder kolosu) jsou skutečné karty – nabízejí se.
 * Nabídky z celé databáze (Rekrut, Průzkum dolů…) dál vylučují každý isPlaceholder.
 * Zrcadlo Card.isPileJunk v Kotlinu.
 */
function isPileJunk(c) {
  return !!c.isPlaceholder &&
    (c.effects.length === 0 || c.effects.some(fx => fx.type === 'TrapOnDraw'));
}

/** Pomocné: resType prvního AddMine efektu karty, nebo null */
function mineResType(card) {
  const fx = card.effects.find(f => f.type === 'AddMine');
  return fx ? fx.resType : null;
}

/** Pomocné: je karta generátorem Chaosu? */
function isChaosGen(card) {
  return card.effects.some(f =>
    (f.type === 'AddResource' && f.resType === 'CHAOS') ||
    (f.type === 'AddMine'     && f.resType === 'CHAOS')
  );
}

/**
 * Sdílené jádro generátoru balíčků.
 * Opravy oproti staré verzi:
 *  • uniqueLimit odstraněn → celý pool se prochází, žádná karta není předem vyřazena
 *  • váha cost-0 zvýšena 0.45 → 0.80 (bezplatné karty jsou herně silné)
 *  • rarityCaps: strop celkového počtu karet dané vzácnosti v balíčku
 *    (zabraňuje 8+ různým Legendary kartám v jednom balíčku)
 */
/** Karty zakázané v supernáhodném módu (moc silné ve sdíleném balíčku). Klient: SUPER_RANDOM_BANNED v DeckGenerator.kt. */
const SUPER_RANDOM_BANNED = new Set(['152']);

function buildDeckCore(quota, totalTarget, rarityCaps, banned = new Set()) {
  const cards  = ALL_CARDS.filter(c => !c.id.startsWith('T') && !c.isPlaceholder && !banned.has(c.id));
  const counts = {};

  const total      = () => Object.values(counts).reduce((s, n) => s + n, 0);
  const countByCT  = ct => cards.filter(c => c.costType === ct)
                               .reduce((s, c) => s + (counts[c.id] || 0), 0);
  const rarityTotal = r => cards.filter(c => c.rarity === r)
                               .reduce((s, c) => s + (counts[c.id] || 0), 0);
  const chaosCount = ()  => cards.filter(isChaosGen)
                               .reduce((s, c) => s + (counts[c.id] || 0), 0);

  function tryAdd(card) {
    if (total() >= totalTarget) return false;
    const cur = counts[card.id] || 0;
    if (cur >= card.maxCopies) return false;
    const cap = rarityCaps[card.rarity];
    if (cap !== undefined && rarityTotal(card.rarity) >= cap) return false;
    counts[card.id] = cur + 1;
    return true;
  }

  function weight(card) {
    if (card.cost <= 1)  return card.cost === 0 ? 0.80 : 0.85;  // dříve 0.45
    if (card.cost <= 4)  return 1.00;
    return 0.55;
  }

  function weightedShuffle(pool) {
    return pool
      .map(c => ({ c, w: Math.random() * weight(c) }))
      .sort((a, b) => b.w - a.w)
      .map(x => x.c);
  }

  // Krok 1: povinný 1 důl pro každý hlavní zdroj
  for (const res of ['MAGIC', 'ATTACK', 'STONES']) {
    const cands = weightedShuffle(cards.filter(c => mineResType(c) === res));
    for (const c of cands) {
      if (countByCT(c.costType) >= (quota[c.costType] || 0)) continue;
      if (tryAdd(c)) break;
    }
  }

  // Krok 2: alespoň 3 chaos generátory
  const cgCands = weightedShuffle(cards.filter(isChaosGen));
  for (const c of cgCands) {
    if (chaosCount() >= 3) break;
    if (countByCT(c.costType) >= (quota[c.costType] || 0)) continue;
    tryAdd(c);
  }

  // Krok 3: doplnit každý bucket na kvótu
  // Prochází celý pool opakovaně (max 4 průchody = COMMON.maxCopies).
  // tryAdd() zastaví přidávání jakmile karta dosáhne maxCopies nebo rarity-cap.
  for (const [ct, target] of Object.entries(quota)) {
    const pool = weightedShuffle(cards.filter(c => c.costType === ct));
    if (!pool.length) continue;
    for (let pass = 0; pass < 4; pass++) {
      if (countByCT(ct) >= target || total() >= totalTarget) break;
      for (const c of pool) {
        if (countByCT(ct) >= target || total() >= totalTarget) break;
        tryAdd(c);
      }
    }
  }

  // Krok 4: filler do cíle
  if (total() < totalTarget) {
    const filler = weightedShuffle(cards);
    for (let pass = 0; pass < 4; pass++) {
      if (total() >= totalTarget) break;
      for (const c of filler) {
        if (total() >= totalTarget) break;
        tryAdd(c);
      }
    }
  }

  // Rozložit counts → instance pole
  const deck = [];
  for (const [id, n] of Object.entries(counts)) {
    const tmpl = CARD_MAP.get(id);
    if (tmpl) for (let i = 0; i < n; i++) deck.push(makeInstance(tmpl));
  }
  return shuffle(deck);
}

/**
 * Vyvážený náhodný balíček – 30 karet (9/9/9/3).
 * Rarity stropy: LEGENDARY ≤ 2, EPIC ≤ 6, RARE ≤ 12.
 */
function balancedDeck() {
  return buildDeckCore(
    { CHAOS: 3, MAGIC: 9, ATTACK: 9, STONES: 9 },
    30,
    { LEGENDARY: 2, EPIC: 6, RARE: 12 }
  );
}

/**
 * Super náhodný balíček – 50 karet (15/15/15/5).
 * Rarity stropy: LEGENDARY ≤ 4, EPIC ≤ 10, RARE ≤ 20.
 */
function superBalancedDeck() {
  return buildDeckCore(
    { CHAOS: 5, MAGIC: 15, ATTACK: 15, STONES: 15 },
    50,
    { LEGENDARY: 4, EPIC: 10, RARE: 20 },
    SUPER_RANDOM_BANNED
  );
}

/** Původní čistě náhodný balíček (zachován pro zpětnou kompatibilitu) */
function randomDeck() {
  const all  = ALL_CARDS.filter(c => !c.isPlaceholder);   // bez vkládaných karet a karet bossů kampaně
  const pool = [...all, ...all];
  for (let i = pool.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [pool[i], pool[j]] = [pool[j], pool[i]];
  }
  return pool.slice(0, 30).map(c => makeInstance(c));
}

/**
 * Ověří balíček od klienta. Vrací null, když je v pořádku, jinak důvod (česky, pro hráče).
 * Kontroluje 30 karet, známá ID, jen karty, které jdou dát do balíčku, a maxCopies.
 */
function validateDeckIds(baseIds) {
  if (!Array.isArray(baseIds) || baseIds.length !== 30) return 'Balíček musí mít přesně 30 karet.';
  const counts = {};
  for (const id of baseIds) {
    const tmpl = CARD_MAP.get(id);
    if (!tmpl) return 'Balíček obsahuje kartu, kterou server nezná. Aktualizuj aplikaci.';
    // Jen karty, které jdou dát do balíčku v klientu (DeckBuilderScreen): žádné zástupné /
    // nesbíratelné (fáze rituálu 141/142, Krysa, Explodovaná bomba…) ani pasti (TrapOnDraw).
    if (tmpl.isPlaceholder || tmpl.effects.some(fx => fx.type === 'TrapOnDraw'))
      return `Karta ${tmpl.name} nejde dát do balíčku.`;
    counts[id] = (counts[id] || 0) + 1;
    if (counts[id] > tmpl.maxCopies) return `Karta ${tmpl.name} je v balíčku víckrát, než je dovoleno (max. ${tmpl.maxCopies}).`;
  }
  return null;
}

/** Sestaví balíček z ID. Neplatný (neměl by projít QUEUE_JOIN) → náhodný jako pojistka. */
function buildDeckFromIds(baseIds) {
  const problem = validateDeckIds(baseIds);
  if (problem) {
    console.warn(`[buildDeckFromIds] FAIL: ${problem} → fallback na náhodný`);
    return randomDeck();
  }
  const cards = baseIds.map(id => makeInstance(CARD_MAP.get(id)));
  shuffle(cards);
  console.log(`[buildDeckFromIds] OK: sestaven balíček ${cards.length} karet`);
  return cards;
}

let _instanceCounter = 0;
function makeInstance(tmpl) {
  return { ...tmpl, id: `${tmpl.id}_${++_instanceCounter}`, baseId: tmpl.id };
}

function shuffle(arr) {
  for (let i = arr.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [arr[i], arr[j]] = [arr[j], arr[i]];
  }
  return arr;
}

module.exports = { ALL_CARDS, CARD_MAP, isPileJunk, randomDeck, balancedDeck, superBalancedDeck, buildDeckFromIds, validateDeckIds, makeInstance, shuffle, MAX_COPIES };

};
DEF["engine"]=(module,exports,require)=>{'use strict';
/**
 * Herní engine – portováno z GameLogic.kt + PlayerState.kt + GameState.kt
 * Veškerá logika je čistá (bez side-effectů na síťovou vrstvu).
 */
const { ALL_CARDS, CARD_MAP, makeInstance, shuffle } = require('./cards');

const MAX_RESOURCE = 999;
const MAX_MINES    = 99;
// Strop hradu – nad každým cílem výhry (constructed 100 + 5 z pasivních schopností),
// jinak by se stavbou nedalo vyhrát. Stejně jako MAX_CASTLE v PlayerState.kt.
const MAX_CASTLE   = 150;
/** Výchozí strop hradeb (náhodné módy). Constructed má nižší – viz GameSession.startGame. */
const MAX_WALL     = 40;

// ── PlayerState ───────────────────────────────────────────────────────────────

function createPlayerState(deckCards, startCastle = 30, maxWall = MAX_WALL) {
  return {
    castleHP: startCastle,
    wallHP:   Math.min(15, maxWall),
    /** Hodnoty na začátku hry i s pasivními schopnostmi (Poslední svého rodu). */
    startCastle, startWall: Math.min(15, maxWall),
    /** Strop hradeb – 40 ve všech módech (MAX_WALL). */
    maxWall,
    resources: { MAGIC: 0, ATTACK: 0, STONES: 0, CHAOS: 0 },
    mines:     { MAGIC: 1, ATTACK: 1, STONES: 1 },
    /** Odložené suroviny – aplikují se po N kolech. */
    pendingResources: [],
    deck:  [...deckCards],
    hand:  [],
    discardPile: [],
    lastPlayedType: null,
    /** Maximální velikost ruky – výchozí 7, extra_hand_card → 8. */
    maxHandSize: 7,
    /** Aktivní DrawPerCardPlayed filtry ('' = libovolný typ, 'Magie' = jen Magie); sčítají se
     *  (Inspirace + Archmág = 2 líznutí za kartu Magie). Resetuje se při přechodu na nový tah. */
    drawCardOnPlay: [],
    /** Seznam aktivních GainResourcePerCardPlayed efektů pro toto kolo. */
    gainResourcePerCardPlayed: [],
    /** Seznam aktivních GainCastlePerCardPlayed efektů pro toto kolo. */
    gainCastlePerCardPlayed: [],
    /** true = příští karta se chová jako combo (neukončí tah). Spotřebuje se po zahraní příští karty. */
    nextCardIsCombo: false,
    /** Trvající efekty (aury): [{ kind:'WARD', turnsLeft }], max MAX_AURAS. */
    auras: [],
    fatigueOn: true,
    fatigue: 0
  };
}

/**
 * Odvodí kategoriový typ karty (odpovídá Card.type v Kotlinu).
 * Karty s efektem AddMine → "Důl"; jinak dle costType.
 */
// Typ, který karta ukazuje v aplikaci (CardPresentation.kt), kde se liší od pravidla níž.
// Bez toho počítaly typové efekty online jinak než offline (Inspirace, Cihla na cihlu,
// Stavitel, Chaotický mudrc, Stavební posila…).
const CARD_TYPE_OVERRIDES = {
  C07: 'Stavba', C08: 'Stavba', C11: 'Stavba',   // chaosové stavby
  C35: 'Důl',                                    // Chaotická přeměna (mění důl)
  C28: 'Chaos', C31: 'Chaos', C41: 'Chaos', C42: 'Chaos',  // placené magií, ale chaosové
  '141': 'Magie',                                // Probuzení kolosu
};

function deriveCardType(card) {
  const base = card.baseId || card.id;
  if (CARD_TYPE_OVERRIDES[base]) return CARD_TYPE_OVERRIDES[base];
  const hasMine = card.effects && card.effects.some(e => e.type === 'AddMine');
  if (hasMine) return 'Důl';
  switch (card.costType) {
    case 'ATTACK': return 'Útok';
    case 'STONES': return 'Stavba';
    case 'MAGIC':  return 'Magie';
    case 'CHAOS':  return 'Chaos';
    default:       return card.costType;
  }
}

/**
 * Volá se na začátku každého tahu hráče:
 * 1. Aplikuje odložené suroviny, které dozrály (turnsLeft → 0).
 * 2. Generuje produkci dolů (přeskočí zablokované a sníží čítač).
 */
const MAX_AURAS = 3;   // zvlášť aury a zvlášť kletby (CURSE_AURAS): každých nejvýš 3
/** Neprůrazná magie: hrad ani hradby teď nemohou klesnout. */
function isWarded(state) { return (state.auras || []).some(a => a.kind === 'WARD' && a.turnsLeft > 0); }
/**
 * Přidá auru/kletbu. Aury a kletby na hráči mají každé svých MAX_AURAS míst: stejný druh jen obnoví kola
 * (a hodnotu), nový druh se při plných místech nevejde a propadne (vrací false). Klient PlayerState.addAura.
 */
function addAura(state, kind, turns, amount = 0) {
  state.auras = state.auras || [];
  const a = state.auras.find(x => x.kind === kind);
  if (a) { a.turnsLeft = Math.max(a.turnsLeft, turns); a.amount = Math.max(a.amount || 0, amount); return true; }
  const curse = CURSE_AURAS.has(kind);
  if (state.auras.filter(x => CURSE_AURAS.has(x.kind) === curse).length >= MAX_AURAS) return false;
  state.auras.push({ kind, turnsLeft: turns, amount });
  return true;
}
/** Aury, které jde ukrást (kletby ne, dosluhující také ne). Klient stealableAuras. */
function stealableAuras(p) { return (p.auras || []).filter(a => !CURSE_AURAS.has(a.kind) && a.turnsLeft > 0); }
/**
 * Sešle kletbu [kind] na [opponent] za hráče [self]. Temný kodex (aura CODEX, ∞) přidá kola.
 * Sílu Prokleté koruny řeší až tik (cursePower) – platí i pro kletby seslané dřív. Klient castCurse.
 */
function castCurse(self, opponent, kind, turns, amount = 0) {
  const extra = (self.auras || []).filter(a => a.turnsLeft > 0 && a.kind === 'CODEX').reduce((n, a) => n + (a.amount || 0), 0);
  return addAura(opponent, kind, turns + extra, amount);
}
/** Prokletá koruna (CROWN, ∞) u toho, kdo kletbu seslal (caster): kletba tikne 2× silněji (kletby na doly sílu nemají). Klient cursePower. */
function cursePower(a, caster) {
  return (CURSE_AURAS.has(a.kind) && (a.amount || 0) > 0 && ((caster && caster.auras) || []).some(x => x.kind === 'CROWN' && x.turnsLeft > 0))
    ? { ...a, amount: a.amount * 2 } : a;
}
/** Karty, které sesílají kletbu – pro Temný kodex / Prokletou korunu (bez nich samých). Klient curseCardPool. */
const CURSE_CARD_EXCLUDE = new Set(['185', '186']);
function curseCardPool() {
  return ALL_CARDS.filter(c => !c.isPlaceholder && !CURSE_CARD_EXCLUDE.has(c.id) &&
    c.effects.some(e => (e.type === 'AddAura' && e.onOpponent && CURSE_AURAS.has(e.kind))));
}
/** Zrcadlo / Klon, který neměl co kopírovat – kopírovat ho by se zacyklilo. Klient Card.isCopyCard. */
function isCopyCard(c) { return c.effects.some(e => e.type === 'Mirror' || e.type === 'Clone'); }
/** Karta s aurou na hráče (ne kletba). Klient Card.isAuraCard. */
function isAuraCard(c) { return c.effects.some(e => (e.type === 'AddAura' && !e.onOpponent) || e.type === 'Ward'); }
/**
 * Nabídka DecisionCastAura: [{ kind, turns, amount }] – co se na cíl vejde, přednostně druhy, které tam nejsou. Klient castChoices.
 */
function castChoices(fx, self, opponent) {
  const auras = (fx.curse ? opponent : self).auras || [];
  const has   = k => auras.some(a => a.kind === k);
  const slot  = auras.filter(a => CURSE_AURAS.has(a.kind) === !!fx.curse).length < MAX_AURAS;
  return shuffle((fx.curse ? RANDOM_CURSES : RANDOM_AURAS).map(([kind, turns, amount]) => ({ kind, turns, amount })))
    .filter(p => slot || has(p.kind)).sort((x, y) => has(x.kind) - has(y.kind)).slice(0, fx.picks || 3);
}
/** Provede volbu z castChoices. */
function castChosenAura(fx, cast, self, opponent) {
  if (fx.curse) castCurse(self, opponent, cast.kind, cast.turns, cast.amount);
  else addAura(self, cast.kind, cast.turns, cast.amount);
}

/** Kletby blokující doly (dřív BlockMine): druh → blokované doly. Klient MINE_BLOCK_AURAS. */
const MINE_BLOCK_AURAS = { SHELLING: ['STONES'], TUNNELS: ['ATTACK'], SABOTAGE: ['MAGIC'], QUARRY_WRECK: ['STONES'],
  TREACHERY: ['ATTACK'], GREAT_SABOTAGE: ['MAGIC', 'STONES'], FREEZE: ['MAGIC', 'ATTACK', 'STONES', 'CHAOS'] };
/** Kolik kol je který důl ještě zablokovaný kletbou – jen pro zobrazení (starší klienti čtou mineBlockedTurns). */
function mineBlockedTurns(state) {
  const out = { MAGIC: 0, ATTACK: 0, STONES: 0 };
  for (const a of state.auras || []) if (a.turnsLeft > 0) for (const t of MINE_BLOCK_AURAS[a.kind] || []) out[t] = Math.max(out[t] || 0, a.turnsLeft);
  return out;
}
/** Kámen mudrců: celá zásoba suroviny from → to (1:1). */
function convertResource(state, from, to) {
  if (!from || !to || from === to) return 0;
  const n = state.resources[from] || 0;
  state.resources[from] = 0;
  state.resources[to] = Math.min(MAX_RESOURCE, (state.resources[to] || 0) + n);
  return n;
}

/** Aury spouštěné na začátku tahu vlastníka (Cech stavitelů, Polní tábor, Mor). */
const TICK_AURAS = new Set(['HEX', 'PRICE', 'LEECH', 'MASONS', 'CAMP', 'PLAGUE', 'BLOOD_MOON', 'BONFIRE', 'FORGE', 'OBSERVATORY', 'SINKHOLE', 'CRIPPLE', 'LEGION', 'SHRINE', 'QUARRY', 'ALTAR', 'FOREMAN', 'BLEED', 'POISON', 'MUD', 'WATCH', 'WEB']);
/** Kletby (aury seslané soupeřem) – Průzkumník je neruší. */
const CURSE_AURAS = new Set(['PLAGUE', 'SINKHOLE', 'CRIPPLE', 'LEECH', 'PRICE', 'HEX', 'BLEED', 'POISON', 'MUD', 'WATCH', 'WEB',
  'SHELLING', 'TUNNELS', 'SABOTAGE', 'QUARRY_WRECK', 'TREACHERY', 'GREAT_SABOTAGE', 'FREEZE']);
/** Náhodná kletba na soupeře (Prokletý idol, Sinister) – 15 kleteb s hodnotami karet, které je sesílají. Klient RANDOM_CURSES. */
const RANDOM_CURSES = [
  ['PLAGUE', 3, 3], ['SINKHOLE', 3, 6], ['CRIPPLE', 2, 3], ['LEECH', 3, 3], ['PRICE', 1, 1], ['HEX', 2, 2], ['BLEED', 3, 3],
  ['WATCH', 2, 3], ['SHELLING', 1, 0], ['TUNNELS', 1, 0], ['SABOTAGE', 2, 0], ['QUARRY_WRECK', 2, 0], ['TREACHERY', 2, 0],
  ['GREAT_SABOTAGE', 2, 0], ['WEB', 2, 1],
];
/** Aury bez odpočtu kol (Lich): platí, dokud je někdo nezruší. Klient PERMANENT_AURAS. */
const PERMANENT_AURAS = new Set(['LICH', 'CODEX', 'CROWN']);
const AURA_SOURCE = { WARD: '156', MASONS: '157', CAMP: '158', BLOOD_MOON: 'C49', PLAGUE: 'C50',
  BONFIRE: '160', FORGE: '161', OBSERVATORY: '162', SINKHOLE: 'C51', CRIPPLE: '163',
  LEGION: '168', SHRINE: '171', QUARRY: '172', ALTAR: '174', LICH: '175', LEECH: '176', PRICE: '121', HEX: '107',
  FOREMAN: '178', BLEED: '179', POISON: '196', MUD: '197', WEB: '199', WATCH: '183', CODEX: '185', CROWN: '186', DRUMS: '027', ZEAL: '125', FLOW: '126', CURSED_GATE: '191',
  SHELLING: '021', TUNNELS: '061', SABOTAGE: 'C13', QUARRY_WRECK: 'C14', TREACHERY: 'C15', GREAT_SABOTAGE: 'C16', FREEZE: 'C09' };
/** Nemrtvá legie: kolik Kostlivců zamíchá každý tik. */
const LEGION_SKELETONS = 1;
/** Kostlivec – vkládaná karta (Vyvolání nemrtvých, Nemrtvá legie, Kostěný drak). */
const SKELETON_ID = '166';
/** Náhodná aura (Věčný plamen při zahození, Válečný kněz): všech 11 běžných aur [druh, kola, hodnota] s hodnotami jejich karet – bez trvalých (Lich, Temný kodex, Prokletá koruna) a Neprůrazné magie. Klient RANDOM_AURAS. */
const RANDOM_AURAS = [['BONFIRE', 2, 3], ['FORGE', 3, 3], ['OBSERVATORY', 3, 1], ['SHRINE', 3, 3], ['QUARRY', 3, 3],
  ['MASONS', 3, 7], ['CAMP', 2, 5], ['BLOOD_MOON', 2, 3], ['LEGION', 3, 5], ['ALTAR', 3, 3], ['FOREMAN', 3, 1],
  ['DRUMS', 2, 2], ['ZEAL', 2, 2], ['FLOW', 2, 2], ['CURSED_GATE', 2, 1]];
/** Aury „za každou zahranou kartu typu X dostaneš surovinu“: druh → [surovina, typ karty]. Klient PER_CARD_AURAS. */
const PER_CARD_AURAS = { DRUMS: ['ATTACK', 'Útok'], ZEAL: ['CHAOS', 'Útok'], FLOW: ['CHAOS', 'Magie'] };
/** GainResourcePerCardPlayed tohoto kola + z aktivních aur (Válečné bubny, Válečný zápal, Magický proud). Klient perCardGains. */
function perCardGains(state) {
  const fromAuras = (state.auras || []).filter(a => PER_CARD_AURAS[a.kind])   // i s „0“ koly: platí do konce tahu (LINGER_AURAS)
    .map(a => ({ type: 'GainResourcePerCardPlayed', resType: PER_CARD_AURAS[a.kind][0], amount: a.amount, cardType: PER_CARD_AURAS[a.kind][1] }));
  return [...(state.gainResourcePerCardPlayed || []), ...fromAuras];
}
/** Věčný plamen: tvé aury (ne kletby od soupeře, ne ward) vydrží o `turns` kol déle. */
function extendAuras(state, turns) {
  for (const a of state.auras || []) if (!CURSE_AURAS.has(a.kind) && a.kind !== 'WARD' && !PERMANENT_AURAS.has(a.kind)) a.turnsLeft += turns;
}
/** Aury, jejichž účinek trvá celý tah – po posledním tiku zůstanou s 0 až do konce tahu vlastníka. */
const LINGER_AURAS = new Set(['BLOOD_MOON', 'CRIPPLE', 'MUD', 'WEB', ...Object.keys(PER_CARD_AURAS)]);
/** Konec tahu vlastníka: aury s počtem kol 0 dosloužily. */
function expireAuras(state) { state.auras = (state.auras || []).filter(a => a.turnsLeft > 0); }
/** Zrušená aura, která v tomto tahu tikla (Krvavý měsíc / Ochromení hrajícího), vezme s sebou i bonus k útokům. */
function undoTurnBonus(state, a) {
  if (!(state.lastAuraTick || []).includes(a.kind)) return;
  const b = state.attackBonusTurn || 0;
  if (a.kind === 'BLOOD_MOON' && b > 0) state.attackBonusTurn = b - Math.min(a.amount || 0, b);
  const m = state.damageMalusTurn || 0;
  if ((a.kind === 'CRIPPLE' || a.kind === 'MUD') && m > 0) state.damageMalusTurn = m - Math.min(a.amount || 0, m);
  if (a.kind === 'WEB') state.webbedTurn = false;
}
/** Hvězdná observatoř: kolik karet navíc líznout (z aur vrácených generateResources). */
function auraExtraDraw(fired) { return (fired || []).filter(a => a.kind === 'OBSERVATORY').reduce((n, a) => n + (a.amount || 0), 0); }
/** Krvavý měsíc: bonus k útokům na hráče v tomto tahu (nastaví tik aury na začátku tahu). */
/** Úprava každého poškození v tomto tahu: Krvavý měsíc (+), Ochromení (−). */
function attackBonus(state) { return (state.attackBonusTurn || 0) - (state.damageMalusTurn || 0); }
/** Provede aury vrácené z generateResources (stejně jako klient applyAuraTicks). */
function applyAuraTicks(fired0, self, opponent) {
  const fired = (fired0 || []).map(a => cursePower(a, opponent));   // Prokletá koruna soupeře zesílí kletby na mně
  if (fired && fired.length) { self.auraTickSeq = (self.auraTickSeq || 0) + 1; self.lastAuraTick = fired.map(a => a.kind); }
  // Bonusy k útokům (Krvavý měsíc, Ochromení) nejdřív – platí i pro tik Polního tábora
  const first = k => LINGER_AURAS.has(k) ? 0 : 1;
  for (const a of [...(fired || [])].sort((x, y) => first(x.kind) - first(y.kind))) {
    if (a.kind === 'BLOOD_MOON') self.attackBonusTurn = (self.attackBonusTurn || 0) + (a.amount || 0);
    else if (a.kind === 'CRIPPLE' || a.kind === 'MUD') self.damageMalusTurn = (self.damageMalusTurn || 0) + (a.amount || 0);
    else if (a.kind === 'WEB') self.webbedTurn = true;   // Pavoučí síť: tah skončí první zahranou kartou, i když má [Combo]
    else if (a.kind === 'BONFIRE') self.castleHP = Math.min(MAX_CASTLE, self.castleHP + a.amount);
    else if (a.kind === 'FORGE') self.resources.ATTACK = Math.min(MAX_RESOURCE, (self.resources.ATTACK || 0) + a.amount);
    else if (a.kind === 'SHRINE') self.resources.MAGIC = Math.min(MAX_RESOURCE, (self.resources.MAGIC || 0) + a.amount);
    else if (a.kind === 'QUARRY') self.resources.STONES = Math.min(MAX_RESOURCE, (self.resources.STONES || 0) + a.amount);
    else if (a.kind === 'ALTAR') { self.castleHP = Math.min(MAX_CASTLE, self.castleHP + a.amount); self.wallHP = Math.min(self.maxWall || MAX_WALL, Math.max(0, self.wallHP + a.amount)); }
    else if (a.kind === 'LEGION') applyEffects([{ type: 'AttackPlayer', amount: a.amount }, { type: 'AddCardsToDeck', cardId: SKELETON_ID, count: LEGION_SKELETONS }], self, opponent, CARD_MAP, null);
    else if (a.kind === 'SINKHOLE') { if (!isWarded(self)) self.wallHP = Math.max(0, self.wallHP - a.amount); }
    // OBSERVATORY: líz provede GameSession (auraExtraDraw)
    else if (a.kind === 'MASONS') self.wallHP = Math.min(self.maxWall || MAX_WALL, Math.max(0, self.wallHP + a.amount));
    else if (a.kind === 'CAMP') applyEffects([{ type: 'AttackPlayer', amount: a.amount }], self, opponent, new Map(), null);
    else if (a.kind === 'PLAGUE' && !isWarded(self)) self.castleHP -= a.amount;
    else if (a.kind === 'BLEED' && !isWarded(self)) self.castleHP -= a.amount;
    else if (a.kind === 'POISON' && !isWarded(self)) self.castleHP -= a.amount;
    else if (a.kind === 'WATCH') self.resources.ATTACK = Math.max(0, (self.resources.ATTACK || 0) - (a.amount || 0));
    else if (a.kind === 'FOREMAN') applyEffects([{ type: 'DiscountRandomCard', delta: 1, count: a.amount || 1, cardType: 'Stavba' }], self, opponent, new Map(), null);
    else if (a.kind === 'HEX') { for (const t of ['ATTACK', 'STONES']) self.resources[t] = Math.max(0, (self.resources[t] || 0) - (a.amount || 0)); }
    else if (a.kind === 'PRICE') self.hand = self.hand.map(c => ({ ...c, costModifier: (c.costModifier || 0) + (a.amount || 0) }));
    else if (a.kind === 'LEECH' && !isWarded(self)) { const n = Math.min(a.amount || 0, Math.max(0, self.castleHP)); self.castleHP -= n; opponent.castleHP = Math.min(MAX_CASTLE, opponent.castleHP + n); }
  }
}

/** @returns aury, které se teď spouštějí (zavolat applyAuraTicks se soupeřem). */
function generateResources(state) {
  // 0. Aury (trvající efekty) – odpočet na začátku vlastního tahu
  state.attackBonusTurn = 0;
  state.damageMalusTurn = 0;
  state.webbedTurn = false;
  state.gateFired = false;   // Prokletá brána: 1× za soupeřův tah
  state.auras = (state.auras || []).filter(a => a.turnsLeft > 0);   // pojistka: aura „0“ z minula
  // Kletby na doly platí v tomto tahu, pokud trvaly na jeho začátku (Kletba (1) = 1 tah bez produkce)
  const blockedNow = new Set(state.auras.flatMap(a => MINE_BLOCK_AURAS[a.kind] || []));
  const fired = state.auras.filter(a => TICK_AURAS.has(a.kind) && a.turnsLeft > 0).map(a => ({ ...a }));
  // Krvavý měsíc / Ochromení po posledním tiku platí celý tah → zůstanou s 0 do konce tahu (expireAuras)
  state.auras = state.auras.filter(a => PERMANENT_AURAS.has(a.kind) || --a.turnsLeft > 0 || LINGER_AURAS.has(a.kind));
  // 1. Odložené suroviny
  state.pendingResources = (state.pendingResources || []).filter(p => {
    p.turnsLeft--;
    if (p.turnsLeft <= 0) {
      state.resources[p.type] = Math.min(MAX_RESOURCE, (state.resources[p.type] || 0) + p.amount);
      return false; // odeber ze seznamu
    }
    return true; // nechej v seznamu
  });

  // 2. Produkce dolů (zablokované kletbou nevyrábí)
  for (const [type, amount] of Object.entries(state.mines)) {
    if (!blockedNow.has(type)) state.resources[type] = Math.min(MAX_RESOURCE, (state.resources[type] || 0) + amount);
  }
  return fired;
}

/**
 * Lízne count karet. Pokud narazí na pascu (TrapOnDraw), spustí efekt okamžitě
 * na hráče, který lízl, karta jde do odkladiště a hráč lízne náhradní kartu.
 * @returns {{ burned: Card[], traps: Card[] }}
 *   burned – karty zahozené kvůli plné ruce
 *   traps  – karty, které explodovaly jako pasti
 */
/** Únava (všechny módy, PlayerState.fatigueOn): každé líznutí z prázdného balíčku ubere hradu o tolik víc.
 *  state.fatigue = poslední rána; klient z ní pozná, kolik Únav přibylo. Vypíná ji jen měření (tools/ai). */
const FATIGUE_STEP = 2;
function drawCards(state, count, maxHand = 7) {
  const burned = [];
  const traps  = [];
  let remaining = count;
  while (remaining > 0) {
    if (state.deck.length === 0) {
      if (!state.fatigueOn) break;
      remaining--;
      state.fatigue = (state.fatigue || 0) + FATIGUE_STEP;
      state.castleHP -= state.fatigue;
      continue;
    }
    const card = state.deck.shift();
    const trap = card.effects && card.effects.find(fx => fx.type === 'TrapOnDraw');
    if (trap) {
      // Pasca: spustí efekt ihned, karta jde do odkladiště.
      // remaining se NEsnižuje → hráč lízne náhradní kartu.
      const e = trap.effect;
      const c0 = state.castleHP, w0 = state.wallHP;
      switch (e && e.type) {
        case 'AttackCastle': state.castleHP -= e.amount; break;
        case 'AttackWall':   state.wallHP = Math.max(0, state.wallHP - e.amount); break;
        case 'AttackPlayer': {
          const dmg = Math.min(e.amount, state.wallHP);
          state.wallHP  -= dmg;
          state.castleHP -= (e.amount - dmg);
          break;
        }
        case 'BuildCastle': state.castleHP = Math.min(MAX_CASTLE, state.castleHP + e.amount); break;
      }
      // Neprůrazná magie: past nesmí ubrat hrad ani hradby
      if (isWarded(state)) { state.castleHP = Math.max(state.castleHP, c0); state.wallHP = Math.max(state.wallHP, w0); }
      state.discardPile.push(card);
      traps.push(card);
    } else {
      remaining--;
      if (state.hand.length < maxHand) {
        state.hand.push(card);
      } else {
        state.discardPile.push(card);
        burned.push(card);
      }
    }
  }
  return { burned, traps };
}

// ── checkCondition ────────────────────────────────────────────────────────────

/** Žádné dvě stejné karty v lízacím balíčku (prázdný taky vyhoví). */
function isUniqueDeck(player) {
  const ids = player.deck.map(c => c.baseId || c.id);
  return new Set(ids).size === ids.length;
}

function checkCondition(cond, player, opponent) {
  switch (cond.type) {
    case 'ResourceAbove': {
      // Podmínka "máš X surovin" se vyhodnocuje proti stavu PŘED zaplacením
      // ceny karty – jinak by karta, na kterou hráč právě měl, nemohla splnit
      // svou vlastní podmínku. _preCostResources nastavuje GameSession.playCard.
      const r = player._preCostResources || player.resources;
      return (r[cond.resType] || 0) > cond.threshold;
    }
    case 'OpponentCursed': return ((opponent && opponent.auras) || []).some(a => CURSE_AURAS.has(a.kind) && a.turnsLeft > 0);
    case 'WallAbove':     return player.wallHP   > cond.threshold;
    case 'WallBelow':     return player.wallHP   < cond.threshold;
    case 'CastleAbove':    return player.castleHP > cond.threshold;
    case 'CastleBelow':    return player.castleHP < cond.threshold;
    case 'UniqueDeck':     return isUniqueDeck(player);
    case 'LastPlayedType': return player.lastPlayedType === cond.cardType;
    case 'ResourceMoreThanOpponent': {
      const r = player._preCostResources || player.resources;
      const playerRes   = r[cond.resType] || 0;
      const opponentRes = (opponent && opponent.resources[cond.resType]) || 0;
      return playerRes > opponentRes;
    }
    default: return false;
  }
}

/** Krysař: kolik karet [cardId] má hráč v ruce a v lízacím balíčku. */
function explodeCount(p, cardId) { return [...p.hand, ...p.deck].filter(c => (c.baseId || c.id) === cardId).length; }

// ── applyEffects ──────────────────────────────────────────────────────────────

/**
 * @param {Array}    effects
 * @param {object}   self           – hráč, který hrál kartu
 * @param {object}   opponent       – soupeř
 * @param {Map}      cardMap        – CARD_MAP pro AddCardsToDeck
 * @param {Function} onOpponentLoss – (card, action) => void, volá se, když soupeř přijde o kartu
 * @param {number}   xValue         – hodnota X pro X-kost efekty (spotřebovaný zdroj)
 * @param {Function} onSelfLoss     – (card, action) => void, volá se, když self přijde o kartu (RandomizeHands)
 *
 * Oba ztrátové callbacky dostávají 3. argument `overdraw`:
 *   true  = karta shořela JEN proto, že cílová ruka byla plná (přelíznutí)
 *   false = cílené odebrání (BurnCard, StealCard) nebo past
 * GameSession podle toho rozhoduje, co si zaslouží střed bojiště a co je
 * skutečná ztráta z ruky (viz `fromHand` / `fromOverdraw` v CARD_LOST).
 */
function applyEffects(effects, self, opponent, cardMap, onOpponentLoss, xValue = 0, onSelfLoss = null) {
  const oppCastleBefore = opponent.castleHP;
  // Neprůrazná magie: kdo ji má, nesmí přijít o hrad ani hradby – ztráty se na konci vrátí
  const oppWallBefore = opponent.wallHP, selfCastleBefore = self.castleHP, selfWallBefore = self.wallHP;
  for (const fx of effects) {
    switch (fx.type) {

      case 'AddResource':
        self.resources[fx.resType] = Math.min(MAX_RESOURCE, Math.max(0, (self.resources[fx.resType] || 0) + fx.amount));
        break;

      case 'AddResourceDelayed':
        // Přidá do fronty odložených surovin
        self.pendingResources = self.pendingResources || [];
        self.pendingResources.push({ type: fx.resType, amount: fx.amount, turnsLeft: fx.turns || 1 });
        break;

      case 'AddMine':
        self.mines[fx.resType] = Math.min(MAX_MINES, Math.max(0, (self.mines[fx.resType] || 0) + fx.amount));
        break;

      case 'BuildWall':
        self.wallHP = Math.min(self.maxWall || MAX_WALL, Math.max(0, self.wallHP + fx.amount));
        break;

      case 'BuildCastle':
        self.castleHP = Math.min(MAX_CASTLE, self.castleHP + fx.amount);
        break;

      case 'ResetCastleWall':
        self.castleHP = self.startCastle ?? 30;
        self.wallHP   = self.startWall ?? 15;
        break;

      case 'ConvertWallToCastle':
        self.castleHP = Math.min(MAX_CASTLE, self.castleHP + self.wallHP);
        self.wallHP = 0;
        break;

      case 'AttackPlayer': {
        const total = Math.max(0, fx.amount + attackBonus(self));
        const wallDmg = Math.min(total, opponent.wallHP);
        opponent.wallHP -= wallDmg;
        const overflow = total - wallDmg;
        if (overflow > 0) opponent.castleHP -= overflow;
        break;
      }

      case 'AttackWall':
        opponent.wallHP = Math.max(0, opponent.wallHP - Math.max(0, fx.amount + attackBonus(self)));
        break;

      case 'AttackCastle':
        opponent.castleHP -= Math.max(0, fx.amount + attackBonus(self));
        break;

      case 'StealResource': {
        const taken = Math.min(fx.amount, opponent.resources[fx.resType] || 0);
        opponent.resources[fx.resType] = (opponent.resources[fx.resType] || 0) - taken;
        self.resources[fx.resType]     = Math.min(MAX_RESOURCE, (self.resources[fx.resType] || 0) + taken);
        break;
      }

      case 'DrainResource': {
        const drained = Math.min(fx.amount, opponent.resources[fx.resType] || 0);
        opponent.resources[fx.resType] = (opponent.resources[fx.resType] || 0) - drained;
        break;
      }

      case 'ConditionalEffect':
        if (checkCondition(fx.condition, self, opponent))
          applyEffects([fx.effect], self, opponent, cardMap, onOpponentLoss, xValue, onSelfLoss);
        break;

      case 'DestroyMine': {
        // Minimum 1 pro MAGIC/ATTACK/STONES, pro CHAOS minimum 0
        const cur = opponent.mines[fx.resType] || 0;
        const min = fx.resType === 'CHAOS' ? 0 : 1;
        if (cur > min) opponent.mines[fx.resType] = Math.max(min, cur - fx.amount);
        break;
      }

      case 'ConvertMine': {
        // Chaos důl se vždy zvýší; zdrojový důl se sníží jen pokud je nad floorem.
        // Non-CHAOS dol nejde pod 1 (nelze si zničit poslední magický důl).
        const floor   = fx.from === 'CHAOS' ? 0 : 1;
        const curFrom = self.mines[fx.from] || 0;
        self.mines[fx.to] = Math.min(MAX_MINES, (self.mines[fx.to] || 0) + 1);
        if (curFrom > floor) self.mines[fx.from] = curFrom - 1;
        break;
      }

      case 'StealCard':
        for (let i = 0; i < fx.count; i++) {
          if (opponent.hand.length > 0) {
            const idx = Math.floor(Math.random() * opponent.hand.length);
            const stolen = opponent.hand.splice(idx, 1)[0];
            if (self.hand.length < (self.maxHandSize || 7)) {
              self.hand.push({ ...stolen, isGenerated: true });
            } else {
              self.discardPile.push(stolen);  // ruka plná → ukradená karta shoří
            }
            onOpponentLoss && onOpponentLoss(stolen, 'STOLEN');
          }
        }
        break;

      case 'BurnCard':
        for (let i = 0; i < fx.count; i++) {
          if (opponent.hand.length > 0) {
            const idx = Math.floor(Math.random() * opponent.hand.length);
            const burned = opponent.hand.splice(idx, 1)[0];
            opponent.discardPile.push(burned);
            onOpponentLoss && onOpponentLoss(burned, 'BURNED');
          }
        }
        break;

      case 'AddCardsToDeck': {
        const tmpl = cardMap && cardMap.get(fx.cardId);
        if (tmpl) {
          for (let i = 0; i < fx.count; i++) {
            self.deck.push({ ...makeInstance(tmpl), isGenerated: true });
          }
          shuffle(self.deck);
        }
        break;
      }

      case 'BoostCardAttack': {
        // Lich: tvé karty fx.cardId útočí natrvalo o fx.amount víc (sčítá se) – viz playEffects
        self.cardAttackBoost = self.cardAttackBoost || {};
        self.cardAttackBoost[fx.cardId] = (self.cardAttackBoost[fx.cardId] || 0) + (fx.amount || 0);
        break;
      }

      case 'AddCardsToHand': {
        // Vyvolání nemrtvých: kopie rovnou do ruky, co se nevejde, jde do odhazovacího balíčku
        const tmpl = (cardMap && cardMap.get(fx.cardId)) || CARD_MAP.get(fx.cardId);
        if (tmpl) {
          for (let i = 0; i < fx.count; i++) {
            const card = { ...makeInstance(tmpl), isGenerated: true };
            if (self.hand.length < (self.maxHandSize || 7)) self.hand.push(card);
            else self.discardPile.push(card);
          }
        }
        break;
      }

      case 'AddToOpponentDeck': {
        const tmpl = cardMap && cardMap.get(fx.cardId);
        if (tmpl) {
          for (let i = 0; i < fx.count; i++) {
            opponent.deck.push({ ...makeInstance(tmpl), isGenerated: true });
          }
          shuffle(opponent.deck);
        }
        break;
      }

      // Krysař: karty [cardId] v soupeřově ruce a lízacím balíčku vybuchnou – zmizí a každá ubere hrad i hradby
      case 'ExplodeCards': {
        const n = explodeCount(opponent, fx.cardId);
        const keep = c => (c.baseId || c.id) !== fx.cardId;
        opponent.hand = opponent.hand.filter(keep);
        opponent.deck = opponent.deck.filter(keep);
        opponent.castleHP -= n * fx.castle;
        opponent.wallHP = Math.max(0, opponent.wallHP - n * fx.wall);
        break;
      }

      case 'TrapOnDraw':
        break; // no-op při zahraní – efekt se spustí až při líznutí v drawCards()

      case 'DrawCard': {
        // Reportuj spálené overdraw karty a pasti – jinak se neukážou
        // v odhazovacím balíčku ani v logu
        const r = drawCards(self, fx.count, self.maxHandSize || 7);
        r.burned.forEach(c => onSelfLoss && onSelfLoss(c, 'BURNED', true));
        r.traps.forEach(c  => onSelfLoss && onSelfLoss(c, 'BURNED', false));
        break;
      }

      case 'DrawBoth': {
        // Studna vědomostí apod.: lížou OBA hráči – spálené overdraw karty
        // a pasti obou stran se musí reportovat (odhazovací balíček + log)
        const rs = drawCards(self, fx.count, self.maxHandSize || 7);
        rs.burned.forEach(c => onSelfLoss && onSelfLoss(c, 'BURNED', true));
        rs.traps.forEach(c  => onSelfLoss && onSelfLoss(c, 'BURNED', false));
        const ro = drawCards(opponent, fx.count, opponent.maxHandSize || 7);
        ro.burned.forEach(c => onOpponentLoss && onOpponentLoss(c, 'BURNED', true));
        ro.traps.forEach(c  => onOpponentLoss && onOpponentLoss(c, 'BURNED', false));
        break;
      }

      case 'CloneNextPlayed':
        self.cloneNextPlayed = fx.count;
        break;

      case 'NextCardIsCombo':
        self.nextCardIsCombo = true;
        break;

      case 'StealCastle': {
        if (isWarded(opponent)) break;
        const stolen = Math.min(fx.amount, Math.max(0, opponent.castleHP));
        opponent.castleHP -= stolen;
        self.castleHP = Math.min(MAX_CASTLE, self.castleHP + stolen);
        break;
      }

      case 'DrawPerCardPlayed':
        (self.drawCardOnPlay = self.drawCardOnPlay || []).push(fx.cardType || '');
        break;

      case 'GainResourcePerCardPlayed':
        self.gainResourcePerCardPlayed.push(fx);
        break;

      case 'GainCastlePerCardPlayed':
        self.gainCastlePerCardPlayed.push(fx);
        break;

      // Pasivní příznak – transformace probíhá v transformShapeShifters() při startu tahu
      case 'ShapeShift': break;

      // Rozhodnutí – řeší GameSession (pošle DECISION_REQUEST klientovi, čeká na výběr).
      // V applyEffects jsou no-ops; GameSession detekuje tyto efekty PŘED voláním applyEffects
      // a zpracuje je odděleně (přerušení tahu + interakce s hráčem).
      case 'DecisionBurnOpponent':
      case 'DecisionChooseType':
      case 'DecisionFromDiscard':
      case 'DecisionFromDeck':
      case 'SmartJoker':
        break;

      case 'SwapHands': {
        const selfOldHand     = [...self.hand];
        const opponentOldHand = [...opponent.hand];
        self.hand.length     = 0;
        opponent.hand.length = 0;
        self.hand.push(...opponentOldHand.map(c => ({ ...c, isGenerated: true })));
        opponent.hand.push(...selfOldHand.map(c => ({ ...c, isGenerated: true })));
        // Zaloguj každou kartu z původní soupeřovy ruky jako ukradenou
        for (const card of opponentOldHand) {
          onOpponentLoss && onOpponentLoss(card, 'STOLEN');
        }
        break;
      }

      case 'ModifyHandCost': {
        const target = fx.targetOpponent ? opponent : self;
        for (let i = 0; i < target.hand.length; i++) {
          target.hand[i] = { ...target.hand[i], costModifier: (target.hand[i].costModifier || 0) + fx.delta };
        }
        break;
      }

      case 'DiscountRandomCard': {
        const pool = self.hand
          .map((c, i) => ({ c, i }))
          .filter(({ c }) => (!fx.costType || c.costType === fx.costType) && (!fx.cardType || deriveCardType(c) === fx.cardType));
        const count = fx.count || 1;
        pool.sort(() => Math.random() - 0.5).slice(0, count).forEach(({ i }) => {
          self.hand[i] = { ...self.hand[i], costModifier: (self.hand[i].costModifier || 0) - (fx.delta || 2) };
        });
        break;
      }

      case 'GiveRandomCard': {
        // „Náhodná karta STAVBA / ÚTOK" = podle TYPU karty (deriveCardType), jak říká text –
        // dřív podle suroviny, takže padaly i karty s dolem (Architekt) a chaosové stavby ne.
        const wanted = { STONES: 'Stavba', ATTACK: 'Útok', MAGIC: 'Magie', CHAOS: 'Chaos' }[fx.costType];
        const pool = ALL_CARDS.filter(c => deriveCardType(c) === wanted && !c.isPlaceholder);
        if (pool.length) {
          const tmpl = pool[Math.floor(Math.random() * pool.length)];
          const card = makeInstance(tmpl);
          card.isGenerated = true;
          if (self.hand.length < (self.maxHandSize || 7)) self.hand.push(card);
          else self.discardPile.push(card);
        }
        break;
      }

      case 'RandomizeHands': {
        const selfCount  = self.hand.length;
        const oppCount   = opponent.hand.length;
        const selfSnapshot = [...self.hand];
        self.discardPile.push(...self.hand);
        self.hand.length = 0;
        selfSnapshot.forEach(c => onSelfLoss && onSelfLoss(c, 'BURNED'));
        const oppSnapshot = [...opponent.hand];
        opponent.discardPile.push(...opponent.hand);
        opponent.hand.length = 0;
        oppSnapshot.forEach(c => onOpponentLoss && onOpponentLoss(c, 'BURNED'));
        drawCards(self, selfCount, self.maxHandSize || 7);
        drawCards(opponent, oppCount, opponent.maxHandSize || 7);
        break;
      }

      case 'Breakthrough':
        // Průlom: karta poškodila soupeřův hrad → lízni a neukončuj tah (GameSession čte brokeThrough)
        if (opponent.castleHP < oppCastleBefore && !isWarded(opponent)) {
          self.brokeThrough = true;
          applyEffects([{ type:'DrawCard', count: fx.draw || 1 }], self, opponent, cardMap, onOpponentLoss, xValue, onSelfLoss);
        }
        break;

      case 'WallStrike': {
        // Živá hradba: útok za vlastní hradby, ty pak padnou na 0
        const total = Math.max(0, self.wallHP + attackBonus(self));
        self.wallHP = 0;
        const wallDmg = Math.min(total, opponent.wallHP);
        opponent.wallHP -= wallDmg;
        if (total > wallDmg) opponent.castleHP -= total - wallDmg;
        break;
      }

      case 'AttackPerDiscard': {
        // Nekromant: útok za počet karet v odhazovacím balíčku (včetně právě zahrané)
        // every > 1: počítá se jen každá N-tá karta, base = útok navíc (Kostěný drak: 10 + 1 za každé 2)
        const total = Math.max(0, (fx.base || 0) + Math.floor((self.discardPile || []).length / Math.max(1, fx.every || 1)) * (fx.perCard || 1) + attackBonus(self));
        const wallDmg = Math.min(total, opponent.wallHP);
        opponent.wallHP -= wallDmg;
        if (total > wallDmg) opponent.castleHP -= total - wallDmg;
        break;
      }

      case 'Ward':
        addAura(self, 'WARD', fx.turns || 1);
        break;

      case 'CleanseCurses':
        // Očista: zruš všechny kletby na sobě
        self.auras = (self.auras || []).filter(a => !CURSE_AURAS.has(a.kind));
        break;
      case 'DispelRandomAura': {
        // Průzkumník: zruš soupeři náhodnou auru (ne kletbu, kterou na něj seslal hrající)
        const own = (opponent.auras || []).filter(a => !CURSE_AURAS.has(a.kind));
        if (own.length) { const a = own[Math.floor(Math.random() * own.length)]; opponent.auras = opponent.auras.filter(x => x !== a); }
        break;
      }
      case 'ExtendAuras':
        extendAuras(self, fx.turns || 2);
        break;
      case 'RandomCurse': {
        // Přednostně kletba, kterou soupeř ještě nemá (Sinister jich sesílá 3 – jinak by se často jen obnovila)
        const fresh = RANDOM_CURSES.filter(([k]) => !(opponent.auras || []).some(a => a.kind === k));
        const pool  = fresh.length ? fresh : RANDOM_CURSES;
        const [k, t, n] = pool[Math.floor(Math.random() * pool.length)];
        castCurse(self, opponent, k, t, n);
        break;
      }
      case 'RandomAura': {
        // Přednostně aura, kterou hráč ještě nemá (jinak by se jen obnovila)
        const freshA = RANDOM_AURAS.filter(([k]) => !(self.auras || []).some(a => a.kind === k));
        const poolA  = freshA.length ? freshA : RANDOM_AURAS;
        const [k, t, n] = poolA[Math.floor(Math.random() * poolA.length)];
        addAura(self, k, t, n);
        break;
      }
      case 'DrawAuraCard': {
        // Praporečník: karta s aurou navrch balíčku a běžný líz; není-li v balíčku, nelízne nic
        const i = self.deck.findIndex(isAuraCard);
        if (i < 0) break;
        if (i > 0) self.deck.unshift(self.deck.splice(i, 1)[0]);
        applyEffects([{ type: 'DrawCard', count: 1 }], self, opponent, cardMap, onOpponentLoss, xValue, onSelfLoss);
        break;
      }
      case 'DecisionStealAura':
        // Výběr řeší GameSession; tady jen náhrada, když není co ukrást
        if (!stealableAuras(opponent).length) applyEffects([{ type: 'AddResource', resType: 'CHAOS', amount: fx.chaos || 3 }], self, opponent, cardMap, onOpponentLoss, xValue, onSelfLoss);
        break;
      case 'DecisionCastAura':
      case 'DecisionDispelAura':
      case 'DecisionChooseEffect':
      case 'DecisionDiscardCopies':
        break; // řeší GameSession (Rozhodnutí)

      case 'AddAura':
        // Cech stavitelů / Polní tábor / Krvavý měsíc na sebe, Mor (onOpponent) na soupeře
        if (fx.onOpponent && CURSE_AURAS.has(fx.kind)) castCurse(self, opponent, fx.kind, fx.turns || 1, fx.amount || 0);
        else addAura(fx.onOpponent ? opponent : self, fx.kind, fx.turns || 1, fx.amount || 0);
        break;

      case 'RandomAuraCard':
      case 'RandomCurseCards': {
        // Náhodné karty s kletbou: Temný kodex (do ruky) / Prokletá koruna (do balíčku);
        // s aurou: Praporečník (do ruky) / Probuzení run (do balíčku) při zahození
        const pool = fx.type === 'RandomCurseCards' ? curseCardPool() : ALL_CARDS.filter(c => !c.isPlaceholder && isAuraCard(c));
        for (let i = 0; i < (fx.count || 1) && pool.length; i++) {
          const card = { ...makeInstance(pool[Math.floor(Math.random() * pool.length)]), isGenerated: true };
          if (!fx.toHand) self.deck.push(card);
          else if (self.hand.length < (self.maxHandSize || 7)) self.hand.push(card);
          else self.discardPile.push(card);
        }
        if (!fx.toHand) shuffle(self.deck);
        break;
      }

      case 'ResourcePerWall':
        // +1 suroviny za každých `per` vlastních hradeb (Živá hradba při zahození)
        self.resources[fx.resType] = Math.min(MAX_RESOURCE, (self.resources[fx.resType] || 0) + Math.floor((self.wallHP || 0) / Math.max(1, fx.per || 5)));
        break;

      case 'MomentumAttack': {
        const total   = Math.max(0, fx.base + (self.attackCardsThisTurn || 0) * fx.bonusPerAttack + attackBonus(self));
        const wallDmg = Math.min(total, opponent.wallHP);
        opponent.wallHP -= wallDmg;
        const overflow = total - wallDmg;
        if (overflow > 0) opponent.castleHP -= overflow;
        break;
      }

      case 'PeekAndStealHand':
        // Řeší GameSession._resolveDecision po výběru hráče – zde no-op.
        // (Dřívější auto-steal způsoboval dvojité ukradení karty.)
        break;

      case 'DecisionChooseResource':
      case 'DecisionConvertResource':
        // Řeší GameSession._resolveDecision po výběru hráče – zde no-op
        break;

      case 'Mirror': {
        const src = opponent.lastPlayedCard;
        if (src && src.effects && src.effects.length && !isCopyCard(src)) {
          // X-kost karta: spotřebuj vlastní zdroje jako X
          let mirrorX = xValue;
          if (src.isXCost) {
            mirrorX = self.resources[src.costType] || 0;
            self.resources[src.costType] = 0;
          }
          applyEffects(src.effects, self, opponent, cardMap, onOpponentLoss, mirrorX, onSelfLoss);
        }
        break;
      }

      case 'Clone': {
        const src = self.lastPlayedCard;
        if (src && src.effects && src.effects.length && !isCopyCard(src)) {
          // X-kost karta: spotřebuj zbývající zdroje jako X
          let cloneX = xValue;
          if (src.isXCost) {
            cloneX = self.resources[src.costType] || 0;
            self.resources[src.costType] = 0;
          }
          applyEffects(src.effects, self, opponent, cardMap, onOpponentLoss, cloneX, onSelfLoss);
        } else {
          // Fallback: hráč ještě nic nezahrál → +2 magie (shodné s offline GameLogic.kt)
          self.resources['MAGIC'] = Math.min(MAX_RESOURCE, (self.resources['MAGIC'] || 0) + 2);
        }
        break;
      }

      // ── X-kost efekty ────────────────────────────────────────────────────────
      case 'XScaledAttackPlayer': {
        const dmg     = Math.max(0, Math.floor(xValue / (fx.divisor || 2)) + attackBonus(self));
        const wallDmg = Math.min(dmg, opponent.wallHP);
        opponent.wallHP -= wallDmg;
        const overflow = dmg - wallDmg;
        if (overflow > 0) opponent.castleHP -= overflow;
        break;
      }

      case 'XScaledAttackCastle':
        opponent.castleHP -= Math.max(0, Math.floor(xValue / (fx.divisor || 2)) + attackBonus(self));
        break;

      case 'XScaledBuildCastle': {
        const amount = Math.floor(xValue / (fx.divisor || 2));
        self.castleHP = Math.min(MAX_CASTLE, self.castleHP + amount);
        break;
      }

      case 'XScaledDualResource': {
        const amount = Math.floor(xValue / (fx.divisor || 2));
        self.resources[fx.typeA] = Math.min(MAX_RESOURCE, (self.resources[fx.typeA] || 0) + amount);
        self.resources[fx.typeB] = Math.min(MAX_RESOURCE, (self.resources[fx.typeB] || 0) + amount);
        break;
      }
    }
  }
  if (isWarded(opponent)) { opponent.castleHP = Math.max(opponent.castleHP, oppCastleBefore); opponent.wallHP = Math.max(opponent.wallHP, oppWallBefore); }
  if (isWarded(self))     { self.castleHP = Math.max(self.castleHP, selfCastleBefore);         self.wallHP = Math.max(self.wallHP, selfWallBefore); }
  // Prokletá brána: kdo ubral hrad nebo hradby, dostane náhodnou kletbu (1× za tah)
  if (!opponent.gateFired && opponent.castleHP + opponent.wallHP < oppCastleBefore + oppWallBefore) {
    const gate = (opponent.auras || []).find(a => a.kind === 'CURSED_GATE' && a.turnsLeft > 0);
    if (gate) {
      opponent.gateFired = true;
      applyEffects(Array.from({ length: Math.max(1, gate.amount || 1) }, () => ({ type: 'RandomCurse' })), opponent, self, cardMap, null);
    }
  }
}

// ── Passive abilities ─────────────────────────────────────────────────────────

/**
 * Aplikuje pasivní schopnosti na startovní stav hráče.
 * Voláno jednou hned po createPlayerState(), před rozdáním karet.
 * @param {object}   state     – výsledek createPlayerState()
 * @param {string[]} abilities – seznam ID aktivních schopností hráče
 */
function applyPassiveAbilities(state, abilities) {
  for (const id of (abilities || [])) {
    switch (id) {
      case 'extra_castle':  state.castleHP          += 5; state.startCastle += 5; break; // +5 ke startu (35→40 constructed, 30→35 super_random)
      case 'extra_wall':    state.wallHP             += 5; state.startWall += 5; break; // 10 → 15
      case 'extra_magic':   state.resources.MAGIC   += 1; break;
      case 'extra_attack':  state.resources.ATTACK  += 1; break;
      case 'extra_stones':  state.resources.STONES  += 1; break;
      case 'extra_chaos':      state.resources.CHAOS += 1; break;
      case 'extra_hand_card':  state.maxHandSize      = 8; break; // max ruka 7 → 8
      // ── Posily balíčku ───────────────────────────────────────────────────────
      case 'boost_attack':  _addBoostCards(state, t => t === 'Útok',  2); break;
      case 'boost_build':   _addBoostCards(state, t => t === 'Stavba',2); break;
      case 'boost_magic':   _addBoostCards(state, t => t === 'Magie', 2); break;
      case 'boost_chaos':   _addBoostCards(state, t => t === 'Chaos', 2); break;
      case 'boost_random':  _addBoostCards(state, t => t !== 'Důl',   3); break;
      // quick_draw se řeší v GameSession.start() při rozdávání karet
    }
  }
}

/** Přidá [count] náhodných karet filtrovaných podle typu do balíčku hráče. */
function _addBoostCards(state, typeFilter, count) {
  const pool = ALL_CARDS.filter(c => typeFilter(deriveCardType(c)) && !c.isPlaceholder);
  if (pool.length === 0) return;
  const picked = shuffle([...pool]).slice(0, count);
  for (const tmpl of picked) {
    state.deck.push({ ...makeInstance(tmpl), isGenerated: true });
  }
  shuffle(state.deck);
}

// ── Win condition ─────────────────────────────────────────────────────────────

/**
 * @returns {'A'|'B'|'DRAW'|null}  strana výherce, nebo null = pokračuj
 * @param {object} stateA
 * @param {object} stateB
 * @param {number} winTargetA – hrad A musí dosáhnout ≥ teto hodnoty (default 70, s extra_castle nebo soupeřovým iron_bastion 75)
 * @param {number} winTargetB – hrad B musí dosáhnout ≥ teto hodnoty
 */
function checkWin(stateA, stateB, winTargetA = 60, winTargetB = 60) {
  const aDead  = stateA.castleHP <= 0;
  const bDead  = stateB.castleHP <= 0;
  const aBuilt = stateA.castleHP >= winTargetA;
  const bBuilt = stateB.castleHP >= winTargetB;

  if (aDead && bDead) return 'DRAW_BOTH_DEAD';
  if (aDead)   return 'B';
  if (bDead)   return 'A';
  if (aBuilt && bBuilt) return 'DRAW';
  if (aBuilt)  return 'A';
  if (bBuilt)  return 'B';
  return null;
}

/** Porovná hrady (při oboustranném přeskočení s prázdnými balíčky). */
function resolveByHp(stateA, stateB) {
  if (stateA.castleHP > stateB.castleHP) return 'A';
  if (stateB.castleHP > stateA.castleHP) return 'B';
  return 'DRAW';
}

/**
 * Transformuje ShapeShift karty v ruce v náhodné karty z pool.
 *
 * @param {boolean} [onlyNew=false]  true  = transformuj POUZE netransformované karty
 *                                          (mají stále ShapeShift efekt; vhodné pro líz uprostřed tahu).
 *                                   false = transformuj VŠECHNY instance (normální použití na začátku tahu).
 *
 * Volá se na začátku každého tahu (onlyNew=false) a po každém lízu uprostřed tahu (onlyNew=true).
 * Původní instance ID je zachováno, aby klientský stav nerekrekoval slot.
 */
/** true = karta je (nebo byla) Shapeshifter – trackovano přes baseId i efekty */
function isShapeShifterInstance(card) {
  return card.baseId === 'C34' ||
         (card.effects && card.effects.some(fx => fx.type === 'ShapeShift'));
}

function transformShapeShifters(hand, cardPool, onlyNew = false) {
  const validPool = cardPool.filter(c => !c.effects.some(fx => fx.type === 'ShapeShift') && !c.isPlaceholder);
  if (validPool.length === 0) return;
  for (let i = 0; i < hand.length; i++) {
    const shouldTransform = onlyNew
      ? (hand[i].effects && hand[i].effects.some(fx => fx.type === 'ShapeShift'))  // jen nové
      : isShapeShifterInstance(hand[i]);                                             // všechny
    if (shouldTransform) {
      const tmpl = validPool[Math.floor(Math.random() * validPool.length)];
      // baseId = 'C34' zachováme → příští kolo se znovu transformuje
      // displayBaseId = ID šablony → klient zobrazí správnou kartu, ne původní Shapeshifter
      hand[i] = { ...tmpl, id: hand[i].id, baseId: 'C34', displayBaseId: tmpl.id, morphKind: 'shape',
        costModifier: hand[i].costModifier || 0, isGenerated: hand[i].isGenerated };
    }
  }
}

/**
 * Efekty karty při zahrání s trvalým posílením útoku (state.cardAttackBoost, Lich → Kostlivci):
 * první AttackPlayer dostane bonus. Klient: Card.playEffects (GameLogic.kt).
 */
function playEffects(card, state) {
  const base = String(card.id || '').split('_')[0];
  const lich = base === SKELETON_ID ? (state.auras || []).filter(a => a.kind === 'LICH' && a.turnsLeft > 0).reduce((n, a) => n + (a.amount || 0), 0) : 0;
  const b = ((state.cardAttackBoost || {})[base] || 0) + lich;
  if (!b) return card.effects;
  let done = false;
  return card.effects.map(fx => {
    if (!done && fx.type === 'AttackPlayer') { done = true; return { ...fx, amount: (fx.amount || 0) + b }; }
    return fx;
  });
}

module.exports = {
  playEffects,
  MAX_CASTLE,
  MAX_RESOURCE,
  createPlayerState, generateResources, drawCards,
  explodeCount, isWarded, addAura, attackBonus, perCardGains, cursePower, convertResource, applyAuraTicks, AURA_SOURCE, CURSE_AURAS, mineBlockedTurns, auraExtraDraw, expireAuras, undoTurnBonus,
  stealableAuras, isAuraCard, curseCardPool, castChoices, castChosenAura,
  checkCondition, isUniqueDeck, deriveCardType, applyEffects,
  applyPassiveAbilities, checkWin, resolveByHp,
  transformShapeShifters
};

};
DEF["GameSession"]=(module,exports,require)=>{'use strict';
/**
 * GameSession – server-side game instance.
 * Manages one complete game between two WebSocket clients.
 */
const {
  CARD_MAP, ALL_CARDS, isPileJunk, makeInstance, balancedDeck, superBalancedDeck, buildDeckFromIds, shuffle
} = require('./cards');
const {
  MAX_RESOURCE, MAX_CASTLE,
  createPlayerState, generateResources, drawCards, perCardGains, convertResource, applyAuraTicks, cursePower, AURA_SOURCE, CURSE_AURAS, mineBlockedTurns, auraExtraDraw, expireAuras, undoTurnBonus,
  stealableAuras, addAura, isAuraCard, curseCardPool, castChoices, castChosenAura,
  applyEffects, playEffects, deriveCardType, applyPassiveAbilities, checkWin, resolveByHp,
  transformShapeShifters, checkCondition, isUniqueDeck, attackBonus, explodeCount,
} = require('./engine');

/** Síla aur podle druhu (kola a hodnota) – pro porovnání před kartou a po ní. */
const auraPower   = p => new Map((p.auras || []).map(a => [a.kind, a.turnsLeft * 1000 + (a.amount || 0)]));
const gainedAuras = (p, before) => (p.auras || []).filter(a => a.turnsLeft * 1000 + (a.amount || 0) > (before.get(a.kind) || 0)).map(a => a.kind);

const DECISION_TYPES = new Set(['DecisionStealAura', 'DecisionCastAura', 'DecisionChooseEffect', 'DecisionDiscardCopies', 'DecisionDispelAura', 'DecisionBurnOpponent', 'DecisionChooseType', 'DecisionFromDiscard', 'DecisionFromDeck', 'DecisionDrawFromDeck', 'DecisionMine', 'SmartJoker', 'PeekAndStealHand', 'DecisionChooseResource', 'DecisionConvertResource']);
const RES_TYPES = ['MAGIC', 'ATTACK', 'STONES', 'CHAOS'];
// Počítadlo pro jedinečná ID kopií a ukradených karet (Date.now() samo se mohlo opakovat).
let _genCounter = 0;

/**
 * Jméno, cena, surovina a rarita karty pro zprávy klientovi. Klient, který kartu nezná
 * (starší verze než server), z nich sestaví zástupnou kartu místo toho, aby ji vynechal.
 */
function cardFace(c) {
  return { name: c.name, cost: c.cost, costType: c.costType, rarity: c.rarity, isCombo: !!c.isCombo };
}

/**
 * Ohodnotí vhodnost karty pro aktuální herní situaci.
 * Vyšší skóre = karta se lépe hodí do situace.
 * @param {Object} card       - karta (šablona z ALL_CARDS)
 * @param {Object} self       - stav hrajícího hráče
 * @param {Object} opp        - stav soupeře
 * @param {number} winTarget  - cílové HP hradu hráče
 * @returns {number}
 */
function _scoreCardForSituation(card, self, opp, winTarget = 70) {
  let score = 0;
  const selfHpMissing = Math.max(1, winTarget - self.castleHP);
  const oppHpLeft     = Math.max(1, opp.castleHP);
  const resources     = self.resources || {};
  const mines         = self.mines || {};

  const oppWall = Math.max(0, opp.wallHP || 0);
  const xValue  = (resources[card.costType] || 0);

  // Podmíněné efekty, jejichž podmínka teď platí, se počítají jako běžné (port z AiDecisions.kt).
  const flatten = (effects, depth = 0) => (effects || []).flatMap(fx =>
    fx.type === 'ConditionalEffect' && depth < 3
      ? (checkCondition(fx.condition, self, opp) ? flatten([fx.effect], depth + 1) : [])
      : [fx]);
  // Dynamické útoky (Živá hradba, Nekromant) jako obyčejný útok podle stavu hrajícího
  const plain = fx => fx.type === 'WallStrike' ? { type: 'AttackPlayer', amount: self.wallHP || 0 }
    : fx.type === 'AttackPerDiscard' ? { type: 'AttackPlayer', amount: (fx.base || 0) + Math.floor(((self.discardPile || []).length + 1) / Math.max(1, fx.every || 1)) * (fx.perCard || 1) }
    : fx;
  const effects = flatten(card.effects).map(plain);

  // Výherní karta: 200, mezi více výherními levnější a kombo (stejně jako AiDecisions.kt)
  const winScore = 200 - Math.max(0, (card.cost || 0) + (card.costModifier || 0)) * 0.1 + (card.isCombo ? 0.05 : 0);

  // Vyhrává karta TEĎ? Poškození se sčítá přes VŠECHNY efekty karty, ne po jednom –
  // Chaotický drak (hráč 15 + hrad 12) zabije soupeře s 21 hradem a bez hradeb až součtem.
  // Dřív se každý efekt porovnával se soupeřovým hradem zvlášť a žolík pak drakovi dal
  // nízké skóre (stejná oprava jako scoreCardForSituation v AiDecisions.kt).
  let wallLeft  = oppWall;
  let castleDmg = 0;
  for (const fx of effects) {
    switch (fx.type) {
      case 'AttackWall':          wallLeft = Math.max(0, wallLeft - (fx.amount || 0)); break;
      case 'AttackCastle':
      case 'StealCastle':         castleDmg += fx.amount || 0; break;
      case 'XScaledAttackCastle': castleDmg += xValue / (fx.divisor || 2); break;
      case 'AttackPlayer': {
        const amt = fx.amount || 0;
        castleDmg += Math.max(0, amt - wallLeft);
        wallLeft = Math.max(0, wallLeft - amt);
        break;
      }
      case 'XScaledAttackPlayer': {
        const amt = xValue / (fx.divisor || 2);
        castleDmg += Math.max(0, amt - wallLeft);
        wallLeft = Math.max(0, wallLeft - amt);
        break;
      }
    }
  }
  if (castleDmg >= oppHpLeft) return winScore;

  // Dostaví karta hrad rovnou na vítěznou výšku?
  const buildTotal = effects.reduce((sum, fx) => {
    switch (fx.type) {
      case 'BuildCastle':         return sum + (fx.amount || 0);
      case 'ConvertWallToCastle': return sum + (self.wallHP || 0);
      case 'ResetCastleWall':     return sum + (self.startCastle - self.castleHP);
      case 'XScaledBuildCastle':  return sum + xValue / (fx.divisor || 2);
      default:                    return sum;
    }
  }, 0);
  if (buildTotal >= selfHpMissing) return winScore;

  // Váhy stejné jako scoreCardForSituation v AiDecisions.kt (body za jeden bod efektu,
  // jedno měřítko pro hrad, hradby, poškození i suroviny).
  const danger    = 1 + Math.max(0, 30 - self.castleHP) / 30;
  const progress  = Math.min(1, Math.max(0, self.castleHP / winTarget));
  const buildPt   = (2 + progress) * danger;
  const dmgPt     = 2 + Math.min(1, Math.max(0, 1 - oppHpLeft / winTarget));
  const wallPt    = 1.5 * danger;
  const oppWallPt = 1.5;
  let wallNow = oppWall;

  for (const fx of effects) {
    const amount = fx.amount || 0;
    switch (fx.type) {
      case 'AttackPlayer': {
        const absorbed = Math.min(amount, wallNow);
        wallNow -= absorbed;
        score += (amount - absorbed) * dmgPt + absorbed * oppWallPt;
        break;
      }
      case 'AttackCastle':        score += amount * dmgPt; break;
      case 'XScaledAttackPlayer': {
        const dmg = xValue / (fx.divisor || 2);
        const absorbed = Math.min(dmg, wallNow);
        wallNow -= absorbed;
        score += (dmg - absorbed) * dmgPt + absorbed * oppWallPt;
        break;
      }
      case 'XScaledAttackCastle': score += xValue / (fx.divisor || 2) * dmgPt; break;
      case 'XScaledBuildCastle':  score += xValue / (fx.divisor || 2) * buildPt; break;
      case 'AttackWall': {
        const hit = Math.min(amount, wallNow);
        wallNow -= hit;
        score += hit * oppWallPt;
        break;
      }
      case 'BuildCastle':         score += amount * buildPt; break;
      case 'ResetCastleWall':     score += (self.startCastle - self.castleHP) * buildPt + (self.startWall - (self.wallHP || 0)) * wallPt; break;
      case 'ConvertWallToCastle': score += (self.wallHP || 0) * (buildPt - wallPt); break;
      case 'BuildWall': {
        if (amount < 0) { score -= Math.min(-amount, self.wallHP || 0) * wallPt; break; }
        const effective = Math.max(0, Math.min(amount, (self.maxWall || 40) - (self.wallHP || 0)));
        score += effective * wallPt;
        break;
      }
      case 'AddMine': {
        const mine = Math.max(1, mines[fx.resType] || 1);
        score += 20 / mine;
        break;
      }
      case 'AddResource': {
        const res = resources[fx.resType] || 0;
        score += amount * (res < 3 ? 1.5 : 1);
        break;
      }
      case 'StealResource':  score += amount * 1.5; break;
      case 'DrainResource':  score += amount * 0.8; break;
      case 'DecisionChooseResource':
        if (fx.drain) score += Math.max(0, ...(fx.options || []).map(o => Math.min(o.amount, (opp.resources || {})[o.resType] || 0))) * 0.8;
        break;
      case 'Breakthrough':   if (castleDmg > 0) score += (fx.draw || 1) * 8 + 4; break;
      case 'DrawCard':       score += (fx.count || 1) * 8; break;
      case 'StealCastle':    score += amount * (dmgPt + buildPt); break;
      case 'DestroyMine':    score += 10; break;
      case 'StealCard':
        score += 12;
        break;
      case 'BurnCard':
        score += 8;
        break;
      case 'BoostCardAttack':  // Lich: posílí Kostlivce v ruce/balíčku i ty, co teprve přijdou
        score += amount * 4;
        break;
      default:
        score += 2;
    }
  }
  // Ve fallback (žádná dostupná karta): preferuj tu nejblíže k dostupnosti
  const res = resources[card.costType] || 0;
  const effectiveCost = Math.max(0, (card.cost || 0) + (card.costModifier || 0));
  const deficit = Math.max(0, effectiveCost - res);
  if (deficit > 0) score -= deficit * 5;  // penalizace za každý chybějící zdroj
  return score;
}

const { ratingSystem } = require('./RatingSystem');
const { GameLogger, compactState } = require('./GameLogger');

const MULLIGAN_HAND_SIZE    = 4;
const MULLIGAN_TIMEOUT_MS   = 35_000;   // 35 s na mulligan (VS intro ukusuje ~4 s); po vypršení auto-skip
const TURN_HAND_DRAW        = 1;
const ROUND_LIMIT           = 60;       // po konci tohoto kola rozhodne vyšší hrad; stejně v aplikaci (GameState.kt)
const TURN_SECONDS          = 45;
const TIMEBANK_SECONDS      = 60;
const AWAY_TURN_SECONDS     = 15;       // tah odpojeného hráče, který už nějaký tah promeškal
const AWAY_MAX_MISSED       = 4;        // tolik propadlých tahů odpojeného = prohra
// Nový tah se začne odpočítávat, až klient hráče na tahu nahlásí TURN_READY (doběhly
// animace soupeřových karet, banner „Tvůj tah“ a tiky aur) – animace se do času tahu
// nepočítají. Pojistka pro starý / zaseklý klient: nejpozději po TURN_READY_MAX_MS.
const TURN_READY_MAX_MS     = 8_000;
// Min. rozestup mezi GAME_STATE zprávami DORUČENÝMI SOUPEŘI během combo řetězce
// (viz _sendStateBothPaced). Hráč sám hraje karty bez zpoždění – jde jen o to,
// aby soupeřův klient stihl vykreslit/zaregistrovat jednu odhalenou kartu, než
// dorazí další, když hráč zahraje 2+ combo karty rychle po sobě.
const REVEAL_MIN_INTERVAL_MS = 1000;

/**
 * Karta z výběru (Rozhodnutí, krádež) jde do ruky; když je plná, skončí v odkládacím balíčku.
 * Stejné pravidlo jako offline (PlayerState.takeCard) – dřív se tu vybraná karta při plné ruce ztratila.
 */
function takeCard(state, card) {
  (state.hand.length < (state.maxHandSize || 7) ? state.hand : state.discardPile).push(card);
}

// Zprávy v zápase: počet v seznamu, rozestup a nejvyšší počet za minutu (stejně v OnlineLobbyViewModel.kt)
const EMOTES = 6, EMOTE_GAP_MS = 5_000, EMOTE_MAX = 3, EMOTE_WINDOW_MS = 60_000;

class GameSession {

  /**
   * @param {string}    gameId
   * @param {WebSocket} wsA
   * @param {string}    nameA
   * @param {WebSocket} wsB
   * @param {string}    nameB
   * @param {string[]|null} deckIdsA  – 30 base ID karet pro hráče A (null = náhodný)
   * @param {string[]|null} deckIdsB  – 30 base ID karet pro hráče B (null = náhodný)
   * @param {Function|null} onEnd     – callback(gameId) volaný při ukončení hry
   * @param {string}  castleSkinA/B  – kosmetický skin hradu (pro GAME_STATE.oppState, viz reconnect)
   * @param {string}  wallSkinA/B    – kosmetický skin hradby (pro GAME_STATE.oppState, viz reconnect)
   * @param {string}  background     – pozadí bojiště, vybrané JEDNOU serverem při matchmakingu,
   *                                   stejné pro oba hráče (viz pickBattleBackground() v server.js)
   */
  constructor(gameId, wsA, nameA, wsB, nameB, deckIdsA = null, deckIdsB = null, onEnd = null, mode = 'normal', abilitiesA = [], abilitiesB = [], deviceIdA = null, deviceIdB = null,
    castleSkinA = 'castle_player', wallSkinA = 'wall_player', castleSkinB = 'castle_player', wallSkinB = 'wall_player', background = 'castle_background') {
    this.gameId = gameId;
    this.onEnd  = onEnd;
    this.mode   = mode;   // 'normal' | 'super_random'
    this.friendly = false;   // výzva mezi přáteli: bez ratingu (nastaví server.js)

    this.ws        = { A: wsA,       B: wsB       };
    this.name      = { A: nameA,     B: nameB     };
    this.deviceId  = { A: deviceIdA, B: deviceIdB };
    this.deckIds   = { A: deckIdsA,  B: deckIdsB  };
    this.abilities = { A: abilitiesA, B: abilitiesB };
    // Kosmetika hráčů – server ji "trackuje" po celou dobu zápasu (ne jen v MATCH_FOUND),
    // aby ji GAME_STATE mohl dodat i při rekonstrukci matchInfo po restartu appky (reconnect).
    this.castleSkin = { A: castleSkinA, B: castleSkinB };
    this.wallSkin   = { A: wallSkinA,   B: wallSkinB   };
    this.background = background;

    // Game state
    this.state     = { A: null, B: null };
    this.phase     = 'mulligan';         // 'mulligan' | 'playing' | 'ended'
    this.activeSide = 'A';               // whose turn it is
    this.turnNumber = 0;

    // Mulligan tracking
    this.mulliganDone    = { A: false, B: false };
    this._mulliganTimers = { A: null, B: null };
    this._mulliganStartedAt = null;   // pro výpočet zbývajícího času při reconnectu

    // Quick-draw tracking (1 extra card on first turn, not in mulligan)
    this.quickDrawApplied = { A: false, B: false };

    // Empty-deck skip tracking: hra skončí až oba hráči přeskočí tah s prázdnými balíčky
    this.skippedEmptyDeck = { A: false, B: false };
    // Hráč v tomto tahu zahrál/odhodil kartu → jeho SKIP_TURN se nepočítá jako
    // pasivní přeskočení (klient posílá SKIP_TURN vždy, když jsou balíčky prázdné,
    // i po zahrání combo karet – bez tohoto by hra skončila předčasně).
    this.actedThisTurn = { A: false, B: false };
    // Zahození karty NEukončuje tah, ale je povolené jen 1× za kolo.
    this.discardUsedThisTurn = { A: false, B: false };
    // Fronta GAME_STATE zpráv čekajících na doručení SOUPEŘI s odstupem
    // REVEAL_MIN_INTERVAL_MS (viz _sendStateBothPaced/_queueRevealFor).
    // _revealTimer[side] != null ⇔ právě běží odstup po poslední doručené zprávě.
    this._revealQueue = { A: [], B: [] };
    this._revealTimer = { A: null, B: null };

    // Last played/discarded card (sent to both clients so they can animate it)
    this.lastPlayedCard    = null;
    this.lastPlayedAction  = null;  // 'PLAYED' | 'DISCARDED' | 'BURNED' | 'STOLEN'
    this.lastPlayedBySide  = null;
    this.lastPlayedCardIdx = null;  // index v ruce před zahráním

    // Timer
    this.timebank          = { A: TIMEBANK_SECONDS, B: TIMEBANK_SECONDS };
    this.turnStartedAt     = 0;   // kdy začal aktuální tah (fáze 1)
    this.timebankStartedAt = null; // null = ve fázi tahu; timestamp = ve fázi timebanku
    this.emotes            = { A: [], B: [] };   // časy poslaných zpráv (limit proti spamu)
    this.handFocus         = { A: { idx: -1 }, B: { idx: -1 } }; // karta v ruce, které se hráč dotýká (pořadí)
    this.turnPaused        = false; // nový tah čeká na TURN_READY (odpočet stojí)
    this._readyTimer       = null;
    this._turnTimer        = null;
    this._away             = new Set(); // odpojení hráči (čeká se na návrat)
    this.missedTurns       = { A: 0, B: 0 }; // tahy, které odpojenému propadly (vynuluje je jakákoli akce)
    this._shortTurn        = false;     // běží zkrácený tah odpojeného
    this.endReason         = null;      // 'AWAY' = prohra kvůli odpojení

    // Log of last actions (sent to both clients each state push)
    this.lastLog = [];
    // Per-side private log (sent only to that player – hides decision choices from opponent)
    this.privateLog = { A: [], B: [] };

    // Strukturovaný server-side log (soubor na disk)
    this._logger = new GameLogger(gameId);

    // Pending Decision state (set while waiting for DECISION_RESPONSE from client)
    this.pendingDecision      = null;  // { side, effect, isCombo, options }
    this._decisionTimer       = null;
    this._decisionStartedAt   = null;  // timestamp kdy byl odeslán DECISION_REQUEST
    this._decisionTurnPhaseMs = null;  // zbývající ms ve fázi kola v tom okamžiku (bez timebanku)
  }

  // ── Start ──────────────────────────────────────────────────────────────────

  start() {
    // Build decks – vlastní balíček pokud poslaný, jinak náhodný
    console.log(`[GameSession] ${this.name.A} deckIds: ${this.deckIds.A ? `${this.deckIds.A.length} karet` : 'náhodný'}`);
    console.log(`[GameSession] ${this.name.B} deckIds: ${this.deckIds.B ? `${this.deckIds.B.length} karet` : 'náhodný'}`);
    // super_random: oba hráči mají STEJNÉ složení balíčku, ale KAŽDÝ své vlastní
    // nezávislé instance karet s unikátním id.
    // Dřív se sdílel jeden balíček přes [...sharedSuperDeck] – to je jen MĚLKÁ kopie
    // pole, takže oba hráči drželi TYTÉŽ objekty karet se stejným id. Když pak jeden
    // ukradl kartu druhému (Telekineze/StealCard), dostaly se do jedné ruky dvě karty
    // se stejným id → duplicitní klíč v LazyRow ruky = pád UI. (Navíc by se sdílené
    // objekty navzájem mutovaly – costModifier, morph, isGenerated…)
    const sharedSuperDeck = this.mode === 'super_random' ? superBalancedDeck() : null;
    const buildDeck = (ids) => {
      if (sharedSuperDeck) {
        // Re-instancuj stejné složení → každý hráč vlastní karty s unikátním id.
        return shuffle(sharedSuperDeck.map(c => makeInstance(CARD_MAP.get(c.baseId) || c)));
      }
      return ids ? buildDeckFromIds(ids) : balancedDeck();
    };
    const deckA = buildDeck(this.deckIds.A);
    const deckB = buildDeck(this.deckIds.B);
    const counts = deck => deck.reduce((o, c) => { o[c.baseId] = (o[c.baseId] || 0) + 1; return o; }, {});
    if (!sharedSuperDeck) this._loggedDecks = { A: counts(deckA), B: counts(deckB) };   // pro export ze záznamu

    // Constructed ('normal'): start hradu 50 a cíl 100 – k výhře je to 50 bořením
    // i stavbou a hra po slabším dobírání neskončí za 2 kola (stejně jako offline,
    // CONSTRUCTED_START_CASTLE / CONSTRUCTED_WIN_TARGET v PlayerState.kt).
    // super_random zůstává na 30 / 70 (kvótovaný balíček, ověřená balance).
    const constructed = this.mode !== 'super_random';
    const startCastle = constructed ? 50 : 30;
    const baseTarget  = constructed ? 100 : 70;
    // Strop hradeb: 40 ve všech módech (klient MAX_WALL).
    const maxWall     = 40;
    this.state.A = createPlayerState(deckA, startCastle, maxWall);
    this.state.B = createPlayerState(deckB, startCastle, maxWall);

    // Aplikuj pasivní schopnosti na startovní stav (před rozdáním karet)
    applyPassiveAbilities(this.state.A, this.abilities.A);
    applyPassiveAbilities(this.state.B, this.abilities.B);

    // Vítězný cíl hradu (základ 100 constructed / 70 super_random):
    //   extra_castle  → vlastní cíl +5 (výměna za 5 HP navíc při startu)
    //   iron_bastion  → soupeřův cíl +5 (soupeř musí postavit více)
    // Obě schopnosti NESTACKUJÍ – navíc je vždy jen +5, ne +10.
    this.winTarget = {
      A: baseTarget + ((this.abilities.A.includes('extra_castle') || this.abilities.B.includes('iron_bastion')) ? 5 : 0),
      B: baseTarget + ((this.abilities.B.includes('extra_castle') || this.abilities.A.includes('iron_bastion')) ? 5 : 0)
    };

    // Deal opening hands
    drawCards(this.state.A, MULLIGAN_HAND_SIZE);
    drawCards(this.state.B, MULLIGAN_HAND_SIZE);

    // Pick who goes first (already decided in matchmaking, side A = first player)
    this.activeSide = 'A';

    // Notify both clients
    this._mulliganStartedAt = Date.now();
    for (const s of ['A', 'B']) this._send(s, { type: 'GAME_MULLIGAN', hand: this._serializeHand(s), timeoutMs: MULLIGAN_TIMEOUT_MS, start: this._startInfo(s) });

    // Auto-confirm after timeout if player hasn't responded
    for (const side of ['A', 'B']) {
      this._mulliganTimers[side] = setTimeout(() => {
        if (this.phase !== 'mulligan' || this.mulliganDone[side]) return;
        console.log(`[Mulligan ${this.gameId}] Timeout pro ${this.name[side]}(${side}) – auto-skip`);
        this.handleMulligan(side, []);
      }, MULLIGAN_TIMEOUT_MS);
    }
  }

  /** Hrady a hradby na začátku hry – bojiště je vidět už pod výměnou karet, dřív než přijde první GAME_STATE. */
  _startInfo(side) {
    const opp = side === 'A' ? 'B' : 'A';
    return {
      myCastle: this.state[side].castleHP, myWall: this.state[side].wallHP, myTarget: this.winTarget[side],
      oppCastle: this.state[opp].castleHP, oppWall: this.state[opp].wallHP, oppTarget: this.winTarget[opp]
    };
  }

  // ── Mulligan ───────────────────────────────────────────────────────────────

  /**
   * @param {'A'|'B'} side
   * @param {string[]} returnIds  – instance IDs the player wants to swap back
   */
  handleMulligan(side, returnIds) {
    console.log(`[Mulligan ${this.gameId}] ${this.name[side]}(${side}) odeslal – phase=${this.phase} doneA=${this.mulliganDone.A} doneB=${this.mulliganDone.B}`);
    if (this.phase !== 'mulligan') { console.log(`[Mulligan ${this.gameId}] BLOKOVÁNO – phase není mulligan`); return; }
    if (this.mulliganDone[side])   { console.log(`[Mulligan ${this.gameId}] BLOKOVÁNO – ${side} už odeslal`);  return; }

    // Zruš mulligan timer pro tuto stranu
    if (this._mulliganTimers[side]) { clearTimeout(this._mulliganTimers[side]); this._mulliganTimers[side] = null; }

    const ps = this.state[side];

    if (returnIds && returnIds.length > 0) {
      // Odděl vrácené a ponechané karty. `freedSlots` = pozice, které se
      // výměnou uvolnily; náhrady půjdou přesně tam, aby ponechané karty
      // nepřeskakovaly doleva (klient by ukázal teleport ještě před dolíznutím).
      const kept       = [];
      const returned   = [];
      const freedSlots = [];
      ps.hand.forEach((card, i) => {
        if (returnIds.includes(card.id)) { returned.push(card); freedSlots.push(i); }
        else kept.push(card);
      });
      ps.hand = kept.slice();

      // Lízni náhrady DŘÍV než vrácené karty dáš zpět do balíčku
      // → hráč nemůže dostat zpět přesně ty samé instance
      const keptCount = ps.hand.length;
      drawCards(ps, returned.length);
      const keptOnly = ps.hand.slice(0, keptCount);
      const drawn    = ps.hand.slice(keptCount);

      // Slož ruku zpět s náhradami v uvolněných slotech
      const rebuilt = [];
      let ki = 0, di = 0;
      for (let i = 0; i < keptOnly.length + drawn.length; i++) {
        if (freedSlots.includes(i) && di < drawn.length) rebuilt.push(drawn[di++]);
        else if (ki < keptOnly.length)                   rebuilt.push(keptOnly[ki++]);
        else if (di < drawn.length)                      rebuilt.push(drawn[di++]);
      }
      ps.hand = rebuilt;

      // Teď vrácené karty zamíchej do balíčku
      for (const c of returned) ps.deck.push(c);
      shuffle(ps.deck);
    }

    this.mulliganDone[side] = true;
    this._logger.logMulligan(side, returnIds ? returnIds.length : 0);

    // Acknowledge to the submitting player
    this._send(side, {
      type: 'MULLIGAN_OK',
      hand: this._serializeHand(side)
    });

    // Vždy notifikuj druhého hráče o potvrzení
    const other = side === 'A' ? 'B' : 'A';
    this._send(other, { type: 'OPPONENT_MULLIGAN_DONE' });

    // If both done → start game
    if (this.mulliganDone.A && this.mulliganDone.B) {
      // Pošli OPPONENT_MULLIGAN_DONE i tomu, kdo právě potvrdil (= druhý potvrzovatel),
      // aby měl klient spolehlivý signál pro watchdog recovery před příchodem GAME_STATE
      this._send(side, { type: 'OPPONENT_MULLIGAN_DONE' });
      console.log(`[Mulligan ${this.gameId}] Oba hráči hotovi → startGame`);
      this._startGame();
    } else {
      console.log(`[Mulligan ${this.gameId}] Čekám na ${other} → OPPONENT_MULLIGAN_DONE → ${this.name[other]}`);
    }
  }

  // ── Game start ─────────────────────────────────────────────────────────────

  _startGame() {
    this.phase      = 'playing';
    this.turnNumber = 1;

    // First player gets resources but NO extra draw
    generateResources(this.state[this.activeSide]);

    // quick_draw: hráč A (jde první) dostane 1 kartu navíc na začátku svého 1. tahu
    if (this.abilities[this.activeSide].includes('quick_draw') && !this.quickDrawApplied[this.activeSide]) {
      this.quickDrawApplied[this.activeSide] = true;
      drawCards(this.state[this.activeSide], 1);
    }

    // Transformuj shapeshiftery pro oba hráče před prvním tahem
    // (_advanceTurn to dělá automaticky od 2. tahu, ale první tah hráče A by bez toho byl netransformovaný)
    transformShapeShifters(this.state.A.hand, ALL_CARDS);
    transformShapeShifters(this.state.B.hand, ALL_CARDS);

    this._log(`Hra začala. Na tahu: ${this.name[this.activeSide]}`);

    this._logger.logStart({
      nameA:      this.name.A,      nameB:      this.name.B,
      deviceIdA:  this.deviceId.A,  deviceIdB:  this.deviceId.B,
      abilitiesA: this.abilities.A, abilitiesB: this.abilities.B,
      deckA:      this._loggedDecks?.A, deckB: this._loggedDecks?.B,
      mode:       this.mode,
      winTargetA: this.winTarget.A, winTargetB: this.winTarget.B,
      background: this.background, lookA: this._lookOf('A'), lookB: this._lookOf('B')
    });

    this._startTurnTimerWhenReady();  // nejdřív nastav stav časovače, pak pošli stav
    this._sendStateBoth();
  }

  /** Vzhled hráče do záznamu. Portrét zná jen MATCH_FOUND soupeře (starý klient posílá znak místo obrázku). */
  _lookOf(side) {
    const avatar = this.matchInfo?.[side === 'A' ? 'B' : 'A']?.opponentAvatar;
    return { avatar: /^player_icon_\d+$/.test(avatar) ? avatar : undefined, castle: this.castleSkin[side], wall: this.wallSkin[side] };
  }

  // ── Turn timer ─────────────────────────────────────────────────────────────
  //
  // Dvoufázové odpočítávání:
  //   Fáze 1 – kolo (TURN_SECONDS): hráč hraje zadarmo, timebank se nespotřebovává
  //   Fáze 2 – timebank hráče: pokud nevyprší → tah přeskočen
  //
  // Každý hráč má VLASTNÍ timebank (this.timebank[A/B]).
  // Při normálním zahrání karty / ukončení tahu se odečte jen čas strávený
  // v timebank fázi (elapsed - TURN_SECONDS).

  _startTurnTimer() {
    this._shortTurn = this._away.has(this.activeSide) && this.missedTurns[this.activeSide] > 0;
    this._resumeTurnTimer((this._shortTurn ? AWAY_TURN_SECONDS : TURN_SECONDS) * 1000);
  }

  /**
   * Spustí odpočet tahu se zadaným ZBÝVAJÍCÍM časem fáze tahu (ms).
   * _startTurnTimer() = plných TURN_SECONDS (začátek nového tahu).
   * Menší hodnota se používá při POKRAČOVÁNÍ tahu (combo karta, zahození,
   * vyřešené Rozhodnutí) – hráč nesmí dostat nových 15 s navíc.
   */
  _resumeTurnTimer(remainingTurnMs) {
    this._clearTurnTimer();
    const side             = this.activeSide;
    // turnStartedAt posunutý dozadu tak, aby _buildTimerFor hlásil přesně remainingTurnMs
    this.turnStartedAt     = Date.now() - (TURN_SECONDS * 1000 - remainingTurnMs);
    this.timebankStartedAt = null;   // začínáme ve fázi tahu

    // Fáze 1: zbytek času kola
    this._turnTimer = setTimeout(() => {
      if (this.activeSide !== side || this.phase !== 'playing') return;

      const bank = this.timebank[side];
      if (bank <= 0) {
        // Timebank prázdný → přeskoč okamžitě
        this._log(`${this.name[side]} vypršel čas – tah přeskočen.`);
        this._turnTimedOut(side);
        return;
      }

      // Fáze 2: začíná timebank tohoto hráče
      this.timebankStartedAt = Date.now();

      this._turnTimer = setTimeout(() => {
        if (this.activeSide !== side || this.phase !== 'playing') return;
        this.timebank[side]    = 0;
        this.timebankStartedAt = null;
        this._log(`${this.name[side]} vypršel čas i timebank – tah přeskočen.`);
        this._turnTimedOut(side);
      }, bank * 1000);

    }, remainingTurnMs);
  }

  /** Nový tah: odpočet stojí, dokud klient hráče na tahu nepošle TURN_READY (max. TURN_READY_MAX_MS). */
  _startTurnTimerWhenReady() {
    this._clearTurnTimer();
    this._clearReadyTimer();
    if (this._away.has(this.activeSide)) { this.turnPaused = false; this._startTurnTimer(); return; }
    this.turnPaused = true;
    const side = this.activeSide, turn = this.turnNumber;
    this._readyTimer = setTimeout(() => {
      this._readyTimer = null;
      if (this.activeSide === side && this.turnNumber === turn) this._turnReady(side);
    }, TURN_READY_MAX_MS);
  }

  _clearReadyTimer() {
    if (this._readyTimer) { clearTimeout(this._readyTimer); this._readyTimer = null; }
  }

  /** Hráč na tahu je připraven (nebo už hraje) → rozběhni odpočet a dej vědět oběma. */
  _turnReady(side) {
    if (!this.turnPaused || side !== this.activeSide || this.phase !== 'playing') return;
    this.turnPaused = false;
    this._clearReadyTimer();
    this._startTurnTimer();
    for (const s of ['A', 'B']) this._send(s, { type: 'TURN_TIMER', turnNumber: this.turnNumber, activeSide: this.activeSide, ...this._buildTimerFor(s) });
  }

  // ── Výpadek spojení (jako v Hearthstone) ───────────────────────────────────
  // Hra se nezastavuje: soupeř hraje dál a odpojenému běží jeho tah a po něm rezerva. Když nestihne ani tu,
  // tah propadne a každý další má jen AWAY_TURN_SECONDS. Po AWAY_MAX_MISSED propadlých tazích se mu rozpadne hrad a prohrává.

  playerAway(side) {
    this._away.add(side);
    if (this.phase === 'ended') return;
    this._sendAway(side);
    if (side === this.activeSide) this._turnReady(side);   // animace už nehlásí nikdo, tah běží hned
  }

  /** Řekne soupeři, že [side] je pryč a kolik tahů už promeškal. */
  _sendAway(side) {
    this._send(side === 'A' ? 'B' : 'A', { type: 'OPPONENT_AWAY', missed: this.missedTurns[side], maxMissed: AWAY_MAX_MISSED });
  }

  /** Hráči na tahu došel čas → další tah; odpojenému se propadlý tah počítá. */
  _turnTimedOut(side) {
    if (this._away.has(side)) {
      if (++this.missedTurns[side] >= AWAY_MAX_MISSED) {
        this._log(`${this.name[side]} se nevrátil – jeho hrad se rozpadl.`);
        this.state[side].castleHP = 0;
        this.endReason = 'AWAY';
        this._endGame(side === 'A' ? 'B' : 'A');
        return;
      }
      this._sendAway(side);
    }
    this._advanceTurn();
  }

  /** Návrat uprostřed zkráceného tahu: zbytek se doplní do plné délky (jednou za tah). */
  _extendShortTurn(side) {
    if (!this._shortTurn || this.phase !== 'playing' || side !== this.activeSide || !this._turnTimer || this.timebankStartedAt !== null) return;
    this._shortTurn = false;
    this._resumeTurnTimer(this._buildTimerFor(side).turnRemainingMs + (TURN_SECONDS - AWAY_TURN_SECONDS) * 1000);
    const opp = side === 'A' ? 'B' : 'A';
    this._flushRevealQueue(opp);
    this._send(opp, this._buildStateFor(opp));
  }

  _clearTurnTimer() {
    if (this._turnTimer) { clearTimeout(this._turnTimer); this._turnTimer = null; }
    this.timebankStartedAt = null;
  }

  _clearMulliganTimers() {
    for (const side of ['A', 'B']) {
      if (this._mulliganTimers[side]) { clearTimeout(this._mulliganTimers[side]); this._mulliganTimers[side] = null; }
    }
  }

  /**
   * Odečte spotřebovaný timebank aktivního hráče při jeho akci.
   * Voláno PŘED _clearTurnTimer().
   */
  _consumeTimebank(side) {
    if (this.timebankStartedAt === null) return;  // fáze tahu – timebank se nespotřebovává
    const bankUsed = Math.ceil((Date.now() - this.timebankStartedAt) / 1000);
    this.timebank[side] = Math.max(0, this.timebank[side] - bankUsed);
  }

  // ── Public: reconnect – pošli aktuální stav znovu ─────────────────────────

  resendStateTo(side, newWs) {
    this.ws[side] = newWs;
    this._away.delete(side);
    this._extendShortTurn(side);
    const away = side === 'A' ? 'B' : 'A';
    if (this._away.has(away) && this.phase !== 'ended') this._sendAway(away);   // mezitím vypadl i soupeř
    console.log(`[Reconnect ${this.gameId}] resendStateTo(${side}) phase=${this.phase} doneA=${this.mulliganDone.A} doneB=${this.mulliganDone.B}`);

    // Hra už skončila – hráč se reconnectoval poté, co mu GAME_OVER nedorazilo.
    // Pošleme mu finální stav + GAME_OVER znovu, aby odblokoval UI.
    if (this.phase === 'ended') {
      const w         = this._winner || 'DRAW';
      const winnerName = w === 'A' ? this.name.A : w === 'B' ? this.name.B : null;
      this._send(side, {
        type:        'GAME_OVER',
        winner:       w,
        winnerName,
        mode:         this.mode,
        youWin:       w === side,
        ratingChange: null,
        newRating:    null,
        ...this._statsAfter(side)
      });
      console.log(`[Reconnect ${this.gameId}] Hra skončila → posílám GAME_OVER znovu → ${side} (winner=${w})`);
      return;
    }

    if (this.phase === 'mulligan') {
      // Hotový mulligan se NEresetuje: dřív šlo odpojením a návratem vyměnit karty
      // podruhé, a protože se jeho časovač už nespustil, hra mohla v mulliganu uvíznout.
      // Klient dostane ruku s příznakem done → ukáže jen čekání na soupeře.
      // Nehotový mulligan dál hlídá původní časovač z _startMulligan.
      const mulliganElapsed   = this._mulliganStartedAt ? (Date.now() - this._mulliganStartedAt) : MULLIGAN_TIMEOUT_MS;
      const mulliganRemaining = Math.max(3000, MULLIGAN_TIMEOUT_MS - mulliganElapsed);
      this._send(side, { type: 'GAME_MULLIGAN', hand: this._serializeHand(side), timeoutMs: mulliganRemaining,
                         done: this.mulliganDone[side], start: this._startInfo(side) });
      // Pokud soupeř už svůj mulligan dokončil, informuj reconnectujícího hráče,
      // aby věděl, že stačí jen potvrdit svůj vlastní výběr.
      const other = side === 'A' ? 'B' : 'A';
      if (this.mulliganDone[other]) {
        console.log(`[Reconnect ${this.gameId}] ${other} už dokončil mulligan → posílám OPPONENT_MULLIGAN_DONE → ${side}`);
        this._send(side, { type: 'OPPONENT_MULLIGAN_DONE' });
      }
    } else if (this.phase === 'playing') {
      // Stavy čekající ve frontě jsou starší než ten aktuální → pošli je před ním,
      // ať po něm nedorazí a nepřepíšou ho.
      this._flushRevealQueue(side);
      this._send(side, this._buildStateFor(side));

      // Pokud čekáme na Decision odpověď od tohoto hráče, znovu pošli DECISION_REQUEST.
      // Klient ho při restartu appky neviděl – bez toho by neměl jak overlay zobrazit.
      if (this.pendingDecision && this.pendingDecision.side === side) {
        const pd      = this.pendingDecision;
        const effect  = pd.effect;
        // Zbývající čas = původní timeout mínus čas který už uplynul
        const totalDecisionMs = (this._decisionTurnPhaseMs || 0) + (this.timebank[side] * 1000);
        const elapsedMs       = this._decisionStartedAt ? (Date.now() - this._decisionStartedAt) : totalDecisionMs;
        const remainingMs     = Math.max(5000, totalDecisionMs - elapsedMs);
        console.log(`[Reconnect ${this.gameId}] Znovu posílám DECISION_REQUEST → ${side} (${effect.type}), remainingMs=${remainingMs}`);
        const reconnectMsg = this._decisionRequest(pd, remainingMs);
        this._send(side, reconnectMsg);
      }
    }
  }

  /** Nabídka výběru pro klienta – stejná při prvním poslání i po návratu do hry. */
  _decisionRequest(pd, timeoutMs) {
    const fx  = pd.effect;
    const msg = {
      type:       'DECISION_REQUEST',
      effectType: fx.type,
      cardType:   fx.cardType || null,
      picks:      fx.picks    || 4,
      curse:      !!fx.curse,        // DecisionCastAura: kletba na soupeře
      copies:     fx.copies   || 0,  // Kronikář věků
      options:    pd.options.map(c => ({
        id:           c.id,
        baseId:       c.baseId || c.id,
        name:         c.name,
        cost:         c.cost,
        costType:     c.costType,
        rarity:       c.rarity,
        costModifier: c.costModifier || 0,
        ...(c.auraTurns != null ? { auraTurns: c.auraTurns } : {}),
        ...(c.explodes != null ? { explodes: c.explodes } : {}),
        ...(c.auraAmount != null ? { auraAmount: c.auraAmount } : {})
      })),
      timeoutMs
    };
    if (fx.type === 'DecisionConvertResource') {
      msg.resourceOptions = pd.resourceOptions || [];
      msg.convertStep = pd.convertFrom ? 2 : 1;
      if (pd.convertFrom) { msg.convertFrom = pd.convertFrom; msg.picks = 3; }
    } else if (fx.type === 'DecisionChooseResource') {
      msg.resourceOptions = fx.options || [];
      msg.drain = !!fx.drain;
    }
    return msg;
  }

  // ── Action dispatcher ──────────────────────────────────────────────────────

  /**
   * Main entry point for client GAME_ACTION messages.
   * @param {'A'|'B'} side
   * @param {string}  action  – 'PLAY_CARD' | 'DISCARD_CARD' | 'END_TURN' | 'SKIP_TURN'
   * @param {object}  data    – action-specific payload
   */
  handleAction(side, action, data) {
    if (this.phase !== 'playing') {
      this._sendError(side, 'Hra není aktivní.');
      return;
    }

    // Klient doběhl animace začátku tahu → odpočet může běžet
    if (action === 'TURN_READY') {
      if (data.turn == null || data.turn === this.turnNumber) this._turnReady(side);
      return;
    }
    // Hráč se dotkl karty v ruce: soupeř uvidí vysunutý rub (jen pořadí, ne která karta to je).
    // Není to tah – nesmí hýbat odpočtem ani čekat na Rozhodnutí.
    if (action === 'HAND_FOCUS') {
      this._setHandFocus(side, this.state[side].hand.findIndex(c => c.id === data.cardId), data.mode);
      return;
    }
    // Předem daná zpráva soupeři; taky není tah
    if (action === 'EMOTE') { this._emote(side, data.id); return; }
    this.missedTurns[side] = 0;   // zase hraje
    // Hráč hraje dřív, než nahlásil připravenost → odpočet začíná teď
    if (this.turnPaused && side === this.activeSide) this._turnReady(side);

    // ── Čekáme na výběr Rozhodnutí ──────────────────────────────────────────
    if (this.pendingDecision) {
      if (action === 'DECISION_RESPONSE' && side === this.pendingDecision.side) {
        try { this._handleDecisionResponse(side, data); }
        finally { this._ensureTurnTimer(0); }
      } else if (side === this.pendingDecision.side) {
        this._sendError(side, 'Nejdříve vyber kartu (Rozhodnutí).');
      }
      return;
    }

    if (side !== this.activeSide) {
      this._sendError(side, 'Nejsi na tahu.');
      return;
    }

    // Zachyť zbývající čas PŘED vymazáním timeru – použijeme ho jako základ pro timeout Rozhodnutí.
    // Timeout = zbývající turn čas + zbývající timebank (resp. jen timebank pokud jsme v timebank fázi).
    const _now = Date.now();
    if (this.timebankStartedAt !== null) {
      // Jsme ve fázi timebanku → turn čas je pryč; zbývající čas bude jen z timebanku
      this._remainingTurnMsAtAction = 0;
    } else {
      // Jsme ve fázi kola → zbývající ms v tomto kole (bez Min5000 – přičteme timebank)
      this._remainingTurnMsAtAction = Math.max(0, TURN_SECONDS * 1000 - (_now - this.turnStartedAt));
    }

    this._consumeTimebank(side);  // odečti spotřebovaný timebank (pokud byl použit)
    this._clearTurnTimer();       // hráč reagoval – zastav odpočet

    try {
      switch (action) {
        case 'PLAY_CARD':    this._setHandFocus(side, -1, 'play'); this._handlePlayCard(side, data); break;
        case 'DISCARD_CARD': this._setHandFocus(side, -1, 'discard'); this._handleDiscardCard(side, data); break;
        case 'END_TURN':     this._handleEndTurn(side); break;
        case 'SKIP_TURN':    this._handleSkipTurn(side); break;
        default:
          this._sendError(side, `Neznámá akce: ${action}`);
      }
    } finally {
      this._ensureTurnTimer(this._remainingTurnMsAtAction);
    }
  }

  /**
   * Pořadí karty v ruce, které se hráč dotýká (-1 = žádné) → soupeři, jen při změně.
   * mode: 'look' = jen povytažená, 'play' / 'discard' = drží ji tam, kde by ji puštění zahrálo / zahodilo.
   * S idx -1 mode říká, že karta z ruky opravdu odešla (rub se nemá vracet).
   */
  _setHandFocus(side, idx, mode) {
    const m = mode === 'play' || mode === 'discard' ? mode : 'look';
    const cur = this.handFocus[side];
    if (cur.idx === idx && (idx < 0 || cur.mode === m)) return;
    this.handFocus[side] = { idx, mode: m };
    this._send(side === 'A' ? 'B' : 'A', { type: 'OPPONENT_FOCUS', idx, mode: m });
  }

  /** Zpráva z pevného seznamu (jen číslo, text má klient). Častější, než dovolují limity, se zahodí. */
  _emote(side, id) {
    if (!Number.isInteger(id) || id < 0 || id >= EMOTES) return;
    const now = Date.now(), sent = this.emotes[side] = this.emotes[side].filter(t => now - t < EMOTE_WINDOW_MS);
    if (sent.length >= EMOTE_MAX || now - (sent.at(-1) ?? -Infinity) < EMOTE_GAP_MS) return;
    sent.push(now);
    this._send(side === 'A' ? 'B' : 'A', { type: 'OPPONENT_EMOTE', id });
  }

  /**
   * Pojistka: běžící tah musí mít vždy odpočet. Odmítnutá akce (karta není v ruce, málo
   * surovin…) nebo výjimka při zpracování skončí dřív, než se odpočet zase rozběhne –
   * soupeř by pak čekal bez limitu. Pokračuje se jen se zbývajícím časem, nic navíc.
   */
  _ensureTurnTimer(remainingTurnMs) {
    if (this.phase !== 'playing' || this.pendingDecision || this.turnPaused || this._turnTimer) return;
    this._resumeTurnTimer(remainingTurnMs);
  }

  // ── Play card ──────────────────────────────────────────────────────────────

  _handlePlayCard(side, { cardId }) {
    const self = this.state[side];
    const opp  = this.state[side === 'A' ? 'B' : 'A'];

    // Find card in hand
    const cardIdx = self.hand.findIndex(c => c.id === cardId);
    if (cardIdx === -1) {
      this._sendError(side, 'Karta není v ruce.');
      return;
    }
    const card = self.hand[cardIdx];

    // Check resources – všechny typy (MAGIC, ATTACK, STONES, CHAOS) fungují stejně
    // X-kost karty spotřebují veškerý dostupný zdroj
    //
    // Klon (parita s offline updateCloneCards): platí se v surovině KOPÍROVANÉ
    // karty a cena = efektivní cena originálu +1 (+ případný costModifier na
    // Klonu samotném, např. Kletba cen). Bez zdroje (hráč ještě nic nezahrál)
    // platí Klon svou vlastní cenu. self.lastPlayedCard je tady ještě předchozí
    // vlastní karta – nastavuje se až po zahrání, tedy přesně zdroj kopie.
    const cloneSrc = (!card.isXCost
      && Array.isArray(card.effects) && card.effects.some(fx => fx.type === 'Clone'))
      ? self.lastPlayedCard : null;
    const res = cloneSrc ? cloneSrc.costType : card.costType;
    let xValue = 0;
    // effectiveCost = základní cena + costModifier, omezeno na 0–99
    const baseCost = cloneSrc
      ? Math.min(99, Math.max(0, (cloneSrc.cost || 0) + (cloneSrc.costModifier || 0))) + 1
      : (card.cost || 0);
    const effectiveCost = card.isXCost ? 0
      : Math.min(99, Math.max(0, baseCost + (card.costModifier || 0)));
    if (card.isXCost) {
      xValue = self.resources[res] || 0;
    } else {
      if (res && effectiveCost > 0 && (self.resources[res] || 0) < effectiveCost) {
        this._sendError(side, 'Nedostatek zdrojů.');
        return;
      }
    }
    // Karta je platná → příznaky až teď, odmítnutá akce hru nijak neovlivní (není to skip)
    this.skippedEmptyDeck[side] = false;
    this.actedThisTurn[side]    = true;
    // Snapshot zdrojů PŘED zaplacením – ConditionalEffect (ResourceAbove) se
    // vyhodnocuje proti tomuto stavu, aby karta mohla splnit vlastní podmínku.
    self._preCostResources = { ...self.resources };
    // Zaplatit až teď (X-kost = vynuluj, jinak odečti effectiveCost)
    if (card.isXCost) {
      self.resources[res] = 0;
    } else {
      if (res && effectiveCost > 0) self.resources[res] -= effectiveCost;
    }

    // Remove from hand → discard
    self.hand.splice(cardIdx, 1);
    self.discardPile.push(card);

    // Zapamatuj si zahranou kartu + index v ruce (před splice) pro zobrazení soupeři
    // baseId = skutečná karta (Shapeshifter/Zrcadlo/Klon) – klient zobrazí její jméno
    // displayBaseId = kopírovaná karta – klient může zobrazit její art (volitelně)
    this.lastPlayedCard    = { id: card.id, baseId: card.baseId, name: card.name,
                                displayBaseId: card.displayBaseId || null,
                                cost: card.cost, costType: card.costType, rarity: card.rarity,
                                isCombo: card.isCombo || false,
                                isGenerated: card.isGenerated || false,
                                costModifier: card.costModifier || 0,
                                playedAtTurn: this.turnNumber };
    this.lastPlayedAction  = 'PLAYED';
    this.lastPlayedBySide  = side;
    this.lastPlayedCardIdx = cardIdx;

    // Handle combo cards: apply effects only if isCombo check passes (always for now)
    // Nastav typ právě hrané karty před applyEffects – podmínka LastPlayedType to přečte
    // Zrcadlo, Klon a Měňavec mají typ karty, kterou právě jsou (jako offline updateMirrorCards / updateCloneCards)
    const isCopy   = t => card.effects.some(fx => fx.type === t);
    const typeCard = (isCopy('Mirror') && opp.lastPlayedCard) || (isCopy('Clone') && self.lastPlayedCard)
      || (card.displayBaseId && CARD_MAP.get(card.displayBaseId)) || card;
    const cardType = typeCard.displayBaseId && CARD_MAP.get(typeCard.displayBaseId)
      ? deriveCardType(CARD_MAP.get(typeCard.displayBaseId)) : deriveCardType(typeCard);
    self.lastPlayedType = cardType;

    // NextCardIsCombo: flag nastaven předchozí kartou → tato karta se chová jako combo (neukončí tah)
    let nextComboBoost = !!self.nextCardIsCombo;
    if (nextComboBoost) self.nextCardIsCombo = false;
    self.brokeThrough = false;
    // CloneNextPlayed: flag nastaven předchozí kartou → přidej kopie právě zahrané karty do balíčku
    // Další Chaotická replikace se nekopíruje (jinak by se množila sama); čeká se na první jinou kartu
    const cloneCount = (card.effects || []).some(f => f.type === 'CloneNextPlayed') ? 0 : self.cloneNextPlayed || 0;
    if (cloneCount > 0) {
      for (let i = 0; i < cloneCount; i++) {
        self.deck.push({ ...makeInstance(CARD_MAP.get(card.baseId) || card), isGenerated: true });
      }
      shuffle(self.deck);
      self.cloneNextPlayed = 0;
    }
    // DrawPerCardPlayed: efekty nastavené předchozími kartami → líz 1 za každý odpovídající filtr
    const drawCount = (self.drawCardOnPlay || []).filter(f => f === '' || f === cardType).length;
    for (let _dpc = 0; _dpc < drawCount; _dpc++) {
      const { burned: drawBurned, traps: drawTraps } = drawCards(self, 1, self.maxHandSize || 7);
      const oppSideForDrawBurn = side === 'A' ? 'B' : 'A';
      for (const bc of drawBurned) {
        this._send(side, { type: 'CARD_LOST', cardId: bc.id, baseId: bc.baseId || bc.id, ...cardFace(bc),
          action: 'BURNED', isGenerated: bc.isGenerated || false, ownCard: true, fromOverdraw: true });
        this._send(oppSideForDrawBurn, { type: 'CARD_LOST', cardId: bc.id, baseId: bc.baseId || bc.id, ...cardFace(bc),
          action: 'BURNED', isGenerated: bc.isGenerated || false, causedBySelf: true, fromOverdraw: true });
        this._log(`${this.name[side]} přetáhl – ${bc.name} shořela.`);
      }
      const _drawTrapOppSide = side === 'A' ? 'B' : 'A';
      for (const trap of drawTraps) {
        // POZOR: za past se NEposílá CARD_LOST pro samotnou "Bombu" (C37) –
        // ta je jen placeholder v balíčku kvůli cílenému odstranění (Likvidace).
        // Jako událost se hlásí výhradně exploze (C38) níž, jinak jedno líznutí
        // vypadá jako dvě spálené karty. Příčinu vysvětlí textová hláška.
        this._log(`${this.name[side]} lízl past – ${trap.name} vybuchla.`);
        const c38Tmpl2 = CARD_MAP.get('C38');
        if (c38Tmpl2) {
          const c38Inst2 = { ...makeInstance(c38Tmpl2), isGenerated: true };
          self.discardPile.push(c38Inst2);
          this._send(side,             { type: 'CARD_LOST', cardId: c38Inst2.id, baseId: c38Inst2.baseId || c38Inst2.id,
            action: 'BURNED', isGenerated: true, ownCard: true });
          this._send(_drawTrapOppSide, { type: 'CARD_LOST', cardId: c38Inst2.id, baseId: c38Inst2.baseId || c38Inst2.id,
            action: 'BURNED', isGenerated: true });
        }
      }
    }
    // GainResourcePerCardPlayed: přidej zdroje nastavené předchozí kartou (s filtrem typu)
    for (const grp of perCardGains(self)) {   // + aury Válečné bubny / zápal / Magický proud
      if (!grp.cardType || grp.cardType === cardType) {
        self.resources[grp.resType] = Math.min(MAX_RESOURCE, (self.resources[grp.resType] || 0) + grp.amount);
      }
    }
    // GainCastlePerCardPlayed: přidej HP hradu nastavené předchozí kartou (s filtrem typu)
    for (const gcpp of (self.gainCastlePerCardPlayed || [])) {
      if (!gcpp.cardType || gcpp.cardType === cardType) {
        self.castleHP = Math.min(MAX_CASTLE, self.castleHP + gcpp.amount);
      }
    }

    // ── Rozhodnutí: detekuj Decision efekt PŘED applyEffects ───────────────
    // Decision efekty jsou no-ops v engine.applyEffects; zpracováváme je zde.
    let decisionFx = card.effects.find(fx => DECISION_TYPES.has(fx.type));

    // Mirror/Klon: pokud kopírovaná karta obsahuje Decision efekt, propaguj ho sem.
    // Jinak by zůstal no-op a hráč by nedostal overlay na výběr.
    if (!decisionFx) {
      const mirrorFx = card.effects.find(fx => fx.type === 'Mirror');
      if (mirrorFx) {
        const mirrorSrc = opp.lastPlayedCard;
        if (mirrorSrc && mirrorSrc.effects) {
          decisionFx = mirrorSrc.effects.find(fx => DECISION_TYPES.has(fx.type)) || null;
        }
      }
      const cloneFx = card.effects.find(fx => fx.type === 'Clone');
      if (cloneFx) {
        const cloneSrc = self.lastPlayedCard;
        if (cloneSrc && cloneSrc.effects) {
          decisionFx = cloneSrc.effects.find(fx => DECISION_TYPES.has(fx.type)) || null;
        }
      }
    }

    const lostCards     = [];
    const selfLostCards = [];
    // Očista: které kletby na hrajícím zruší (do logu jako u offline poznámky)
    if (card.effects.some(fx => fx.type === 'CleanseCurses'))
      this.lastPlayedCard.cleansed = (self.auras || []).filter(a => CURSE_AURAS.has(a.kind)).map(a => a.kind);
    // Zrcadlo / Klon hrají efekty jiné karty (soupeřovy / mé poslední)
    const shownFx = [...card.effects,
      ...(card.effects.some(fx => fx.type === 'Mirror') && opp.lastPlayedCard ? opp.lastPlayedCard.effects || [] : []),
      ...(card.effects.some(fx => fx.type === 'Clone') && self.lastPlayedCard ? self.lastPlayedCard.effects || [] : [])];
    const hasFx = t => shownFx.some(fx => fx.type === t);
    // Hodnota, se kterou se karta hraje (závorka v popisu a poškození v logu) – vstup stejný jako v Card.withPlayedValue
    const pv = card.isXCost ? xValue : hasFx('AttackPerDiscard') ? self.discardPile.length
      : hasFx('WallStrike') ? self.wallHP : hasFx('MomentumAttack') ? (self.attackCardsThisTurn || 0) : null;
    if (pv !== null) { this.lastPlayedCard.pv = pv; this.lastPlayedCard.pvBonus = attackBonus(self); }
    const aurasBefore = [auraPower(self), auraPower(opp)];
    const handBefore  = new Set(self.hand.map(c => c.id));
    applyEffects(
      playEffects(card, self),
      self,
      opp,
      CARD_MAP,
      (c, action, overdraw) => lostCards.push({ card: c, action, overdraw: !!overdraw }),
      xValue,
      (c, action, overdraw) => selfLostCards.push({ card: c, action, overdraw: !!overdraw })
    );
    // Snapshot už není potřeba – vyčistit, aby neovlivnil další vyhodnocení
    delete self._preCostResources;
    // Do logu obou hráčů: seslané kletby, kletby z Prokleté brány a náhodně získané aury (na hráčích je oba vidí)
    const casts = gainedAuras(opp, aurasBefore[1]).filter(k => CURSE_AURAS.has(k) && AURA_SOURCE[k] !== card.baseId);
    const mine  = gainedAuras(self, aurasBefore[0]);
    const gate  = mine.filter(k => CURSE_AURAS.has(k));
    const gainA = hasFx('RandomAura') ? mine.filter(k => !CURSE_AURAS.has(k) && AURA_SOURCE[k] !== card.baseId) : [];
    if (casts.length) this.lastPlayedCard.casts = casts;
    if (gate.length)  this.lastPlayedCard.gate  = gate;
    if (gainA.length) this.lastPlayedCard.auras = gainA;
    // Karty kleteb do ruky (Temný kodex) jsou TAJNÉ – _buildStateFor je pošle jen majiteli
    const got = shownFx.some(fx => fx.type === 'RandomCurseCards' && fx.toHand)
      ? self.hand.filter(c => !handBefore.has(c.id) && c.isGenerated).map(c => c.baseId || c.id) : [];
    if (got.length) this.lastPlayedCard.got = got;
    // Průlom: zásah hradu dělá z karty combo
    if (self.brokeThrough) { nextComboBoost = true; self.brokeThrough = false; }
    // DrawCard efekt mohl přidat Shapeshifter do ruky – ihned ho transformuj,
    // aby hráč neviděl (a nepřehrál) netransformovanou kartu jako no-op
    transformShapeShifters(self.hand, ALL_CARDS, true);

    // Momentum: sleduj útočné karty zahranné v tomto tahu
    if (res === 'ATTACK') self.attackCardsThisTurn = (self.attackCardsThisTurn || 0) + 1;
    // Mirror/Clone: ulož předchozí lastPlayedCard pro Klon-po-Klonu
    const prevSelfLastPlayed = self.lastPlayedCard;
    // lastPlayedCard nastavit na zahranou kartu (soupeř může zkopírovat přes Zrcadlo)
    self.lastPlayedCard = card;
    // Mirror/Klon: aktualizuj lastPlayedCard na efektivně kopírovanou kartu,
    // aby příští Klon v ruce zkopíroval správnou kartu (Intuici), ne [Mirror]/[Clone] efekt.
    if (card.effects.some(fx => fx.type === 'Mirror') && opp.lastPlayedCard) {
      self.lastPlayedCard = opp.lastPlayedCard;
    } else if (card.effects.some(fx => fx.type === 'Clone') && prevSelfLastPlayed) {
      self.lastPlayedCard = prevSelfLastPlayed;
    }

    // Loguj změnu velikosti balíčku po AddToOpponentDeck
    const hasAOD = card.effects && card.effects.some(fx => fx.type === 'AddToOpponentDeck');
    if (hasAOD) {
      console.log(`[AOD] game=${this.gameId} card=${card.baseId} side=${side} oppDeckSize=${opp.deck.length}`);
    }

    // Zaloguj akci na disk
    this._logger.logAction({
      turn:       this.turnNumber,
      side,
      action:     'play',
      cardId:     card.id,
      cardBaseId: card.baseId || card.id,
      cardName:   card.name,
      costPaid:   card.isXCost ? xValue : effectiveCost,
      costType:   card.costType || null,
      isXCost:    card.isXCost || false
    }, compactState(this.state.A, this.state.B));

    // Notify both players about stolen/burned cards via structured CARD_LOST
    // (místo textového logu – klient zobrazí CardEvent s artworkem)
    const victimSide = side === 'A' ? 'B' : 'A';
    for (const { card: lc, action, overdraw } of lostCards) {
      const payload = {
        type:        'CARD_LOST',
        cardId:      lc.id,
        baseId:      lc.baseId || lc.id,
        ...cardFace(lc),
        action,
        isGenerated: lc.isGenerated || false,
        // StealCard i BurnCard berou vždy z opponent.hand (engine.js) → útočníkův
        // klient podle toho ví, že soupeři ubude RUB v ruce, a může ztrátu ukázat
        // ghost efektem nad jeho stripem. Ztráty z BALÍČKU (DecisionBurnOpponent)
        // tento příznak NEmají – tam se v ruce nic neděje.
        //
        // Přelíznutí (DrawBoth se soupeřovou plnou rukou) také NE: karta šla
        // z balíčku rovnou do odhazovacího, ruka zůstala stejně velká. Kdyby
        // sem šla, útočníkovi by se do fronty ghostů přidala položka, kterou
        // nikdy nic nespotřebuje, a kurzor by se rozjel na všechny další ztráty.
        fromHand:     !overdraw,
        fromOverdraw: !!overdraw
      };
      this._send(victimSide, payload);                            // oběť – jejich karta
      this._send(side,       { ...payload, causedByMe: true });   // útočník – způsobil ztrátu
      this._logger.logCardLost(side, action, lc.name || lc.id);
    }
    // Vlastní zahozené karty (RandomizeHands / Velký zmatek) – jde o hráčovy vlastní karty
    for (const { card: lc, action, overdraw } of selfLostCards) {
      const payload = {
        type:        'CARD_LOST',
        cardId:      lc.id,
        baseId:      lc.baseId || lc.id,
        ...cardFace(lc),
        action,
        isGenerated: lc.isGenerated || false,
        ownCard:     true,  // příznak: hráč přišel o vlastní kartu (ne soupeřovu)
        fromOverdraw: !!overdraw
      };
      this._send(side,       payload);          // hráč, který Velký zmatek zahrál
      this._send(victimSide, { ...payload, causedByMe: true });
      this._logger.logCardLost(side, action, lc.name || lc.id);
    }
    // POZNÁMKA: dřív se tu lastPlayedCard nulovalo při jakékoli vlastní ztrátě karty
    // (overdraw, past z DrawCard, RandomizeHands), aby ho následné GAME_STATE
    // nepřepsalo přes CARD_LOST-driven zobrazení spálené karty ve stejném slotu.
    // Klient teď ale sám řadí zobrazení za sebe (viz playedDisplayJob/reveal.join()
    // v OnlineLobbyViewModel.kt – GAME_STATE počká, až doběhne rozehraný řetěz
    // CARD_LOST revealů, teprve pak ukáže zahranou kartu), takže nulování tu už
    // jen škodilo: karta, která TAHLE past/přetažení SAMA způsobila (např.
    // "Průzkumník" táhnoucí past), zmizela úplně – nezobrazila se v odhazovacím
    // slotu ani se nezalogovala jako zahraná.

    // ── Decision: přeruš tah, pošli výběr hráči ─────────────────────────────
    if (decisionFx) {
      // Předej ID právě zahrané karty – DecisionFromDiscard ji vyloučí z nabídky
      // (karta je už v discardu, ale efekt by měl proběhnout "před" zahozením)
      const options = this._buildDecisionOptions(side, decisionFx, card.id);

      const isConvert = decisionFx.type === 'DecisionConvertResource';
      const isResourceDecision = decisionFx.type === 'DecisionChooseResource' ||
        (isConvert && RES_TYPES.some(t => (this.state[side].resources[t] || 0) > 0));

      // Pokud nejsou žádné možnosti (prázdný discard / balíček), přeskoč rozhodnutí
      // a pokračuj normálním průběhem – jinak by hráč uvízl bez možnosti výběru.
      // Výjimka: DecisionChooseResource nemá card options, ale má resourceOptions.
      if (options.length === 0 && !isResourceDecision) {
        console.log(`[Decision ${this.gameId}] Žádné options pro ${decisionFx.type} – přeskakuji`);
        // (pokračuje pod blokem if decisionFx)
      } else {
      this.pendingDecision = { side, effect: decisionFx, isCombo: (card.isCombo || nextComboBoost) && !self.webbedTurn, options };
      // Kámen mudrců, 1. krok: suroviny, které hráč má (co dá)
      if (isConvert) this.pendingDecision.resourceOptions = RES_TYPES
        .filter(t => (this.state[side].resources[t] || 0) > 0)
        .map(t => ({ resType: t, amount: this.state[side].resources[t] }));

      // Pošli aktuální stav oběma (suroviny odečteny, karta v discardu)
      this._sendStateBoth();

      // Timeout = zbývající turn čas + zbývající timebank hráče
      // (po _consumeTimebank je this.timebank[side] již aktuální)
      const decisionTurnPhaseMs = this._remainingTurnMsAtAction ?? 0;
      const decisionTimebankMs  = this.timebank[side] * 1000;
      const decisionTimeoutMs   = Math.max(5000, decisionTurnPhaseMs + decisionTimebankMs);

      // Zapamatuj si kdy začalo rozhodnutí – při _resolveDecision odečteme spotřebovaný timebank
      this._decisionStartedAt   = Date.now();
      this._decisionTurnPhaseMs = decisionTurnPhaseMs;

      // Pošli nabídku aktivnímu hráči
      const decisionMsg = this._decisionRequest(this.pendingDecision, decisionTimeoutMs);
      this.pendingDecision.deadline = Date.now() + decisionTimeoutMs;
      this._send(side, decisionMsg);
      // Soupeř ví, že se vybírá: animaci karty u něj spustí až další stav (starší klient zprávu ignoruje)
      this._send(side === 'A' ? 'B' : 'A', { type: 'OPPONENT_DECIDING' });

      // Auto-resolve po timeoutu – timebank byl spotřebován celý
      this._decisionTimer = setTimeout(() => {
        if (!this.pendingDecision || this.pendingDecision.side !== side) return;
        console.log(`[Decision ${this.gameId}] Timeout – auto-resolve`);
        // Nastav start na null, aby _resolveDecision neodečítal znovu (timeout = celý timebank pryč)
        this.timebank[side]         = 0;
        this._decisionStartedAt     = null;
        this._decisionTurnPhaseMs   = null;
        this._resolveDecision(side, options[0]?.id ?? null);
      }, decisionTimeoutMs);

      return;
      } // konec else (options.length > 0)
    }

    // ── Normální průběh ────────────────────────────────────────────────────
    const winner = checkWin(this.state.A, this.state.B, this.winTarget.A, this.winTarget.B);
    if (winner !== null) {
      this._endGame(winner);
      return;
    }

    // Non-combo karta → automaticky ukončí tah (jako offline hra)
    // nextComboBoost: flag nastaven předchozí kartou (NextCardIsCombo efekt) – tato karta se chová jako combo
    // Pavoučí síť (webbedTurn): tah končí i po combo kartě
    if ((!card.isCombo && !nextComboBoost) || self.webbedTurn) {
      this._advanceTurn(true);   // tah ukončila právě zahraná karta – nech ji vidět
    } else {
      // Combo karta (nebo boost z NextCardIsCombo) → hráč pokračuje v tahu
      // se ZBÝVAJÍCÍM časem (žádných +15 s navíc). Bez resume by serverový
      // timer zůstal vypnutý (handleAction ho vymazal) a hráče by nikdy nepřeskočil.
      this._resumeTurnTimer(this._remainingTurnMsAtAction ?? 0);
      this._sendStateBothPaced(side);
    }
  }

  // ── Decision: sestav nabídku karet ─────────────────────────────────────────

  _buildDecisionOptions(side, effect, playedCardId = null) {
    const self = this.state[side];
    const opp  = this.state[side === 'A' ? 'B' : 'A'];
    const n    = effect.picks || 4;

    switch (effect.type) {
      case 'DecisionBurnOpponent': {
        // N náhodných karet ze soupeřova balíčku (hráč si vybere, která shoří)
        return [...opp.deck]
          .filter(c => !isPileJunk(c))
          .sort(() => Math.random() - 0.5).slice(0, n);
      }
      case 'DecisionChooseType': {
        // N náhodných karet daného typu z celého poolu (šablony) – bez placeholderů.
        // costModifier zobrazí slevu (costReduction) přímo v nabídce, ne až po výběru.
        // cardType 'AURA' (Kniha zaklínadel) = libovolná karta s aurou na sobě (AddAura bez onOpponent / Ward), ne kletba
        // 'CURSE' (Kniha kleteb) = karta, která sesílá konkrétní kletbu
        const pool = effect.cardType === 'CURSE' ? curseCardPool()
          : ALL_CARDS.filter(c => (effect.cardType === 'AURA' ? isAuraCard(c) : deriveCardType(c) === effect.cardType) && !c.isPlaceholder);
        const costReduction = effect.costReduction || 0;
        return [...pool].sort(() => Math.random() - 0.5).slice(0, n)
          .map(c => ({ ...c, id: c.id, baseId: c.id, costModifier: costReduction > 0 ? -costReduction : 0 }));
      }
      case 'DecisionFromDiscard': {
        // N náhodných karet z vlastního odhazovacího balíčku – bez placeholderů
        // Vyloučí právě zahranou kartu – ta sice fyzicky leží v discardu, ale efekt
        // Vzpomínky by měl proběhnout "před" zahozením (hráč si nemůže vzít sám sebe)
        return [...self.discardPile]
          .filter(c => c.id !== playedCardId && !isPileJunk(c))
          .sort(() => Math.random() - 0.5)
          .slice(0, n);
      }
      case 'DecisionFromDeck': {
        // N náhodných karet z vlastního balíčku – bez pastí a mrtvých karet (Bomba/C37 přidaná přes C36)
        return [...self.deck]
          .filter(c => !isPileJunk(c))
          .sort(() => Math.random() - 0.5).slice(0, n);
      }
      case 'DecisionDrawFromDeck': {
        // Horních N karet z vlastního balíčku (pravý draw – bez shuffle, pořadí balíčku zachováno)
        return self.deck
          .filter(c => !isPileJunk(c))
          .slice(0, n)
          .map(c => effect.costReduction ? { ...c, costModifier: (c.costModifier || 0) - effect.costReduction } : c);
      }
      case 'DecisionMine': {
        // Přesně 4 možnosti: 1 náhodný důl každého typu (Magie, Útok, Kámen, Chaos).
        // Deduplikace přes baseId – karta s více AddMine efekty (Trifekta dolů) by se
        // jinak mohla objevit vícekrát pro různé typy.
        const mineTypes = ['MAGIC', 'ATTACK', 'STONES', 'CHAOS'];
        const seen = new Set();
        return mineTypes
          .map(resType => {
            const pool = ALL_CARDS.filter(c =>
              !seen.has(c.id) && !c.isPlaceholder &&
              c.effects.some(e => (e.type === 'AddMine' && e.resType === resType) ||
                                  (e.type === 'ConvertMine' && e.to === resType))
            );
            if (pool.length === 0) return null;
            // Nejdřív se losuje surovina ceny, pak karta (většina dolů stojí magii).
            const costs = [...new Set(pool.map(c => c.costType))];
            const cost  = costs[Math.floor(Math.random() * costs.length)];
            const group = pool.filter(c => c.costType === cost);
            const tmpl  = group[Math.floor(Math.random() * group.length)];
            seen.add(tmpl.id);
            return { ...tmpl, id: tmpl.id, baseId: tmpl.id };
          })
          .filter(Boolean);
      }
      case 'SmartJoker': {
        // Z každého typu (Magie, Útok, Stavba, Chaos) nejdřív filtr na dostupné karty,
        // teprve z nich vybere situačně nejlepší. Fallback = celý pool, pokud nic nedostupného.
        const cardTypes = ['Magie', 'Útok', 'Stavba', 'Chaos'];
        const winTarget = this.winTarget[side] || 70;
        const selfRes   = self.resources || {};
        return cardTypes
          .map(typeName => {
            const pool = ALL_CARDS.filter(c =>
              deriveCardType(c) === typeName && !c.isPlaceholder
            );
            if (pool.length === 0) return null;
            const affordable = pool.filter(c => {
              const res  = selfRes[c.costType] || 0;
              const cost = Math.max(0, (c.cost || 0) + (c.costModifier || 0));
              return res >= cost;
            });
            const candidates = affordable.length > 0 ? affordable : pool;
            const best = candidates.reduce((a, b) =>
              _scoreCardForSituation(b, self, opp, winTarget) >
              _scoreCardForSituation(a, self, opp, winTarget) ? b : a
            );
            return { ...best, id: best.id, baseId: best.id };
          })
          .filter(Boolean);
      }
      case 'PeekAndStealHand': {
        // Zobrazí celou ruku soupeře (bez placeholderů)
        return opp.hand.filter(c => !isPileJunk(c));
      }
      case 'DecisionChooseEffect': {
        // Válečná rada: každá volba = seznam efektů; karta-volba nese id __eff_N (klient si ji vykreslí sám)
        const src = ALL_CARDS.find(c => c.effects.includes(effect)) || CARD_MAP.get(String(playedCardId || '').split('_')[0]);
        if (!src) return [];
        return (effect.options || []).map((effs, i) => {
          const ex = effs.find(e => e.type === 'ExplodeCards');   // Krysař: klient ukáže, kolik krys vybuchne
          return { ...src, id: `__eff_${i}`, baseId: src.id, cost: 0, isCombo: false, effects: effs, discardEffects: [], ...(ex ? { explodes: explodeCount(opp, ex.cardId) } : {}) };
        });
      }
      case 'DecisionDiscardCopies': {
        // Kronikář věků: N náhodných (různých) karet z odhazovacího balíčku – bez právě zahrané a bez smetí
        const seen = new Set();
        return [...self.discardPile]
          .filter(c => c.id !== playedCardId && !isPileJunk(c))
          .sort(() => Math.random() - 0.5)
          .filter(c => { const b = c.baseId || c.id; if (seen.has(b)) return false; seen.add(b); return true; })
          .slice(0, n);
      }
      case 'DecisionCastAura':
        // Aury / kletby jako karty (baseId = karta, ze které aura je)
        return castChoices(effect, self, opp).map(cast => {
          const t = CARD_MAP.get(AURA_SOURCE[cast.kind]);
          return t ? { ...t, id: `__cast_${cast.kind}`, baseId: t.id, cost: 0, auraTurns: cast.turns, auraAmount: cast.amount, cast } : null;
        }).filter(Boolean);
      case 'DecisionStealAura':
        return stealableAuras(opp).map(a => {
          const t = CARD_MAP.get(AURA_SOURCE[a.kind]);
          return t ? { ...t, id: `__aura_opp_${a.kind}`, baseId: t.id, cost: 0, auraTurns: a.turnsLeft } : null;
        }).filter(Boolean);
      case 'DecisionDispelAura': {
        // Očista: aury obou stran jako karty (baseId = karta, ze které aura je)
        const mk = (a, mine) => {
          const t = CARD_MAP.get(AURA_SOURCE[a.kind]);
          return t ? { ...t, id: `__aura_${mine ? 'me' : 'opp'}_${a.kind}`, baseId: t.id, cost: 0, auraTurns: a.turnsLeft } : null;
        };
        return [...(self.auras || []).map(a => mk(a, true)), ...(opp.auras || []).map(a => mk(a, false))].filter(Boolean);
      }
      case 'DecisionChooseResource':
      case 'DecisionConvertResource':
        // Žádné karty – možnosti jsou resource options, posílají se zvlášť
        return [];
      default: return [];
    }
  }

  // ── Decision: zpracuj odpověď hráče ────────────────────────────────────────

  _handleDecisionResponse(side, { chosenId }) {
    if (!this.pendingDecision || this.pendingDecision.side !== side) {
      this._sendError(side, 'Žádné čekající rozhodnutí.');
      return;
    }
    // jen text: objekt od upraveného klienta by výběr shodil až po zrušení odpočtu a zápas by zamrzl
    this._resolveDecision(side, typeof chosenId === 'string' ? chosenId : null);
  }

  _resolveDecision(side, chosenId) {
    if (this._decisionTimer) { clearTimeout(this._decisionTimer); this._decisionTimer = null; }

    const { effect, isCombo } = this.pendingDecision;
    if (effect.type === 'DecisionConvertResource' && !this.pendingDecision.convertFrom) {
      // Kámen mudrců, 1. krok: zapamatuj surovinu a pošli 2. krok (na co se přemění)
      const pd   = this.pendingDecision;
      const from = (pd.resourceOptions.find(o => o.resType === chosenId) || pd.resourceOptions[0] || {}).resType;
      if (from) {
        pd.convertFrom = from;
        const n = this.state[side].resources[from] || 0;
        pd.resourceOptions = RES_TYPES.filter(t => t !== from).map(t => ({ resType: t, amount: n }));
        const timeoutMs = Math.max(5000, (pd.deadline || Date.now()) - Date.now());
        this._send(side, { type: 'DECISION_REQUEST', effectType: effect.type, cardType: null, picks: 3, options: [],
          resourceOptions: pd.resourceOptions, convertStep: 2, convertFrom: from, timeoutMs });
        this._decisionTimer = setTimeout(() => {
          if (this.pendingDecision !== pd) return;
          this.timebank[side] = 0; this._decisionStartedAt = null; this._decisionTurnPhaseMs = null;
          this._resolveDecision(side, null);
        }, timeoutMs);
        return;
      }
    }
    // Anti-cheat: vybrat lze jen kartu z NABÍDKY, kterou server poslal. Dřív se chosenId
    // hledalo rovnou v databázi karet / v celém balíčku – upravený klient si tak mohl
    // vzít libovolnou kartu ve hře. Neplatná volba = žádný výběr (efekt propadne).
    // DecisionChooseResource nemá karty; resType se ověřuje proti effect.options níž.
    const convertPd = effect.type === 'DecisionConvertResource' ? this.pendingDecision : null;
    if (effect.type !== 'DecisionChooseResource' && effect.type !== 'DecisionConvertResource'
        && !this.pendingDecision.options.some(c => c.id === chosenId)) {
      if (chosenId != null) console.warn(`[Decision ${this.gameId}] ${this.name[side]}: volba mimo nabídku (${String(chosenId).slice(0, 40)}) – ignoruji`);
      chosenId = null;
    }
    // Zaloguj rozhodnutí ještě před vymazáním pendingDecision
    const _chosenCard = this.pendingDecision.options.find(c => c.id === chosenId);
    this._logger.logDecision(side, effect.type, chosenId || null, _chosenCard?.name || null);
    this.pendingDecision = null;

    // Spotřebuj timebank hráče za dobu strávenou výběrem (pokud hráč odpověděl sám, ne timeout)
    // a zapamatuj si zbývající čas fáze tahu – u combo karet v něm hráč pokračuje
    // (timeout = _decisionStartedAt je null → zbývá 0).
    let remainingTurnMs = 0;
    if (this._decisionStartedAt !== null) {
      const decisionElapsed  = Date.now() - this._decisionStartedAt;
      const turnPhaseMs      = this._decisionTurnPhaseMs || 0;
      remainingTurnMs        = Math.max(0, turnPhaseMs - decisionElapsed);
      const timebankUsedMs   = Math.max(0, decisionElapsed - turnPhaseMs);
      const timebankUsedSec  = Math.ceil(timebankUsedMs / 1000);
      this.timebank[side]    = Math.max(0, this.timebank[side] - timebankUsedSec);
      this._decisionStartedAt   = null;
      this._decisionTurnPhaseMs = null;
    }

    const self = this.state[side];
    const opp  = this.state[side === 'A' ? 'B' : 'A'];

    switch (effect.type) {
      case 'DecisionCastAura': {
        if (_chosenCard) {
          castChosenAura(effect, _chosenCard.cast, self, opp);
          this._log(`${this.name[side]} ${effect.curse ? 'seslal kletbu' : 'spustil auru'}: ${_chosenCard.name}.`);
        }
        break;
      }
      case 'DecisionBurnOpponent': {
        if (chosenId) {
          const idx = opp.deck.findIndex(c => c.id === chosenId);
          if (idx !== -1) {
            const [burned] = opp.deck.splice(idx, 1);
            opp.discardPile.push(burned);
            const oppSide = side === 'A' ? 'B' : 'A';
            // fromHand se ZÁMĚRNĚ neposílá – Likvidace pálí z BALÍČKU, soupeři se
            // ruka nezmenší a položka ve frontě ghostů by se nikdy nespotřebovala.
            const payload = { type: 'CARD_LOST', cardId: burned.id, baseId: burned.baseId || burned.id,
              action: 'BURNED', isGenerated: burned.isGenerated || false };
            this._send(oppSide, payload);
            this._send(side, { ...payload, causedByMe: true });
            // Textová hláška do logu – offline ji má (logBurnedFromOppDeck),
            // online chyběla, takže po Likvidaci nebylo v logu napsané, co shořelo.
            this._log(`${this.name[side]} zahodil ze soupeřova balíčku: ${burned.name}.`);
          }
        }
        break;
      }
      case 'DecisionChooseType': {
        if (chosenId) {
          const tmpl = CARD_MAP.get(chosenId);
          if (tmpl) {
            const costReduction = effect.costReduction || 0;
            const newCard = { ...makeInstance(tmpl), isGenerated: true };
            if (costReduction > 0) newCard.costModifier = -costReduction;
            takeCard(self, newCard);
            const discountStr = costReduction > 0 ? ` (−${costReduction})` : '';
            this._logFor(side, `${this.name[side]} přidal ${tmpl.name}${discountStr} do ruky.`);
          }
        }
        break;
      }
      case 'DecisionFromDiscard': {
        if (chosenId) {
          const idx = self.discardPile.findIndex(c => c.id === chosenId);
          if (idx !== -1) {
            const [card] = self.discardPile.splice(idx, 1);
            takeCard(self, { ...card, isGenerated: true });
            this._logFor(side, `${this.name[side]} vrátil ${card.name} z odhazovacího balíčku.`);
          }
        }
        break;
      }
      case 'DecisionFromDeck': {
        if (chosenId) {
          const orig = self.deck.find(c => c.id === chosenId);
          if (orig) {
            // Kopie – originál zůstane v balíčku, do ruky přijde kopie s novým ID
            const copy = { ...orig, id: `${orig.baseId || orig.id}_copy_${Date.now()}_${++_genCounter}`, isGenerated: true };
            takeCard(self, copy);
            this._logFor(side, `${this.name[side]} zkopíroval z balíčku: ${orig.name}.`);
          }
        }
        break;
      }
      case 'DecisionDrawFromDeck': {
        if (chosenId) {
          const idx = self.deck.findIndex(c => c.id === chosenId);
          if (idx !== -1) {
            const drawn = self.deck.splice(idx, 1)[0]; // pravý draw – karta opustí balíček
            const orig  = effect.costReduction ? { ...drawn, costModifier: (drawn.costModifier || 0) - effect.costReduction } : drawn;
            takeCard(self, orig);
            this._logFor(side, `${this.name[side]} vytáhl z balíčku: ${orig.name}.`);
          }
        }
        break;
      }
      case 'DecisionMine': {
        if (chosenId) {
          const tmpl = CARD_MAP.get(chosenId);
          if (tmpl) {
            const newCard = { ...makeInstance(tmpl), isGenerated: true };
            takeCard(self, newCard);
            this._logFor(side, `${this.name[side]} si vybral důl: ${tmpl.name}.`);
          }
        }
        break;
      }
      case 'SmartJoker': {
        if (chosenId) {
          const tmpl = CARD_MAP.get(chosenId);
          if (tmpl) {
            const newCard = { ...makeInstance(tmpl), isGenerated: true };
            takeCard(self, newCard);
            this._logFor(side, `${this.name[side]} si zvolil Magického žolíka: ${tmpl.name}.`);
          }
        }
        break;
      }
      case 'PeekAndStealHand': {
        if (chosenId) {
          const idx = opp.hand.findIndex(c => c.id === chosenId);
          if (idx !== -1) {
            const [stolen] = opp.hand.splice(idx, 1);
            const oppSide  = side === 'A' ? 'B' : 'A';
            const payload  = { type: 'CARD_LOST', cardId: stolen.id, baseId: stolen.baseId || stolen.id,
              action: 'STOLEN', isGenerated: stolen.isGenerated || false, fromHand: true };
            this._send(oppSide, payload);
            this._send(side, { ...payload, causedByMe: true });
            // Shapeshifter: vlož čerstvou instanci C34 (bez displayBaseId) – bude se znovu transformovat
            const stolenBase = stolen.baseId === 'C34'
              ? { ...makeInstance(CARD_MAP.get('C34') || stolen) }
              : { ...stolen, id: `${stolen.baseId || stolen.id}_stolen_${Date.now()}_${++_genCounter}` };
            stolenBase.isGenerated = true;
            takeCard(self, stolenBase);
            this._log(`${this.name[side]} ukradl ze soupeřovy ruky: ${stolen.name}.`);
          }
        }
        break;
      }
      case 'DecisionChooseEffect': {
        const idx = parseInt(String(chosenId || '').replace('__eff_', ''), 10);
        const effs = (effect.options || [])[idx];
        if (effs) {
          applyEffects(effs, self, opp, CARD_MAP, () => {}, 0, () => {});
          this._logFor(side, `${this.name[side]} zvolil: ${effs.map(e => e.type + ' ' + (e.amount || '')).join(', ')}.`);
        }
        break;
      }
      case 'DecisionDiscardCopies': {
        const card = chosenId && self.discardPile.find(c => c.id === chosenId);
        const tmpl = card && CARD_MAP.get(card.baseId || card.id);
        if (tmpl) {
          for (let i = 0; i < (effect.copies || 2); i++) {
            const copy = { ...makeInstance(tmpl), isGenerated: true };
            self.deck.splice(Math.floor(Math.random() * (self.deck.length + 1)), 0, copy);
          }
          this._logFor(side, `${this.name[side]} zamíchal do balíčku ${effect.copies || 2}× ${tmpl.name}.`);
        }
        break;
      }
      case 'DecisionStealAura': {
        const a = stealableAuras(opp).find(x => `__aura_opp_${x.kind}` === chosenId);
        if (!a) break;
        opp.auras = opp.auras.filter(x => x !== a);
        addAura(self, a.kind, a.turnsLeft, a.amount);
        this._log(`${this.name[side]} ukradl auru: ${(CARD_MAP.get(AURA_SOURCE[a.kind]) || {}).name || a.kind}.`);
        break;
      }
      case 'DecisionDispelAura': {
        if (!chosenId) break;
        const mine = String(chosenId).startsWith('__aura_me_');
        const kind = String(chosenId).replace(/^__aura_(me|opp)_/, '');
        const owner = mine ? self : opp;
        const before = (owner.auras || []).length;
        const gone = (owner.auras || []).find(a => a.kind === kind);
        if (gone && mine) undoTurnBonus(self, cursePower(gone, opp));
        owner.auras = (owner.auras || []).filter(a => a.kind !== kind);
        if (owner.auras.length < before) this._log(`${this.name[side]} – Očista: zrušená aura ${(CARD_MAP.get(AURA_SOURCE[kind]) || {}).name || kind}.`);
        break;
      }
      case 'DecisionConvertResource': {
        // Kámen mudrců, 2. krok: chosenId = cílová surovina (ověří se proti nabídce)
        const to = ((convertPd.resourceOptions || []).find(o => o.resType === chosenId) || (convertPd.resourceOptions || [])[0] || {}).resType;
        const n  = convertResource(self, convertPd.convertFrom, to);
        if (to) this._logFor(side, `${this.name[side]} přeměnil ${n}× ${String(convertPd.convertFrom).toLowerCase()} na ${to.toLowerCase()}.`);
        break;
      }
      case 'DecisionChooseResource': {
        // chosenId je resType (např. "MAGIC", "ATTACK", "STONES")
        const chosen = (effect.options || []).find(o => o.resType === chosenId);
        if (chosen && effect.drain) {
          // Sabotér: vybranou surovinu ztratí soupeř
          opp.resources[chosen.resType] = Math.max(0, (opp.resources[chosen.resType] || 0) - chosen.amount);
          this._logFor(side, `Soupeř ztrácí ${chosen.amount}× ${chosen.resType.toLowerCase()}.`);
        } else if (chosen) {
          self.resources[chosen.resType] = Math.min(MAX_RESOURCE, (self.resources[chosen.resType] || 0) + chosen.amount);
          this._logFor(side, `${this.name[side]} si vybral ${chosen.amount}× ${chosen.resType.toLowerCase()}.`);
        }
        break;
      }
    }

    // lastPlayedCard už byl zalogován při prvním state pushu (řádek s _sendStateBoth()
    // před DECISION_REQUEST) → normálně ho vymažeme, aby se nezalogoval znovu.
    //
    // VÝJIMKA: DecisionBurnOpponent (Likvidace) a PeekAndStealHand (Zákeřný špeh)
    // způsobí ZTRÁTU SOUPEŘOVY karty → CARD_LOST(causedByMe) výše dočasně přepíše
    // klientův "poslední zahraná karta" slot na tu ZTRACENOU kartu (s prstencem
    // BURNED/STOLEN). Bez opětovného odeslání by se toto přepsání NIKDY nevrátilo
    // zpět na "zahráno Likvidace" – klient nemá jak si to sám opravit, protože další
    // GAME_STATE dorazí s lastPlayedCard=null a klient necháva starou hodnotu beze
    // změny. Necháme tedy lastPlayedCard živé i pro tento další state push; klient
    // deduplikuje log podle unikátního card.id, takže re-odeslání STEJNÉ karty
    // nezpůsobí duplicitní log záznam, ale correctly opraví zobrazený slot.
    const causesOpponentLoss = effect.type === 'DecisionBurnOpponent' || effect.type === 'PeekAndStealHand';
    if (!causesOpponentLoss) {
      this.lastPlayedCard   = null;
      this.lastPlayedAction = null;
    }

    // Vybraný nebo líznutý Měňavec se promění hned, jinak by šel zahrát naprázdno
    transformShapeShifters(self.hand, ALL_CARDS, true);

    const winner = checkWin(this.state.A, this.state.B, this.winTarget.A, this.winTarget.B);
    if (winner !== null) { this._endGame(winner); return; }

    if (!isCombo) {
      this._advanceTurn(true);   // tah ukončila právě dohraná karta s Rozhodnutím
    } else {
      // Combo: hráč pokračuje v tahu – POUZE se zbývajícím časem.
      // Dřív se restartoval plných 15 s → hráč získal čas navíc za každé Rozhodnutí.
      this._resumeTurnTimer(remainingTurnMs);
      this._sendStateBothPaced(side);
    }
  }

  // ── Discard card ───────────────────────────────────────────────────────────

  _handleDiscardCard(side, { cardId }) {
    // Zahození je povolené jen 1× za kolo
    if (this.discardUsedThisTurn[side]) {
      this._sendError(side, 'Zahodit lze jen jednu kartu za kolo.');
      return;
    }

    const self = this.state[side];

    const cardIdx = self.hand.findIndex(c => c.id === cardId);
    if (cardIdx === -1) {
      this._sendError(side, 'Karta není v ruce.');
      return;
    }
    this.discardUsedThisTurn[side] = true;
    // Hráč odhodil kartu → resetuj příznak prázdného přeskočení
    this.skippedEmptyDeck[side] = false;
    this.actedThisTurn[side]    = true;

    const card = self.hand.splice(cardIdx, 1)[0];
    self.discardPile.push(card);

    this.lastPlayedCard   = { id: card.id, baseId: card.baseId, name: card.name,
                               displayBaseId: card.displayBaseId || null,
                               cost: card.cost, costType: card.costType, rarity: card.rarity,
                               isCombo: card.isCombo || false,
                               isGenerated: card.isGenerated || false,
                               costModifier: card.costModifier || 0,
                               playedAtTurn: this.turnNumber };
    this.lastPlayedAction  = 'DISCARDED';
    this.lastPlayedBySide  = side;
    this.lastPlayedCardIdx = cardIdx;

    this._log(`${this.name[side]} odhodil ${card.name}`);
    this._logger.logAction({
      turn:       this.turnNumber,
      side,
      action:     'discard',
      cardId:     card.id,
      cardBaseId: card.baseId || card.id,
      cardName:   card.name,
      costPaid:   null,
      isXCost:    false
    }, compactState(this.state.A, this.state.B));

    // ── Mechanika "Zahození": alternativní efekty MÍSTO normálního zahrání ────
    // card.effects se NEAPLIKUJÍ – jde o kartu se speciálním chováním, které
    // se spustí právě a jen když je zahozena (ne zahrána).
    if (card.discardEffects && card.discardEffects.length > 0) {
      const opp = this.state[side === 'A' ? 'B' : 'A'];
      const lostCards     = [];
      const selfLostCards = [];
      applyEffects(
        card.discardEffects, self, opp, CARD_MAP,
        (c, action, overdraw) => lostCards.push({ card: c, action, overdraw: !!overdraw }),
        0,
        (c, action, overdraw) => selfLostCards.push({ card: c, action, overdraw: !!overdraw })
      );
      this._log(`Zahozením karty ${card.name} se spustil efekt!`);

      const victimSide = side === 'A' ? 'B' : 'A';
      for (const { card: lc, action, overdraw } of lostCards) {
        const payload = { type: 'CARD_LOST', cardId: lc.id, baseId: lc.baseId || lc.id, action, isGenerated: lc.isGenerated || false, fromHand: !overdraw, fromOverdraw: !!overdraw };
        this._send(victimSide, payload);
        this._send(side,       { ...payload, causedByMe: true });
        this._logger.logCardLost(side, action, lc.name || lc.id);
      }
      for (const { card: lc, action, overdraw } of selfLostCards) {
        const payload = { type: 'CARD_LOST', cardId: lc.id, baseId: lc.baseId || lc.id, action, isGenerated: lc.isGenerated || false, ownCard: true, fromOverdraw: !!overdraw };
        this._send(side,       payload);
        this._send(victimSide, { ...payload, causedByMe: true });
        this._logger.logCardLost(side, action, lc.name || lc.id);
      }

      // Líznutý Měňavec se promění hned, stejně jako po zahrané kartě
      transformShapeShifters(self.hand, ALL_CARDS, true);

      const winner = checkWin(this.state.A, this.state.B, this.winTarget.A, this.winTarget.B);
      if (winner !== null) {
        this._endGame(winner);
        return;
      }
    }

    // Zahození NEukončuje tah (1× za kolo) – hráč pokračuje, stejně jako po combo
    // kartě, tj. se ZBÝVAJÍCÍM časem tahu (žádných +15 s navíc)
    this._resumeTurnTimer(this._remainingTurnMsAtAction ?? 0);
    this._sendStateBoth();
  }

  // ── End turn ───────────────────────────────────────────────────────────────

  _handleEndTurn(side) {
    // Hráč aktivně ukončil tah → resetuj příznak prázdného přeskočení
    this.skippedEmptyDeck[side] = false;
    // Vymaž lastPlayedCard, aby se karta nezalogovala podruhé v GAME_STATE po změně tahu
    // (platí zejména pro combo karty, kde _sendStateBoth bylo voláno i při zahraní karty)
    this.lastPlayedCard   = null;
    this.lastPlayedAction = null;
    this._advanceTurn();
  }

  // ── Skip turn (empty deck) ─────────────────────────────────────────────────

  _handleSkipTurn(side) {
    // Stejně jako END_TURN: vymaž lastPlayedCard, aby nedošlo k duplicitě v logu
    this.lastPlayedCard   = null;
    this.lastPlayedAction = null;

    // Hráč tento tah zahrál/odhodil kartu (např. combo řetěz) → nejde o pasivní
    // přeskočení, ale o normální ukončení tahu. Klient posílá SKIP_TURN vždy,
    // když jsou oba balíčky prázdné – bez této kontroly by hra skončila hned,
    // jakmile soupeř předtím skutečně přeskočil.
    if (this.actedThisTurn[side]) {
      this.skippedEmptyDeck[side] = false;
      this._advanceTurn();
      return;
    }

    const self = this.state[side];
    const opp  = this.state[side === 'A' ? 'B' : 'A'];

    // S Únavou hra přeskočením nekončí, prázdný balíček ubírá hrad
    if (self.fatigueOn) { this._advanceTurn(); return; }

    // Both decks empty → zaznamenej, že tento hráč přeskočil
    // Hra skončí teprve až OBA hráči přeskočí tah s prázdnými balíčky
    if (self.deck.length === 0 && opp.deck.length === 0) {
      this.skippedEmptyDeck[side] = true;
      if (this.skippedEmptyDeck.A && this.skippedEmptyDeck.B) {
        // Oba přeskočili → rozhodne hrad
        const winner = resolveByHp(this.state.A, this.state.B);
        this._log('Oba hráči přeskočili s prázdnými balíčky – konec hry!');
        this._endGame(winner);
        return;
      }
      // Jeden z hráčů teprve přeskočil – předej tah druhému
      this._advanceTurn();
      return;
    }

    // Balíčky ještě nejsou oba prázdné – resetuj příznaky a pokračuj normálně
    this.skippedEmptyDeck = { A: false, B: false };
    this._advanceTurn();
  }

  /** Skončila by hra, kdyby [side] teď předal tah? (soupeř už přeskočil s prázdnými balíčky, nebo je poslední tah limitu kol) */
  _passEndsGame(side) {
    if (this.phase !== 'playing' || this.activeSide !== side || this._turnEnding) return false;
    if (side === 'B' && this.turnNumber >= ROUND_LIMIT) return true;   // kolo končí tahem strany B
    return !this.actedThisTurn[side] && this.skippedEmptyDeck[side === 'A' ? 'B' : 'A']
      && this.state.A.deck.length === 0 && this.state.B.deck.length === 0;
  }

  // ── Advance turn ───────────────────────────────────────────────────────────

  /**
   * @param {boolean} keepLastPlayed – true, když tah ukončila PRÁVĚ zahraná karta
   *   (auto-advance po nekombo kartě / po vyřešení Rozhodnutí). Taková karta se
   *   nesmí vynulovat níž při pasti/přetažení soupeře – hráč by pak vůbec neviděl
   *   (ani v logu), čím tah ukončil. Volající, kteří lastPlayedCard nulují sami
   *   (_handleEndTurn/_handleSkipTurn), nechávají false.
   */
  _advanceTurn(keepLastPlayed = false) {
    // Tah ukončila zahraná karta → nejdřív pošli stav jen s jejím účinkem, teprve pak
    // začátek dalšího tahu (lízání, suroviny, tiky aur, přelíznutí). Klient tak další
    // zprávu podrží, dokud nedoběhne animace karty, a nový tah nezačne uprostřed ní.
    // turnEnding: v tomhle mezistavu je hrající pořád „na tahu“, ale hrát už nesmí (klient zamkne ruku;
    // jinak šlo během animace na pomalejším zařízení zahrát další kartu, kterou server pak odmítl).
    if (keepLastPlayed) { this._turnEnding = true; try { this._sendStateBoth(); } finally { this._turnEnding = false; } }

    // Reset per-card-played efektů pro hráče, který právě skončil tah
    const prevState = this.state[this.activeSide];
    prevState.drawCardOnPlay = [];
    prevState.gainResourcePerCardPlayed = [];
    prevState.gainCastlePerCardPlayed = [];
    prevState.cloneNextPlayed = 0;
    prevState.attackCardsThisTurn = 0;
    prevState.nextCardIsCombo = false;

    // Switch active side
    this.activeSide = this.activeSide === 'A' ? 'B' : 'A';
    // Nový tah = hráč zatím nejednal (pro rozlišení SKIP_TURN vs. konec tahu po combu)
    this.actedThisTurn[this.activeSide] = false;
    // Nový tah = zahození opět k dispozici
    this.discardUsedThisTurn[this.activeSide] = false;
    // Increment round counter only when A's turn starts (= one full round completed)
    if (this.activeSide === 'A') {
      this.turnNumber++;
    }

    const next = this.state[this.activeSide];
    expireAuras(this.state[this.activeSide === 'A' ? 'B' : 'A']);   // konec tahu předchozího hráče: aury „0“ dosloužily
    const ticks = generateResources(next);
    if (ticks.length) {
      applyAuraTicks(ticks, next, this.state[this.activeSide === 'A' ? 'B' : 'A']);
      for (const a of ticks) this._log(`${this.name[this.activeSide]}: ${(CARD_MAP.get(AURA_SOURCE[a.kind]) || {}).name || a.kind}${a.kind === 'WEB' ? ' – v tomto tahu jen 1 karta' : ` (${cursePower(a, this.state[this.activeSide === 'A' ? 'B' : 'A']).amount})`}.`);
    }

    // quick_draw: hráč B (jde druhý) dostane 1 kartu navíc na začátku svého 1. tahu
    let extraDraw = auraExtraDraw(ticks);   // Hvězdná observatoř
    if (this.abilities[this.activeSide].includes('quick_draw') && !this.quickDrawApplied[this.activeSide]) {
      this.quickDrawApplied[this.activeSide] = true;
      extraDraw = 1;
    }
    const deckBeforeDraw  = next.deck.length;
    const { burned, traps } = drawCards(next, TURN_HAND_DRAW + extraDraw, next.maxHandSize || 7);
    if (traps.length > 0 || burned.length > 0) {
      console.log(`[DRAW] game=${this.gameId} side=${this.activeSide} deckBefore=${deckBeforeDraw} deckAfter=${next.deck.length} traps=${traps.length} burned=${burned.length}`);
    }
    transformShapeShifters(next.hand, ALL_CARDS);

    const oppSideForOverdraw = this.activeSide === 'A' ? 'B' : 'A';
    for (const bc of burned) {
      this._send(this.activeSide, { type: 'CARD_LOST', cardId: bc.id, baseId: bc.baseId || bc.id, ...cardFace(bc),
        action: 'BURNED', isGenerated: bc.isGenerated || false, ownCard: true, fromOverdraw: true });
      this._send(oppSideForOverdraw, { type: 'CARD_LOST', cardId: bc.id, baseId: bc.baseId || bc.id, ...cardFace(bc),
        action: 'BURNED', isGenerated: bc.isGenerated || false, causedBySelf: true, fromOverdraw: true });
      this._log(`${this.name[this.activeSide]} přetáhl – ${bc.name} shořela.`);
    }
    // Pasty: injektuj placeholder C38, reportuj klientovi (oběma stranám), zkontroluj výhru
    const oppSideForTrap = this.activeSide === 'A' ? 'B' : 'A';
    for (const trap of traps) {
      // Samotná "Bomba" (C37) se jako událost NEHLÁSÍ – je to jen placeholder
      // v balíčku, aby šla cíleně odstranit (Likvidace). Klient by jinak ukázal
      // dvě spálené karty za jedno líznutí. Viditelná je jen exploze (C38).
      this._log(`${this.name[this.activeSide]} lízl past – ${trap.name} vybuchla.`);
      // Injektuj C38 placeholder a pošli CARD_LOST oběma stranám jako samostatný event
      // (NEstavíme lastPlayedCard – GAME_STATE musí přijít s null, aby nepřepsal
      //  sekvenční bomb display zpracovávaný s delay na klientu)
      const c38Tmpl = CARD_MAP.get('C38');
      if (c38Tmpl) {
        const c38Inst = { ...makeInstance(c38Tmpl), isGenerated: true };
        next.discardPile.push(c38Inst);
        this._send(this.activeSide, { type: 'CARD_LOST', cardId: c38Inst.id, baseId: c38Inst.baseId || c38Inst.id,
          action: 'BURNED', isGenerated: true, ownCard: true });
        this._send(oppSideForTrap, { type: 'CARD_LOST', cardId: c38Inst.id, baseId: c38Inst.baseId || c38Inst.id,
          action: 'BURNED', isGenerated: true });
      }
    }
    // Anuluj lastPlayedCard → GAME_STATE přijde s null → klient nenahradí ghost/bomb
    // display stálou "PLAYED" kartou z minulého tahu. Platí i pro obyčejné přetažení
    // (burned) bez pasti – dřív se resetovalo jen pro pasti, takže běžný overdraw na
    // začátku kola zůstal zamaskovaný předchozí zahranou kartou (lastPlayedCard se
    // nuluje jen v _handleEndTurn/_handleSkipTurn, ne při automatickém _advanceTurn()
    // po nekombo kartě – tzn. mohl přežít až sem).
    // Kartu, která tenhle tah PRÁVĚ ukončila, nechat žít (keepLastPlayed) –
    // jinak ji hráč, který ji zahrál, nikdy neuvidí ani v logu, kdykoli si
    // soupeř na začátku svého tahu lízne past nebo přetáhne. Klient si pořadí
    // zobrazení pohlídá sám: zahraná karta hned, ztráta až po ní.
    if ((traps.length > 0 || burned.length > 0) && !keepLastPlayed) {
      this.lastPlayedCard   = null;
      this.lastPlayedAction = null;
    }
    if (traps.length > 0) {
      const winner = checkWin(this.state.A, this.state.B, this.winTarget.A, this.winTarget.B);
      if (winner !== null) { this._endGame(winner); return; }
    }

    this._logFirst(`Tah ${this.turnNumber}: ${this.name[this.activeSide]}`);

    // Limit kol: po odehrání posledního kola rozhoduje výška hradu
    if (this.turnNumber > ROUND_LIMIT) {
      this._log(`Dosažen limit ${ROUND_LIMIT} kol – hra rozhodnuta výší hradu.`);
      this._endGame(resolveByHp(this.state.A, this.state.B));
      return;
    }

    // Win check (shouldn't happen mid-turn but be safe)
    const winner = checkWin(this.state.A, this.state.B, this.winTarget.A, this.winTarget.B);
    if (winner !== null) {
      this._endGame(winner);
      return;
    }

    this._startTurnTimerWhenReady();  // nejdřív nastav stav časovače, pak pošli stav
    this._sendStateBoth();
  }

  // ── Game over ──────────────────────────────────────────────────────────────

  _endGame(winner) {
    this.undelivered = { A: [], B: [] };
    this.finalMsgs   = { A: [], B: [] };   // konec hry pro oba, dokud ho appka nepotvrdí (server.js: pendingResults)
    this.phase   = 'ended';
    this._winner = winner;  // uložíme pro případ resendStateTo po reconnectu
    this._clearTurnTimer();
    this._clearReadyTimer();
    this._clearMulliganTimers();
    if (this._decisionTimer) { clearTimeout(this._decisionTimer); this._decisionTimer = null; }
    this.pendingDecision = null;

    let winnerName = null;
    if (winner === 'A') winnerName = this.name.A;
    else if (winner === 'B') winnerName = this.name.B;

    // ── Rating update ────────────────────────────────────────────────────────
    // Přátelský zápas (výzva) rating nemění
    const ratingResult = this.friendly ? null : ratingSystem.recordResult(
      this.deviceId.A, this.name.A,
      this.deviceId.B, this.name.B,
      winner,
      this.mode,
      this.gameId
    );
    // ratingResult = { deltaA, deltaB, newRatingA, newRatingB } | null

    // Čekající stavy z combo řetězce odešli hned teď – jinak by mohly dorazit až po
    // GAME_OVER a přepsat finální stav (s odhalenou rukou) starším.
    this._flushRevealQueue('A');
    this._flushRevealQueue('B');

    // Finální stav – odhal soupeřovu ruku pro review mód
    this._send('A', this._buildStateFor('A', true));
    this._send('B', this._buildStateFor('B', true));

    const base = {
      type:      'GAME_OVER',
      gameId:    this.gameId,  // odměnu za hru appka připíše jen jednou, i když výsledek přijde znovu
      winner,                // 'A' | 'B' | 'DRAW'
      winnerName,
      mode:      this.mode,
      reason:    this.endReason,
      friendly:  this.friendly || undefined,
    };

    // Přidej rating info pokud existuje (deviceId byl k dispozici)
    this._send('A', {
      ...base,
      youWin:       winner === 'A',
      ratingChange: ratingResult ? ratingResult.deltaA       : null,
      newRating:    ratingResult ? ratingResult.newRatingA   : null,
      ...this._statsAfter('A'),
    });
    this._send('B', {
      ...base,
      youWin:       winner === 'B',
      ratingChange: ratingResult ? ratingResult.deltaB       : null,
      newRating:    ratingResult ? ratingResult.newRatingB   : null,
      ...this._statsAfter('B'),
    });

    this._log(`Konec hry. Vítěz: ${winnerName || 'REMÍZA'}`);
    console.log(`[Game ${this.gameId}] ended – winner: ${winner}`);

    this._logger.logEnd(winner, compactState(this.state.A, this.state.B));
    this._logger.close();

    // Uvolni hráče – aby mohli znovu vstoupit do fronty
    if (this.onEnd) this.onEnd(this.gameId);
  }

  // ── Helpers ────────────────────────────────────────────────────────────────

  /**
   * Skóre obou hráčů v tomto módu už se započtenou hrou – okno statistik po zápase.
   * Absolutní hodnoty, takže opakované poslání (reconnect) nic nezapočte dvakrát.
   */
  _statsAfter(side) {
    const pack = (deviceId) => {
      const m = deviceId ? ratingSystem.getStats(deviceId)?.modes?.[this.mode] : null;
      return m ? { rating: m.rating, wins: m.wins || 0, losses: m.losses || 0, draws: m.draws || 0, games: m.games || 0 } : null;
    };
    return { myStats: pack(this.deviceId[side]), opponentStats: pack(this.deviceId[side === 'A' ? 'B' : 'A']) };
  }

  /** Serialize a player's hand for transmission (full card data for owner). */
  _serializeHand(side) {
    return this.state[side].hand.map(c => ({
      id:          c.id,
      // baseId = co se má VYKRESLIT (art/popis/efekty): pro Shapeshifter/Mirror/Klon
      // je to displayBaseId (transformovaná/kopírovaná karta), jinak skutečné baseId.
      baseId:       c.displayBaseId || c.baseId,
      // realBaseId = skutečná identita karty (C34/C41/C42) – klient z ní bere jméno
      // (Zrcadlo/Klon zůstávají pojmenované, Shapeshifter dostane jméno transformace).
      realBaseId:   c.baseId,
      morphKind:         c.morphKind || null,   // 'shape' | 'mirror' | 'clone' | null
      // Klon: efektivní cena originální karty (se slevou), klient přidá +1
      cloneSourceCost:   c.morphKind === 'clone' && c._cloneSourceEffectiveCost != null
                           ? c._cloneSourceEffectiveCost : undefined,
      name:         c.name,
      cost:         c.cost,
      costType:     c.costType,
      rarity:       c.rarity,
      isGenerated:  c.isGenerated  || false,
      costModifier: c.costModifier || 0,
      isCombo:      !!c.isCombo           // pro zástupnou kartu u klienta, který kartu nezná
    }));
  }

  /**
   * Doplní displayBaseId + morphKind na Mirror/Klon karty v ruce hráče [side]
   * podle naposledy zahrané karty (Mirror = soupeřova, Klon = vlastní).
   * Volá se v _buildStateFor před serializací ruky.
   */
  _stampMorphCards(side) {
    const self = this.state[side];
    const opp  = this.state[side === 'A' ? 'B' : 'A'];
    for (const c of self.hand) {
      if (!c.effects) continue;
      if (c.effects.some(fx => fx.type === 'Mirror')) {
        const src = opp.lastPlayedCard;
        c.displayBaseId = src ? (src.displayBaseId || src.baseId) : null;
        c.morphKind = 'mirror';
      } else if (c.effects.some(fx => fx.type === 'Clone')) {
        const src = self.lastPlayedCard;
        c.displayBaseId = src ? (src.displayBaseId || src.baseId) : null;
        c.morphKind = 'clone';
        // Efektivní cena původní karty (zohledňuje slevy) – klient přidá +1
        c._cloneSourceEffectiveCost = src
          ? Math.min(99, Math.max(0, (src.cost || 0) + (src.costModifier || 0)))
          : null;
      }
    }
  }

  /**
   * Build the state payload to send to one player.
   * @param {boolean} revealOppHand – true = odhal soupeřovu ruku (posílá se jen při konci hry)
   */
  /** Poslední zahraná karta; karty, které si hrající vzal do ruky (got), vidí jen on. */
  _lastPlayedFor(side) {
    if (!this.lastPlayedCard || !this.lastPlayedCard.got || this.lastPlayedBySide === side) return this.lastPlayedCard;
    const { got, ...open } = this.lastPlayedCard;
    return open;
  }

  _buildStateFor(side, revealOppHand = false) {
    const mySide  = side;
    const oppSide = side === 'A' ? 'B' : 'A';
    const my  = this.state[mySide];
    const opp = this.state[oppSide];

    // Doplň display data na Mirror/Klon karty v ruce (a soupeřově ruce při reveal)
    this._stampMorphCards(mySide);
    if (revealOppHand) this._stampMorphCards(oppSide);

    const oppStatePayload = {
      castleHP:        opp.castleHP,
      wallHP:          opp.wallHP,
      maxWall:         opp.maxWall || 40,
      resources:       { ...opp.resources },
      mines:           { ...opp.mines },
      mineBlockedTurns: mineBlockedTurns(opp),
      handSize:        opp.hand.length,
      deckSize:        opp.deck.length,
      discardSize:     opp.discardPile.length,
      maxHandSize:     opp.maxHandSize || 7,
      lastPlayedIdx:   this.lastPlayedBySide === oppSide ? this.lastPlayedCardIdx : null,
      castleSkin:      this.castleSkin[oppSide],
      wallSkin:        this.wallSkin[oppSide],
      bannerSkin:      (this.bannerSkin || {})[oppSide] || null,   // prapor soupeře (nastavuje server.js)
      auras:           (opp.auras || []).map(a => ({ ...a })),
      auraTickSeq:     opp.auraTickSeq || 0,
      lastAuraTick:    opp.lastAuraTick || [],
      cardAttackBoost: { ...(opp.cardAttackBoost || {}) },
      fatigueOn:       !!opp.fatigueOn,
      fatigue:         opp.fatigue || 0
    };

    // Při konci hry přidej skutečné karty soupeře – klient je zobrazí v review módu
    if (revealOppHand) {
      oppStatePayload.hand = this._serializeHand(oppSide);
    }

    return {
      type: 'GAME_STATE',
      gameId:     this.gameId,   // klient potřebuje gameId pro GAME_ACTION po restartu appky
      mySide:     side,          // klient potřebuje vědět, která strana je jeho
      background: this.background, // stejné pro oba hráče – vybráno serverem při matchmakingu
      handFocus:  true,          // server umí HAND_FOCUS
      emotes:     true,          // server umí EMOTE
      activeSide: this.activeSide,
      isMyTurn:   this.activeSide === side,
      turnEnding: !!this._turnEnding,   // tah právě skončil zahranou kartou, začátek dalšího přijde vzápětí
      passEndsGame: this._passEndsGame(side),   // popisek tlačítka: „Ukončení hry“ místo „Ukončit tah“
      turnNumber: this.turnNumber,
      myState: {
        castleHP:        my.castleHP,
        wallHP:          my.wallHP,
        maxWall:         my.maxWall || 40,
        resources:       { ...my.resources },
        mines:           { ...my.mines },
        mineBlockedTurns: mineBlockedTurns(my),
        pendingResources: (my.pendingResources || []).map(p => ({ ...p })),
        hand:            this._serializeHand(mySide),
        deckSize:        my.deck.length,
        uniqueDeck:      isUniqueDeck(my),   // záře karty Poslední svého rodu
        discardSize:     my.discardPile.length,
        maxHandSize:     my.maxHandSize || 7,
        discardUsed:     this.discardUsedThisTurn[mySide],
        auras:           (my.auras || []).map(a => ({ ...a })),
        auraTickSeq:     my.auraTickSeq || 0,
        lastAuraTick:    my.lastAuraTick || [],
        // Momentum: náhled poškození v popisu karty (útočné karty v tomto tahu, bonus/malus poškození)
        attackCardsThisTurn: my.attackCardsThisTurn || 0,
        damageBonus:     (my.attackBonusTurn || 0) - (my.damageMalusTurn || 0),
        cardAttackBoost: { ...(my.cardAttackBoost || {}) },
        fatigueOn:       !!my.fatigueOn,
        fatigue:         my.fatigue || 0
      },
      oppState:     oppStatePayload,
      myWinTarget:  this.winTarget[mySide],
      oppWinTarget: this.winTarget[oppSide],
      log:              [...this.lastLog, ...this.privateLog[side]],
      lastPlayedCard:   this._lastPlayedFor(side),
      lastPlayedAction: this.lastPlayedAction,
      lastPlayedByMe:   this.lastPlayedBySide === side,

      // ── Timer (relativní – eliminuje desynchronizaci hodin mezi zařízeními) ──
      // turnRemainingMs  = zbývající ms ve fázi tahu (0 pokud jsme ve fázi timebanku)
      // timebankMeMs     = zbývající ms v mém timebanku  (klesá jen ve fázi timebanku)
      // timebankOppMs    = zbývající ms v timebankuoponenta (statické, dokud není jeho tah)
      ...this._buildTimerFor(side)
    };
  }

  /**
   * Vrátí časové údaje relativní k okamžiku odeslání zprávy.
   * Klient si uloží čas přijetí a odpočítává od toho – bez závislosti
   * na synchronizaci hodin mezi zařízeními.
   *
   * turnRemainingMs  – zbývající ms ve fázi tahu (0 pokud jsme ve fázi timebanku)
   * timebankMeMs     – zbývající ms v mém timebanku
   * timebankOppMs    – zbývající ms v timebankuoponenta
   */
  _buildTimerFor(side) {
    const now      = Date.now();
    const actSide  = this.activeSide;
    const oppSide  = actSide === 'A' ? 'B' : 'A';

    let turnRemainingMs;
    let activeBankMs;

    if (this.turnPaused) {
      // Nový tah čeká na TURN_READY – odpočet stojí na plném čase
      turnRemainingMs = TURN_SECONDS * 1000;
      activeBankMs    = this.timebank[actSide] * 1000;
    } else if (this.timebankStartedAt !== null) {
      // Jsme ve fázi timebanku aktivního hráče
      turnRemainingMs = 0;
      activeBankMs    = Math.max(0, this.timebank[actSide] * 1000 - (now - this.timebankStartedAt));
    } else {
      // Jsme ve fázi tahu
      turnRemainingMs = Math.max(0, TURN_SECONDS * 1000 - (now - this.turnStartedAt));
      activeBankMs    = this.timebank[actSide] * 1000;
    }

    const oppBankMs = this.timebank[oppSide] * 1000;

    // Přeložit do perspektivy "side" (Me = já, Opp = soupeř)
    const isActivePlayer = side === actSide;
    return {
      turnRemainingMs,
      turnPaused:    this.turnPaused,
      timebankMeMs:  isActivePlayer ? activeBankMs : oppBankMs,
      timebankOppMs: isActivePlayer ? oppBankMs    : activeBankMs
    };
  }

  _sendStateBoth() {
    // Tahle zpráva je autoritativní a jde OBĚMA stranám HNED – vyprázdni proto
    // rozdělané "paced" fronty (viz _sendStateBothPaced), jinak by mohla dorazit
    // zastaralá zpožděná zpráva AŽ PO téhle (typicky: konec tahu hned po poslední
    // combo kartě) a klientovi na chvíli přehrát stav v nesprávném pořadí.
    // Vyprázdnit ≠ zahodit: čekající zprávy odejdou hned a v pořadí před touhle.
    this._flushRevealQueue('A');
    this._flushRevealQueue('B');
    const stateA = this._buildStateFor('A');
    const stateB = this._buildStateFor('B');
    console.log(`[DECK] game=${this.gameId} turn=${this.turnNumber} A.deck=${stateA.myState.deckSize} B.deck=${stateB.myState.deckSize} active=${this.activeSide}`);
    this._send('A', stateA);
    this._send('B', stateB);
    this.lastLog = [];
    this.privateLog = { A: [], B: [] };
    // lastPlayedCard se NEresetuje – zůstane viditelný, dokud ho nenahradí nová karta
  }

  /**
   * Vyprázdní čekající frontu paced-reveal zpráv pro [side] – ale NEZAHODÍ ji:
   * všechny čekající GAME_STATE odejdou HNED a v pořadí, teprve pak smí
   * odejít autoritativní zpráva volajícího. Pořadí tím zůstane správné
   * (kvůli tomu tu fronta původně byla mazána), ale nic se neztratí.
   *
   * Zahazování mělo ošklivý důsledek: soupeř zahrál kartu a hned ukončil tah,
   * čímž _sendStateBoth() smazal jeho ještě nedoručený reveal. Když navíc
   * druhý hráč vzápětí lízl past, _advanceTurn() vynuloval lastPlayedCard –
   * a zahraná karta se pak neobjevila NIKDE, ani v logu.
   */
  _flushRevealQueue(side) {
    const pending = this._revealQueue[side];
    this._revealQueue[side] = [];
    if (this._revealTimer[side]) {
      clearTimeout(this._revealTimer[side]);
      this._revealTimer[side] = null;
    }
    for (const payload of pending) this._sendNow(side, payload);
  }

  /**
   * Jako _sendStateBoth(), ale pro combo řetězec: hraje AKTIVNÍ hráč, takže JEHO
   * GAME_STATE jde vždy okamžitě (žádné umělé zpoždění vlastního hraní). SOUPEŘOVA
   * kopie ale prochází frontou s min. odstupem REVEAL_MIN_INTERVAL_MS – bez toho
   * šlo zahrát 2+ combo karty tak rychle po sobě, že soupeřův klient dostal druhé
   * GAME_STATE dřív, než stihl vykreslit/zaregistrovat to první, a zahrání si nevšiml.
   * Fronta (ne throttle/coalesce): každá jednotlivá karta se soupeři DORUČÍ, jen
   * s odstupem – nezahodí se ani se nesloučí do jedné "poslední" zprávy.
   */
  _sendStateBothPaced(actingSide) {
    const oppSide = actingSide === 'A' ? 'B' : 'A';
    this._send(actingSide, this._buildStateFor(actingSide));
    this._queueRevealFor(oppSide, this._buildStateFor(oppSide));
    this.lastLog = [];
    this.privateLog = { A: [], B: [] };
  }

  /** Zařadí GAME_STATE payload pro [side] do fronty a spustí/pokračuje její vyprazdňování. */
  _queueRevealFor(side, payload) {
    this._revealQueue[side].push(payload);
    this._pumpRevealQueue(side);
  }

  /**
   * Pošle další frontu čekající zprávu pro [side], pokud zrovna neběží odstup od
   * poslední. Po odeslání nastaví timer na REVEAL_MIN_INTERVAL_MS, po jehož
   * uplynutí se zavolá znovu – takže fronta se vyprazdňuje přesně tímhle tempem.
   */
  _pumpRevealQueue(side) {
    if (this._revealTimer[side]) return;               // odstup po předchozí zprávě ještě běží
    let payload = this._revealQueue[side].shift();
    // Ztráta patří ke stavu hned za ní – odejde bez odstupu
    while (payload && payload.type === 'CARD_LOST') { this._sendNow(side, payload); payload = this._revealQueue[side].shift(); }
    if (!payload) return;                               // fronta prázdná
    // Zpráva ve frontě čekala → čas v ní je starý; u téhož tahu ho obnov
    if (payload.activeSide === this.activeSide && !this.pendingDecision) Object.assign(payload, this._buildTimerFor(side));
    this._send(side, payload);
    this._revealTimer[side] = setTimeout(() => {
      this._revealTimer[side] = null;
      this._pumpRevealQueue(side);
    }, REVEAL_MIN_INTERVAL_MS);
  }

  _log(msg) {
    this.lastLog.push(msg);
  }

  // Prepends msg so it always appears at the bottom in the client's reversed (newest-first) display
  _logFirst(msg) {
    this.lastLog.unshift(msg);
  }

  // Přidá zprávu pouze do logu daného hráče – soupeř ji nevidí
  _logFor(side, msg) {
    this.privateLog[side].push(msg);
  }

  _send(side, obj) {
    // Ztracená karta nesmí předběhnout dřívější zahrání, která ještě čekají ve frontě
    if (obj.type === 'CARD_LOST' && this._revealQueue[side].length) { this._revealQueue[side].push(obj); return; }
    this._sendNow(side, obj);
  }

  _sendNow(side, obj) {
    const ws = this.ws[side];
    if (this.phase === 'ended') this.finalMsgs[side].push(obj);
    if (ws && ws.readyState === 1 /* OPEN */) {
      ws.send(JSON.stringify(obj));
    } else if (this.phase === 'ended') {
      // Hráč je zrovna odpojený → konec hry dostane po návratu (server.js: pendingResults)
      this.undelivered[side].push(obj);
    }
  }

  _sendError(side, msg) {
    this._send(side, { type: 'GAME_ERROR', msg });
  }
}

module.exports = { GameSession };

};
DEF["known"]=(module,exports,require)=>{// Super náhodný: oba hráči mají stejně složený balíček, ale neznají ho. AI ví jen to, co viděla:
// karty vrácené při mulliganu, svoje líznuté a ty, které ukázal soupeř.
const G=require('../../server/game/cards.js');
const bid=c=>c.baseId||String(c.id).split('_')[0];
const count=(...lists)=>{const m=new Map();for(const l of lists)for(const c of l||[])if(!c.isGenerated){const b=bid(c);m.set(b,(m.get(b)||0)+1)}return m};
const op=s=>s==='A'?'B':'A';
/** Karty, o kterých hráč ví, že mu ještě zbývají v balíčku (id s opakováním). */
function knownDeck(g,side){const me=g.state[side],mine=count(me.hand,me.discardPile),opp=count(g.state[op(side)].discardPile),ret=count(g.returned&&g.returned[side]);
 const out=[];for(const id of new Set([...opp.keys(),...ret.keys()])){const n=Math.max(opp.get(id)||0,ret.get(id)||0)-(mine.get(id)||0);for(let i=0;i<n;i++)out.push(id)}return out.slice(0,me.deck.length)}
/** Karty, které podle mých líznutých musí mít soupeř v ruce nebo v balíčku. */
function knownOpp(g,side){const mine=count(g.state[side].hand,g.state[side].discardPile,g.returned&&g.returned[side]),opp=count(g.state[op(side)].discardPile);
 const out=[];for(const[id,k]of mine)for(let i=k-(opp.get(id)||0);i>0;i--)out.push(id);return out}
/** Karty, ze kterých se právě vybírá (Rozhodnutí): odhad je nesmí smazat, jinak by volba nic neudělala. */
const nabidka=g=>new Set(g.pendingDecision&&g.pendingDecision.options?g.pendingDecision.options.map(c=>c.id):[]);
const cache=[];   // sestavení balíčku je pomalé, vzorky se opakují
/** Nahradí skutečný balíček odhadem, aby hledání nevědělo víc než hráč. */
function hide(g,side){if(g.mode!=='super_random')return;const p=g.state[side],vyber=nabidka(g),znam=p.deck.filter(c=>c.isGenerated||vyber.has(c.id)),n=p.deck.length-znam.length,k=knownDeck(g,side).map(id=>G.makeInstance(G.CARD_MAP.get(id)));
 if(cache.length<60)cache.push(G.superBalancedDeck());let f=cache[Math.random()*cache.length|0].slice(k.length).map(c=>({...c}));while(f.length<n)f=f.concat(cache[Math.random()*cache.length|0].map(c=>({...c,id:c.id+'x'})));p.deck=[...k,...f].slice(0,n).concat(znam);G.shuffle(p.deck)}
module.exports={knownDeck,knownOpp,hide,bid,nabidka};

};
DEF["sim"]=(module,exports,require)=>{// Hraní her nad serverovým enginem (server/game) bez sítě a časovačů. Používá gen.js a arena.js.
const path=require('path'),Module=require('module');const GAME=path.join(__dirname,'..','..','server','game');
const realLog=console.log.bind(console); console.log=()=>{}; console.warn=()=>{};
global.setTimeout=()=>0; global.clearTimeout=()=>{};
// záznam her na disk se v simulaci vypíná
const load0=Module._load;const quiet=new Proxy(function(){},{get:(t,k)=>k==='prototype'?{}:()=>{},construct:()=>new Proxy({},{get:()=>()=>{}})});
Module._load=function(r,p,m){if(r==='./GameLogger')return{GameLogger:quiet,compactState:()=>null};return load0(r,p,m)};
// Druhá fáze bossů v kampani (PlayerState.rise): místo pádu hradu boss vstane. Musí být před načtením GameSession.
const ENG=require(GAME+'/engine.js'),win0=ENG.checkWin;
ENG.checkWin=(a,b,ta,tb)=>{for(const p of[a,b])if(p.nextPhase&&p.castleHP<=0){const f=p.nextPhase;p.nextPhase=null;p.castleHP=f.castle;p.wallHP=Math.min(p.maxWall,Math.max(p.wallHP,f.wall||0));p.mines={...p.mines};for(const t in f.mines||{})p.mines[t]=(p.mines[t]||0)+f.mines[t];p.auras=p.auras.filter(x=>!ENG.CURSE_AURAS.has(x.kind))}return win0(a,b,ta,tb)};
const G=require(GAME+'/GameSession.js');const GameSession=G.GameSession||G;
const E=require(GAME+'/engine.js'),C=require(GAME+'/cards.js');const {generateResources}=E,{shuffle}=C;const {hide}=require('./known.js');
class Sim extends GameSession{
 _send(){} _sendNow(){} _sendError(s,m){this.err=m} _sendStateBoth(){} _sendStateBothPaced(){} _startTurnTimerWhenReady(){} _resumeTurnTimer(){} _startTurnTimer(){} _clearTurnTimer(){}
 _log(){} _logFirst(){} _logFor(){} _flushRevealQueue(){}
 _endGame(w){this.phase='ended';this.winner=w;this.pendingDecision=null}
 _advanceTurn(k){ if(this.probe){this.over=true;return} if(this.onTurnEnd)this.onTurnEnd(this,this.activeSide); super._advanceTurn(k)}
}
const O=s=>s==='A'?'B':'A';
// Karty v balíčku se mění až po líznutí, takže stačí okopírovat vršek; zbytek se sdílí.
const top=d=>{const r=d.slice();for(let i=Math.min(8,r.length);i--;)r[i]={...r[i]};return r};
const cs=s=>({...s,cardAttackBoost:s.cardAttackBoost&&{...s.cardAttackBoost},resources:{...s.resources},mines:{...s.mines},hand:s.hand.map(c=>({...c})),deck:top(s.deck),discardPile:s.discardPile.slice(),
 auras:s.auras.map(a=>({...a})),drawCardOnPlay:(s.drawCardOnPlay||[]).slice(),gainResourcePerCardPlayed:(s.gainResourcePerCardPlayed||[]).slice(),gainCastlePerCardPlayed:(s.gainCastlePerCardPlayed||[]).slice(),pendingResources:(s.pendingResources||[]).map(x=>({...x}))});
function clone(g){const c=Object.create(Sim.prototype);Object.assign(c,g);c.state={A:cs(g.state.A),B:cs(g.state.B)};
 for(const k of ['skippedEmptyDeck','actedThisTurn','discardUsedThisTurn','timebank','quickDrawApplied'])c[k]={...g[k]};
 if(g.pendingDecision)c.pendingDecision={...g.pendingDecision};c.probe=true;return c}
function moves(g,side){
 const p=g.state[side],r=[];
 if(g.pendingDecision){const d=g.pendingDecision;const o=d.options&&d.options.length?d.options.map(c=>c.id):(d.resourceOptions||(d.effect.options||[]).map(x=>typeof x==='string'?{resType:x}:x)||[]).map(x=>x.resType);
  return o.length?o.map(i=>['R',i]):[['R',null]]}
 const seen=new Set();
 for(const c of p.hand){const k=(c.baseId||c.id)+'|'+(c.costModifier||0);if(seen.has(k))continue;seen.add(k);
  const cost=c.isXCost?0:Math.max(0,(c.cost||0)+(c.costModifier||0));
  const clon=(c.effects||[]).some(f=>f.type==='Clone');
  if(clon||(p.resources[c.costType]||0)>=cost)r.push(['P',c.id]);
  if(!g.discardUsedThisTurn[side]&&((c.discardEffects&&c.discardEffects.length)||p.hand.length>=7))r.push(['D',c.id]);}
 return r}
function act(g,side,m){g.err=null;
 if(m[0]==='P')g._handlePlayCard(side,{cardId:m[1]});
 else if(m[0]==='D')g._handleDiscardCard(side,{cardId:m[1]});
 else if(m[0]==='R')g._handleDecisionResponse(side,{chosenId:m[1]});
 else if(m[0]==='E'){   // prázdné balíčky: předání tahu může hru ukončit, plánování to musí vidět taky
  const a=g.state.A.deck.length+g.state.B.deck.length;a===0&&!g.unava?g._handleSkipTurn(side):g._handleEndTurn(side)}
 return !g.err}
const AV={BLOOD_MOON:9,DRUMS:6,WARD:12};
function base(g,side){
 const me=g.state[side],op=g.state[O(side)];
 if(g.phase==='ended')return g.winner===side?10000:g.winner==='DRAW'?0:-10000;
 const T=g.winTarget;
 const ef=(p,t)=>{const c=Math.max(0,p.castleHP);return c+.55*p.wallHP-(c<25?(25-c)*.8:0)+Math.max(0,c-(t-25))*1.2};
 const rs=p=>Object.values(p.resources).reduce((a,x)=>a+Math.min(x,14)*.45,0);
 const mn=p=>{const h=.35*Math.min(12,p.deck.length);return Object.values(p.mines).reduce((a,x)=>a+x*h,0)};
 const au=(p,q)=>(p.auras||[]).reduce((a,x)=>a+(x.turnsLeft>0?Math.min(4,x.turnsLeft)*(AV[x.kind]?AV[x.kind]/2:(x.amount||2)*.8)*(CURSE.has(x.kind)?-1:1):0),0);
 return ef(me,T[side])-ef(op,T[O(side)])+rs(me)-rs(op)+mn(me)-mn(op)+2.6*(me.hand.length-op.hand.length)+au(me)-au(op)}
const CURSE=E.CURSE_AURAS;
/** Otisk rozehrané pozice pro vyřazení duplicit. Musí v něm být VŠE, čím se mohou lišit dva sledy karet, jinak se lepší možnost tiše zahodí. */
const ruka=h=>h.map(c=>(c.baseId||c.id)+(c.costModifier||0)).sort().join(),rady=o=>Object.values(o).join(),aury=l=>(l||[]).map(a=>a.kind+a.turnsLeft).sort().join();
const key=(g,s)=>{const p=g.state[s],q=g.state[O(s)],d=g.pendingDecision;return[p.castleHP,p.wallHP,q.castleHP,q.wallHP,rady(p.resources),rady(q.resources),rady(p.mines),rady(q.mines),ruka(p.hand),q.hand.length,p.deck.length,q.deck.length,p.discardPile.length,aury(p.auras),aury(q.auras),
 p.nextCardIsCombo?1:0,p.cloneNextPlayed||0,p.attackCardsThisTurn||0,(p.attackBonusTurn||0)-(p.damageMalusTurn||0),p.webbedTurn?1:0,(p.drawCardOnPlay||[]).length,(p.gainCastlePerCardPlayed||[]).length,(p.pendingResources||[]).length,g.discardUsedThisTurn[s]?1:0,d?(d.options||[]).map(c=>c.id)+'|'+d.effect.type+(d.convertFrom||''):''].join(';')};
// nejvetsi poskozeni, ktere jde pristi tah z ruky dat (bez liznuti)
function burst(g0,side,lim){
 const g=clone(g0);g.over=false;g.phase='playing';g.activeSide=side;const p=g.state[side],q=g.state[O(side)];
 p.attackCardsThisTurn=0;p.nextCardIsCombo=false;p.drawCardOnPlay=[];p.gainResourcePerCardPlayed=[];p.gainCastlePerCardPlayed=[];g.discardUsedThisTurn[side]=true;
 generateResources(p);p.deck=[];q.auras=[];q.castleHP=500;const h0=q.castleHP+q.wallHP;let best=0,n=0;const seen=new Set();
 (function f(x){best=Math.max(best,h0-x.state[O(side)].castleHP-x.state[O(side)].wallHP);if(x.over||x.phase==='ended'||x.pendingDecision)return;
  for(const m of moves(x,side)){if(m[0]!=='P'||n>=lim)continue;n++;const y=clone(x);if(!act(y,side,m))continue;const k=key(y,side);if(seen.has(k))continue;seen.add(k);f(y)}})(g);
 return best}
/** Zbytečné zahození: karta bez efektu při zahození letí pryč, i když by na konci tahu bylo v ruce místo (limit 7 včetně líznuté). Takový sled se nebere. */
const cfg={zb:2};const jeZahoz=(x,side,m)=>{if(m[0]!=='D')return false;const c=x.state[side].hand.find(c=>c.id===m[1]);return!(c&&c.discardEffects&&c.discardEffects.length)},zbytecne=(x,side)=>x.phase!=='ended'&&x.state[side].hand.length<=5;
/** Totéž pro kartu, která jen přidá suroviny (Rychlá magie): bez další karty v tomtéž tahu suroviny jen leží a dají se ukrást, příště poslouží stejně. Bit 1 = zbytečné zahození, bit 2 = suroviny bez využití. */
const jenSur=c=>c.isCombo&&(c.effects||[]).length>0&&c.effects.every(f=>f.type==='AddResource'&&f.amount>0)&&!(c.discardEffects||[]).length;
const znak=(z,x,side,m)=>{if(m[0]==='D')return jeZahoz(x,side,m)?z|1:z;if(m[0]!=='P'||cfg.zb<2)return z;const p=x.state[side],c=p.hand.find(c=>c.id===m[1]);return c&&jenSur(c)&&!(p.drawCardOnPlay||[]).length&&!(p.gainResourcePerCardPlayed||[]).length&&!(p.gainCastlePerCardPlayed||[]).length?z|2:z&~2};
function turnSearch(g,side,opt){if(opt.zb!==undefined)cfg.zb=opt.zb;const zb=cfg.zb;
 const tot=new Map();
 for(let d=0;d<opt.det;d++){
  const r=clone(g);r.over=false;hide(r,side);shuffle(r.state[side].deck);
  const leaves=[];let n=0;const seen=new Set();
  const V=opt.val||base;const leaf=(x,f,z)=>zb&&z&&zbytecne(x,side)||leaves.push([x.phase==='ended'?base(x,side):V(x,side),x,f]);
  (function dfs(x,first,z){
   if(x.over||x.phase==='ended'){leaf(x,first,z);return}
   if(!x.pendingDecision)leaf(x,first||['E'],z);
   let ms=moves(x,side).map(m=>{const y=clone(x);return act(y,side,m)?[m,y,(opt.order||base)(y,side)]:null}).filter(Boolean);
   n+=ms.length;ms.sort((a,b)=>b[2]-a[2]);
   for(const [m,y] of ms){const f=first||m,w=znak(z,x,side,m);
    if(y.over||y.phase==='ended'){leaf(y,f,w);continue}
    if(n>opt.nodes&&first){leaf(y,f,w);continue}
    const k=key(y,side);if(seen.has(k)&&first)continue;seen.add(k);dfs(y,f,w)}
  })(r,null,0);
  leaves.sort((a,b)=>b[0]-a[0]);
  const by=new Map();let c=0;const hp=x=>{const q=x.state[O(side)];return q.castleHP+q.wallHP};
  const cnt=new Map();
  for(const [v,x,f] of leaves){const k=f.join();const cc=cnt.get(k)||0;let val=v;
   if(opt.burst&&x.phase!=='ended'){if(cc>=3)continue;const b=burst(x,side,opt.burst);val+=.3*Math.min(b,hp(x))+(b>=hp(x)?25:0)}
   cnt.set(k,cc+1);if(!by.has(k)||by.get(k)[0]<val)by.set(k,[val,f]);}
  for(const [k,[v,f]] of by){const t=tot.get(k)||[0,0,f];t[0]+=v;t[1]++;tot.set(k,t)}
 }
 let b=null;for(const [,t] of tot){if(t[1]<opt.det&&tot.size>1&&t[1]*2<opt.det)continue;const v=t[0]/t[1];if(!b||v>b[0])b=[v,t[2]]}
 return b?b[1]:['E']}
function greedy(g,side){let b=[base(clone(g),side)-(.5),['E']];if(g.pendingDecision)b=[-1e9,null];
 for(const m of moves(g,side)){const y=clone(g);shuffle(y.state[side].deck);if(act(y,side,m)){const v=base(y,side);if(v>b[0])b=[v,m]}}
 return b[1]||['R',null]}

/** start: {castle, wall, target, unava} – jiné začátky (roguelike, zkoušky pravidel) */
function newGame(deckA,deckB,mode='normal',abA=[],abB=[],start=null,mull={}){
 const g=new Sim('x',null,'A',null,'B',mode==='super_random'?null:deckA,mode==='super_random'?null:deckB,null,mode,abA,abB);g.start();
 g.unava=!(start&&start.unava===false);g.state.A.fatigueOn=g.state.B.fatigueOn=g.unava;   // Únava platí všude; unava:false ji vypne
 g.returned={A:[],B:[]};if(start)for(const s of ['A','B']){const p=g.state[s];if(start.castle){const d=start.castle-(mode==='super_random'?30:50);p.castleHP+=d;p.startCastle+=d}if(start.wall!=null){p.wallHP+=start.wall-15;p.startWall+=start.wall-15}if(start.target)g.winTarget[s]+=start.target-(mode==='super_random'?70:100)}
 for(const s of ['A','B']){const r=mull[s]?mull[s](g,s):g.state[s].hand.filter(c=>(c.cost||0)>=5);g.returned[s]=r.slice();g.handleMulligan(s,r.map(c=>c.id))}
 return g}
/** Dohraje hru; pilot[strana](g,strana) vrací tah. */
function playOut(g,pilot){let n=0;while(g.phase!=='ended'&&n++<1500){const s=g.activeSide,m=pilot[s](g,s);
 if(!act(g,s,m)){if(g.pendingDecision)act(g,s,['R',null]);else act(g,s,['E'])}}
 return g.phase==='ended'?g.winner:'DRAW'}
module.exports={Sim,cfg,znak,zbytecne,key,clone,moves,act,base,burst,turnSearch,greedy,newGame,playOut,realLog,O,E,C};

};
DEF["decks"]=(module,exports,require)=>{// Balíčky pro učení a zkoušky: šablony z PresetDecks.kt, jejich směsi a úpravy.
const fs=require('fs'),path=require('path');const {C}=require('./sim.js');
const src=fs.readFileSync(path.join(__dirname,'../../app/src/main/java/com/example/termiti/PresetDecks.kt'),'utf8');
const mk=s=>s.trim().split(/[\s;]+/).flatMap(p=>{const[a,n]=p.split(':');return Array(+n||1).fill(a)});
const PRESET={};
for(const m of src.matchAll(/^\s*"([^"]+)" to mapOf\(([\s\S]*?)^\s*\)/gm))PRESET[m[1]]=mk([...m[2].matchAll(/^\s*"(\w+)" to (\d+)/gm)].map(x=>x[1]+':'+x[2]).join(' '));
PRESET.Miracle=mk('D08:2 104:2 115:2 D05:2 132:1 046:1 C25:2 048:2 128:1 C48:2 C49:2 027:2 001:3 C43:2 167:2 123:2');
const names=Object.keys(PRESET),pick=a=>a[Math.random()*a.length|0];
const pool=C.ALL_CARDS.filter(c=>!c.isPlaceholder&&!C.isPileJunk(c)&&!C.validateDeckIds(Array(30).fill(c.id))?.includes?.('unknown')).map(c=>c.id);
const max=id=>{const c=C.CARD_MAP.get(id);return c.maxCopies||C.MAX_COPIES[c.rarity]||2};
/** Náhodný balíček: 45 % šablona, 35 % upravená šablona, 20 % směs dvou. */
function randomDeck(){if(Math.random()<.1)return rodDeck();const r=Math.random();let d=PRESET[pick(names)].slice();if(r<.45)return d;
 const other=r<.8?pool:PRESET[pick(names)];const k=r<.8?2+(Math.random()*13|0):15;
 for(let i=0;i<k;i++){for(let t=0;t<20;t++){const c=pick(other);if(d.filter(x=>x===c).length<max(c)){d[Math.random()*d.length|0]=c;break}}}
 return d}
/** Balíček pro Poslední svého rodu (200): každá karta jen jednou, většinou z několika šablon, občas odkudkoli. */
function rodDeck(){const z=new Set(['200']);const zdroj=Math.random()<.8?[1,2,3,4].flatMap(()=>PRESET[pick(names)]):pool;for(let t=0;t<600&&z.size<30;t++)z.add(pick(t<300?zdroj:pool));return C.shuffle([...z])}
/** Doučování: šablona ze seznamu, občas s pár změnami. */
function focusDeck(list){const d=PRESET[pick(list)].slice();if(Math.random()<.4)for(let i=0;i<3;i++){const c=pick(pool);if(d.filter(x=>x===c).length<max(c))d[Math.random()*d.length|0]=c}return d}
module.exports={rodDeck,focusDeck,PRESET,names,randomDeck,pool,mk};

};
DEF["deep"]=(module,exports,require)=>{// Plánování dopředu: nejlepší konce vlastního tahu se dohrají o pár tahů dál (soupeř, já, …) s náhodně
// doplněnými neznámými kartami a rozhoduje průměr. Soupeřova ruka a balíček se ODHADUJÍ z karet, které ukázal.
const S=require('./sim.js'),{PRESET,names,pool}=require('./decks.js');const {C,O,base,clone,moves,act,turnSearch,Sim}=S;const GS=Object.getPrototypeOf(Sim.prototype);
const {knownOpp,hide,nabidka}=require('./known.js');const sig=z=>1/(1+Math.exp(-z)),bid=c=>c.baseId||String(c.id).split('_')[0];
/** Konce tahu: pro každou první kartu nejlepší nalezený konec. */
function ends(g,side,val,nodes,keep){const r=clone(g);r.over=false;if(!keep){hide(r,side);C.shuffle(r.state[side].deck)}const by=new Map(),seen=new Set();let n=0;
 const key=x=>S.key(x,side);
 const zb=S.cfg.zb;const leaf=(x,f,z)=>{if(zb&&z&&S.zbytecne(x,side))return;const v=x.phase==='ended'?(x.winner===side?20:x.winner===O(side)?-20:0):val(x,side),k=f.join(),b=by.get(k);if(!b||b.v<v)by.set(k,{v,x,f})};
 (function dfs(x,first,z){if(x.over||x.phase==='ended')return leaf(x,first,z);if(!x.pendingDecision)leaf(x,first||['E'],z);
  const ms=moves(x,side).map(m=>{const y=clone(x);return act(y,side,m)?[m,y,base(y,side)]:null}).filter(Boolean).sort((a,b)=>b[2]-a[2]);n+=ms.length;
  for(const[m,y]of ms){const f=first||m,w=S.znak(z,x,side,m);if(y.over||y.phase==='ended'){leaf(y,f,w);continue}if(n>nodes&&first){if(!y.pendingDecision)leaf(y,f,w);continue}const k=key(y);if(first&&seen.has(k))continue;seen.add(k);dfs(y,f,w)}})(r,null,0);
 return by}
/** Doplní soupeři pravděpodobné karty podle toho, co už ukázal. */
function guess(g,side){const q=g.state[O(side)],shown=new Map();for(const c of q.discardPile)if(!c.isGenerated)shown.set(bid(c),(shown.get(bid(c))||0)+1);
 let deck;if(g.mode==='super_random')deck=C.shuffle(knownOpp(g,side));else{let best=[],bs=-1;for(const n of names){const d=PRESET[n];let s=0;for(const[id,k]of shown)s+=Math.min(k,d.filter(x=>x===id).length);s+=Math.random()*1.5;if(s>bs){bs=s;best=d}}deck=best.slice();
  for(const[id,k]of shown)for(let i=0;i<k;i++){const j=deck.indexOf(id);if(j>=0)deck.splice(j,1)}C.shuffle(deck)}
 const take=()=>{const id=deck&&deck.length&&Math.random()<.85?deck.pop():pool[Math.random()*pool.length|0];return C.makeInstance(C.CARD_MAP.get(id))};
 return Array.from({length:q.hand.length+q.deck.length+6},take)}
/** Jen pro měření stropu: 1 = vidí soupeřovu ruku i složení balíčku, 2 = zná jen, jaké karty soupeři zbývají (ne které má v ruce). */
function spy(g,side,how){const q=g.state[O(side)],d=C.shuffle(q.deck.filter(c=>!c.isGenerated)),x=Array.from({length:6},()=>C.makeInstance(C.CARD_MAP.get(pool[Math.random()*pool.length|0])));return how===1?[...q.hand,...d,...x]:[...C.shuffle([...q.hand,...d]),...x]}
/** Stejné neznámé karty pro všechny porovnávané možnosti: soupeři seznam z guess, mně pořadí balíčku podle [prio]. */
function deal(y,side,list,prio){const q=y.state[O(side)],h=q.hand.length,d=q.deck.length,cp=list.map(c=>({...c})),vyber=nabidka(y),vid=vyber.size?q.hand.filter(c=>vyber.has(c.id)):[],znam=q.deck.filter(c=>c.isGenerated||vyber.has(c.id));   // bomby, krysy, kostlivci: o nich se ví, odhad je nesmí smazat
 q.hand=[...vid,...cp.slice(0,h-vid.length)];q.deck=cp.slice(h,h+d-znam.length);if(znam.length){q.deck.push(...znam);C.shuffle(q.deck)}
 const pr=c=>{const k=c.id;let v=prio.get(k);if(v===undefined)prio.set(k,v=Math.random());return v};y.state[side].deck.sort((a,b)=>pr(a)-pr(b))}
function advance(x){const c=clone(x);const ended=c.over;c.probe=false;c.over=false;c.onTurnEnd=null;if(ended)GS._advanceTurn.call(c,true);else act(c,c.activeSide,['E']);return c}
/** Odehraje [plies] celých tahů: každý hráč zahraje nejlepší konec tahu, který rychlé hledání najde. */
function roll(c,plies,opt){if(opt.cestne)return rollCestne(c,plies,opt);for(let i=0;i<plies&&c.phase!=='ended';i++){let b=null;for(const e of ends(c,c.activeSide,opt.val,opt.nodes,true).values())if(!b||e.v>b.v)b=e;
  if(!b)break;if(b.x.phase==='ended')return b.x;if(i===plies-1)return b.x;c=advance(b.x)}return c}
/** Zbytek tahu po prvním kroku tak, jak se opravdu hraje: krok za krokem a bez znalosti, co se lízne.
 *  Konce z [ends] počítají s nejšťastnějším líznutím, takže líznutí a zahazování přeceňují. */
function dohraj(y,side,nodes,val){for(let n=0;n<40&&!y.over&&y.phase!=='ended'&&y.activeSide===side;n++){const m=turnSearch(y,side,{det:1,nodes,val});if(!act(y,side,m)&&!act(y,side,y.pendingDecision?['R',null]:['E']))break}}
/** Totéž krok za krokem: ani jeden hráč neví, co si lízne. Vrací stav po posledním tahu, activeSide = kdo ho hrál. */
function rollCestne(c,plies,opt){for(let i=0;i<plies&&c.phase!=='ended';i++){const x=clone(c);x.over=false;dohraj(x,x.activeSide,opt.nodes,opt.val);if(x.phase==='ended'||i===plies-1)return x;c=advance(x)}return c}
/** Šance hráče [side] z pozice na konci tahu: průměr z [n] dohrání o [plies] tahů. Neznámé je jen pořadí balíčků, soupeřova ruka je skutečná (jako vzorek je to správně), nikdo ji ale při hraní nevidí. */
function odhad(q,side,val,n,plies,nodes){let s=0;for(let i=0;i<n;i++){const y=clone(q);y.over=true;C.shuffle(y.state.A.deck);C.shuffle(y.state.B.deck);const z=rollCestne(advance(y),plies,{val,nodes});
  if(z.phase==='ended'){s+=z.winner===side?1:z.winner===O(side)?0:.5;continue}const p=sig(val(z,z.activeSide));s+=z.activeSide===side?p:1-p}return s/n}
/** opt: val (síť), k (kolik možností), sims (dohrání na možnost), plies (tahů dopředu, sudé číslo), nodes, beam (šířka paprsku pro dlouhá komba, viz beam.js), det (náhodných pořadí balíčku při hledání možností),
 *  poctive (uzlů na krok; zbytek vlastního tahu se v každém dohrání hraje znovu, viz dohraj) */
function deepSearch(g,side,opt){S.cfg.zb=opt.zb===undefined?2:opt.zb;const val=opt.val,DET=opt.det||2,T=new Map();
 for(let d=0;d<DET;d++)for(const[k,e]of opt.beam?require('./beam.js').beamEnds(g,side,val,opt.beam):ends(g,side,val,opt.nodes||120)){const t=T.get(k)||{f:e.f,v:0,xs:[]};t.v+=e.v;t.xs.push(e.x);T.set(k,t)}
 let c=[...T.values()].map(t=>({...t,v:t.v/t.xs.length})).sort((a,b)=>b.v-a.v);if(!c.length)return g.pendingDecision?['R',null]:['E'];
 if(c.length===1||c[0].v>=19)return c[0].f;c=c.filter(t=>t.v>c[0].v-(opt.margin||1.2)||t.f[0]==='E'&&opt.margin).slice(0,opt.k||5);if(c.length===1)return c[0].f;
 const worlds=Array.from({length:opt.sims},()=>{let muj=null;if(opt.poctive&&g.mode==='super_random'){const h=clone(g);hide(h,side);muj=h.state[side].deck}return[opt.podvod?spy(g,side,opt.podvod):guess(g,side),new Map(),muj]});const prior=opt.prior??2;const fast={det:1,nodes:opt.fast||25,val,cestne:opt.cestne};let best=null;
 if(opt.hra)return doKonce(g,side,c,worlds,opt,prior);
 for(const t of c){let s=0;for(let i=0;i<opt.sims;i++){
   if(opt.poctive){const y=clone(g);if(worlds[i][2])y.state[side].deck=worlds[i][2].map(c=>({...c}));deal(y,side,worlds[i][0],worlds[i][1]);if(!act(y,side,t.f)){s=-1e9;break}dohraj(y,side,opt.poctive,val);
    if(y.phase==='ended'){s+=y.winner===side?1:y.winner===O(side)?0:.5;continue}const z=roll(advance(y),opt.plies,fast);s+=z.phase==='ended'?(z.winner===side?1:z.winner===O(side)?0:.5):sig(val(z,side));continue}
   const x=t.xs[i%t.xs.length];if(x.phase==='ended'){s+=x.winner===side?1:0;continue}
   const y=clone(x);y.over=x.over;deal(y,side,worlds[i][0],worlds[i][1]);const z=roll(advance(y),opt.plies,fast);s+=z.phase==='ended'?(z.winner===side?1:z.winner===O(side)?0:.5):sig(val(z,side))}
  t.s=(s+prior*sig(t.v))/(opt.sims+prior);if(!best||t.s>best.s)best=t}
 if(opt.seen)opt.seen(side,g.turnNumber,best.s);return best.f}
/** Dohrání KAŽDÉ možnosti až do konce hry AI ze hry (hra.js) za obě strany: soupeř má jiný styl než síť a výsledek je skutečná výhra, ne názor sítě.
 *  hra=1: jen dohrání; prior = váha odhadu sítě v počtu dohrání. Polovina dohrání rozhodne o užším výběru, zbytek dostanou nejlepší dvě. */
function doKonce(g,side,c,worlds,opt,prior){const H=require('./hra.js').tah,P={A:H,B:H};for(const t of c){t.w=0;t.n=0}const jedno=(t,i)=>{const x=t.xs[i%t.xs.length];if(x.phase==='ended'){t.w+=x.winner===side?1:x.winner===O(side)?0:.5;t.n++;return}const y=clone(x);y.over=x.over;const w=worlds[i%worlds.length];deal(y,side,w[0],w[1]);const v=S.playOut(advance(y),P);t.w+=v===side?1:v===O(side)?0:.5;t.n++},sk=t=>(t.w+prior*sig(t.v))/(t.n+prior);
 const N=opt.sims,p=N>>1;for(const t of c)for(let i=0;i<p;i++)jedno(t,i);c.sort((a,b)=>sk(b)-sk(a));const uz=c.slice(0,2),dal=Math.round((N-p)*c.length/uz.length);for(const t of uz)for(let i=0;i<dal;i++)jedno(t,p+i);uz.sort((a,b)=>sk(b)-sk(a));if(opt.seen)opt.seen(side,g.turnNumber,sk(uz[0]));return uz[0].f}
/** Šance hráče [side] z pozice na konci tahu: [n] her dohraných až do konce AI ze hry (hra.js) za obě strany. Neznámé je jen pořadí balíčků. */
function odhadKonec(q,side,n){const H=require('./hra.js').tah,P={A:H,B:H};let s=0;for(let i=0;i<n;i++){const y=clone(q);y.over=true;C.shuffle(y.state.A.deck);C.shuffle(y.state.B.deck);const w=S.playOut(advance(y),P);s+=w===side?1:w===O(side)?0:.5}return s/n}
module.exports={deal,spy,odhadKonec,deepSearch,ends,guess,advance,roll,odhad};

};
DEF["hra"]=(module,exports,require)=>{// AI ze hry (offline soupeř) nad serverovým enginem: přepis AiEngine.aiChooseAction a AiDecisions.kt 1:1. Měřítko pro učenou AI.
// Při změně AiEngine.kt / AiDecisions.kt srovnat. Neřeší se jen „hráč pasoval“ (playerWaited) s prázdnými balíčky.
const S=require('./sim.js');const {E,C,O}=S;const T=Math.trunc,mx=Math.max,mn=Math.min,sum=(a,f)=>a.reduce((n,x)=>n+f(x),0),cl=(x,a,b)=>mn(b,mx(a,x));
const RT=['MAGIC','ATTACK','STONES','CHAOS'],CURSE=E.CURSE_AURAS,bid=c=>c.baseId||String(c.id).split('_')[0],eff=c=>mx(0,(c.cost||0)+(c.costModifier||0)),typ=c=>c._typ||E.deriveCardType(c.displayBaseId&&C.CARD_MAP.get(c.displayBaseId)||c),junk=c=>C.isPileJunk(c);
const BLOCK={SHELLING:['STONES'],TUNNELS:['ATTACK'],SABOTAGE:['MAGIC'],QUARRY_WRECK:['STONES'],TREACHERY:['ATTACK'],GREAT_SABOTAGE:['MAGIC','STONES'],FREEZE:['MAGIC','ATTACK','STONES','CHAOS']};
const PER={DRUMS:'Útok',ZEAL:'Útok',FLOW:'Magie'},LEGION=1,rnd=n=>(Math.random()*(2*n+1)|0)-n;
const maxBy=(a,f)=>{let b=null,v=-Infinity;for(const x of a){const y=f(x);if(b===null||y>v){b=x;v=y}}return b},minBy=(a,f)=>maxBy(a,x=>-f(x));
const auras=p=>p.auras||[],has=(p,k)=>auras(p).some(a=>a.kind===k),warded=p=>E.isWarded(p),slot=(p,k)=>auras(p).filter(a=>CURSE.has(a.kind)===CURSE.has(k)).length<3;
const plain=(f,p)=>f.type==='WallStrike'?{type:'AttackPlayer',amount:p.wallHP}:f.type==='AttackPerDiscard'?{type:'AttackPlayer',amount:perDis(f,p.discardPile.length+1)}:f;
const perDis=(f,n)=>(f.base||0)+T(n/mx(1,f.every||1))*(f.perCard===undefined?1:f.perCard);
const HURT=new Set(['AttackPlayer','AttackCastle','AttackWall','StealCastle','XScaledAttackPlayer','XScaledAttackCastle','MomentumAttack','WallStrike','AttackPerDiscard','ExplodeCards']);
function worth(a){const n=a.amount||0,t=a.turnsLeft;switch(a.kind){case'WARD':return 10;case'MASONS':case'FORGE':case'SHRINE':case'QUARRY':return T(n*t/2);case'CAMP':case'BONFIRE':case'FOREMAN':return n*t;case'BLOOD_MOON':case'DRUMS':case'ZEAL':case'FLOW':case'ALTAR':return 2*n*t;
 case'PLAGUE':case'HEX':case'BLEED':case'POISON':return-n*t;case'OBSERVATORY':case'CURSED_GATE':return 4*t;case'SINKHOLE':case'WATCH':return T(-n*t/2);case'CRIPPLE':case'MUD':case'LEECH':return-2*n*t;case'WEB':return-5*t;case'PRICE':return-6*n;case'LEGION':return(n+2*LEGION)*t;case'LICH':return 4*n;case'CODEX':return 6*n;case'CROWN':return 10}
 return BLOCK[a.kind]?-7*t*BLOCK[a.kind].length:0}
const have=(p,t)=>p.resources[t]||0,mine=(p,t)=>p.mines[t]||0;
const bestDrain=(f,q)=>maxBy(f.options,o=>mn(o.amount,have(q,o.resType))*1000-have(q,o.resType));
function convert(p){const h=p.hand.filter(c=>!c.isPlaceholder),v=r=>sum(h.filter(c=>(r[c.costType]||0)>=eff(c)),c=>eff(c)+1),b0=v(p.resources);let b=null,bv=b0;for(const f of RT){const n=have(p,f);if(n<=0)continue;for(const t of RT){if(t===f)continue;const r={...p.resources};r[f]=0;r[t]=(r[t]||0)+n;const x=v(r);if(x>bv){bv=x;b=[f,t]}}}return{par:b,zisk:bv-b0}}
/* Krysař: kolik krys vybuchne */const vyb=(f,q)=>E.explodeCount(q,f.cardId);
const bestEff=(f,p,q)=>maxBy(f.options.map((_,i)=>i),i=>sum(f.options[i],e=>e.type==='AttackPlayer'?(d=>d>=q.castleHP+q.wallHP?1000:d)(mx(0,e.amount+(p.attackBonusTurn||0))):e.type==='BuildWall'?e.amount*(p.wallHP<10?.95:.55):e.type==='BuildCastle'?e.amount*1.1:e.type==='AddResource'?e.amount*(have(p,e.resType)<6?.9:.5):e.type==='ExplodeCards'?(n=>warded(q)?0:n*e.castle>=q.castleHP?1000:n*7)(vyb(e,q)):e.type==='AddToOpponentDeck'?e.count*5:0));
const steal=(p,q)=>{const a=maxBy(E.stealableAuras(q),a=>worth(a)+(slot(p,a.kind)||has(p,a.kind)?100:0));return a};
function dispel(p,q){const a=maxBy(auras(q),worth),b=minBy(auras(p),worth),r=[];if(a&&worth(a)>0)r.push(['__aura_opp_'+a.kind,a,worth(a)]);if(b&&worth(b)<0)r.push(['__aura_me_'+b.kind,b,-worth(b)]);return maxBy(r,x=>x[2])}
const curseCards=p=>mn(6,[...p.hand,...p.deck].filter(c=>c.effects.some(f=>f.type==='AddAura'&&f.onOpponent&&CURSE.has(f.kind)||f.type==='RandomCurse'||f.type==='RandomCurseCards'||f.type==='DecisionCastAura'&&f.curse)).length);
/** Jak se karta hodí do situace (žolík, krádež karty) – scoreCardForSituation. */
function situace(card,p,q,cil){let s=0;const miss=mx(1,cil-p.castleHP),left=mx(1,q.castleHP),X=have(p,card.costType);
 const flat=(l,d=0)=>l.flatMap(f=>f.type==='ConditionalEffect'&&d<3?(E.checkCondition(f.condition,p,q)?flat([f.effect],d+1):[]):[plain(f,p)]);const fx=flat(card.effects);
 const win=200-eff(card)*.1+(card.isCombo?.05:0);let w=mx(0,q.wallHP),cd=0;
 for(const f of fx){if(f.type==='AttackWall')w=mx(0,w-f.amount);else if(f.type==='AttackCastle'||f.type==='StealCastle')cd+=f.amount;else if(f.type==='XScaledAttackCastle')cd+=X/f.divisor;else if(f.type==='AttackPlayer'||f.type==='XScaledAttackPlayer'){const d=f.type==='AttackPlayer'?f.amount:X/f.divisor;cd+=mx(0,d-w);w=T(mx(0,w-d))}}
 if(cd>=left)return win;if(sum(fx,f=>f.type==='BuildCastle'?f.amount:f.type==='ConvertWallToCastle'?p.wallHP:f.type==='ResetCastleWall'?p.startCastle-p.castleHP:f.type==='XScaledBuildCastle'?X/f.divisor:0)>=miss)return win;
 const dg=1+mx(0,30-p.castleHP)/30,pr=cl(p.castleHP/cil,0,1),bp=(2+pr)*dg,dp=2+cl(1-left/cil,0,1),wp=1.5*dg;let wn=mx(0,q.wallHP);
 for(const f of fx)switch(f.type){case'AttackPlayer':case'XScaledAttackPlayer':{const d=f.type==='AttackPlayer'?f.amount:X/f.divisor,a=mn(d,wn);wn=T(wn-a);s+=(d-a)*dp+a*1.5;break}case'AttackCastle':s+=f.amount*dp;break;case'Breakthrough':s+=cd>0?f.draw*8+4:0;break;case'XScaledAttackCastle':s+=X/f.divisor*dp;break;case'XScaledBuildCastle':s+=X/f.divisor*bp;break;
  case'AttackWall':{const h=mn(f.amount,wn);wn-=h;s+=h*1.5;break}case'BuildCastle':s+=f.amount*bp;break;case'ResetCastleWall':s+=(p.startCastle-p.castleHP)*bp+(p.startWall-p.wallHP)*wp;break;case'ConvertWallToCastle':s+=p.wallHP*(bp-wp);break;case'BuildWall':s+=f.amount<0?-mn(-f.amount,p.wallHP)*wp:mx(0,mn(f.amount,(p.maxWall||40)-p.wallHP))*wp;break;
  case'AddMine':s+=20/mx(1,p.mines[f.resType]===undefined?1:mine(p,f.resType));break;case'AddResource':s+=f.amount*(have(p,f.resType)<3?1.5:1);break;case'StealResource':s+=f.amount*1.5;break;case'DrainResource':s+=f.amount*.8;break;
  case'DecisionChooseResource':{const b=f.drain&&bestDrain(f,q);s+=b?mn(b.amount,have(q,b.resType))*.8:0;break}case'DrawCard':s+=f.count*8;break;case'StealCastle':s+=f.amount*(dp+bp);break;case'DestroyMine':s+=10;break;case'StealCard':s+=12;break;case'BurnCard':s+=8;break;default:s+=2}
 const de=mx(0,eff(card)-X);return s-de*5}
/** Volba u rozhodovací karty (EngineSimulation.resolveDecisions / GameViewModel). Nabídka je už zamíchaná, „první“ = náhodná. */
function volba(g,s){const d=g.pendingDecision,p=g.state[s],q=g.state[O(s)],f=d.effect,o=d.options||[],id=c=>['R',c?c.id:null],ma=k=>['R',o.some(c=>c.id===k)?k:null];
 switch(f.type){case'DecisionMine':return id(minBy(o,c=>{const x=c.effects.find(e=>e.type==='AddMine'||e.type==='ConvertMine');return x?mine(p,x.resType||x.to):0}));case'SmartJoker':case'PeekAndStealHand':return id(maxBy(o,c=>situace(c,p,q,g.winTarget[s])));
  case'DecisionChooseResource':{const b=f.drain?bestDrain(f,q):minBy(f.options,x=>have(p,x.resType));return['R',b?b.resType:null]}
  case'DecisionConvertResource':{const c=convert(p).par;const ro=(d.resourceOptions||[]).map(x=>x.resType);const w=d.convertFrom?(c&&c[0]===d.convertFrom?c[1]:null):(c?c[0]:null);return['R',w&&ro.includes(w)?w:d.convertFrom?ro[0]||null:null]}
  case'DecisionDispelAura':{const b=dispel(p,q);return ma(b&&b[0])}case'DecisionStealAura':{const a=steal(p,q);return ma(a&&'__aura_opp_'+a.kind)}
  case'DecisionChooseEffect':return id(o[bestEff(f,p,q)]);case'DecisionCastAura':return id(maxBy(o,c=>c.cast?Math.abs(worth({kind:c.cast.kind,turnsLeft:c.cast.turns,amount:c.cast.amount})):0));case'DecisionDiscardCopies':return id(maxBy(o,c=>c.cost||0))}
 return id(o[0])}
/** Klon stojí jako kopírovaná karta +1 v její surovině, Klon i Zrcadlo mají její typ (updateCloneCards / updateMirrorCards). */
function ruka(p,q){return p.hand.map(c=>{const k=c.effects.some(f=>f.type==='Clone')&&p.lastPlayedCard,z=c.effects.some(f=>f.type==='Mirror')&&q.lastPlayedCard;return k?{...c,cost:eff(k)+1,costType:k.costType,_typ:typ(k)}:z?{...c,_typ:typ(z)}:c})}
function tah(g,s){if(g.pendingDecision)return volba(g,s);
 const op=g.state[O(s)],ai={...g.state[s],hand:ruka(g.state[s],op)},cilA=g.winTarget[s],cilO=g.winTarget[O(s)],canD=!g.discardUsedThisTurn[s],hs=ai.hand.length,MH=ai.maxHandSize||7;
 const cond=c=>E.checkCondition(c,ai,op),drawToto=ai.drawCardOnPlay||[],gains=E.perCardGains(ai),gCastle=ai.gainCastlePerCardPlayed||[];
 const nic=(l,d)=>!l.length||l.every(f=>{switch(f.type){case'ConditionalEffect':return!cond(f.condition);case'Mirror':{const x=op.lastPlayedCard;return!x||d<2&&nic(x.effects,d+1)}case'Clone':{const x=ai.lastPlayedCard;return!!x&&d<2&&nic(x.effects,d+1)}case'ShapeShift':return true;
  case'DecisionBurnOpponent':return op.deck.every(junk);case'DecisionFromDiscard':case'DecisionDiscardCopies':return ai.discardPile.every(junk);case'DecisionFromDeck':case'DecisionDrawFromDeck':return ai.deck.every(junk);case'StealCard':case'BurnCard':case'PeekAndStealHand':return op.hand.every(junk)}return false});
 const noop=c=>c.effects.length>0&&nic(c.effects,0),dfx=c=>c.discardEffects||[],harm=c=>sum(dfx(c),f=>f.type==='BuildCastle'?mx(0,-f.amount):f.type==='BuildWall'?mn(mx(0,-f.amount),ai.wallHP):0),harmJ=c=>!c.effects.length&&harm(c)>0;
 const aff=ai.hand.filter(c=>(c.isXCost||have(ai,c.costType)>=eff(c))&&!noop(c));
 const lowHp=ai.castleHP<15,lowW=ai.wallHP<5,room=mx(0,(ai.maxWall||40)-ai.wallHP),oLow=op.castleHP<20,oWin=op.castleHP>=cilO-20,aWin=ai.castleHP>=cilA-20,chaos=have(ai,'CHAOS'),fat=!!ai.fatigueOn,empty=!ai.deck.length&&!op.deck.length&&!fat,full=hs>=7;
 const fcost=(p,n)=>{if(!p.fatigueOn)return 0;let r=0;for(let i=1;i<=mx(0,n-p.deck.length);i++)r+=(p.fatigue||0)+i*2;return r},fPen=n=>{const x=fcost(ai,n);return x>=ai.castleHP?2000:x*2},fGain=n=>{const x=fcost(op,n);return x>=op.castleHP?1000:x};
 const buff=drawToto.length||gains.length||gCastle.length,tm=(f,t)=>!f||f===t,cnt=(t,ex)=>ai.hand.filter(c=>c.id!==ex&&tm(t,typ(c))).length,toto=c=>c.effects.filter(f=>f.type==='DrawPerCardPlayed'||f.type==='GainResourcePerCardPlayed'||f.type==='GainCastlePerCardPlayed').map(f=>f.cardType);
 const oW=op.wallHP,dm=E.attackBonus(ai),dmg=n=>mx(0,n+dm),slots=mx(0,7-hs),pUrg=(u,a)=>dm<0?T(u*a/mx(1,a-dm)):u,skel=()=>[...ai.hand,...ai.deck].filter(c=>bid(c)==='166').length;
 const aura=(f,ow)=>{const n=f.amount||0,t=f.turns,cil=f.onOpponent?op:ai;if(!slot(cil,f.kind)&&!has(cil,f.kind))return 0;if(BLOCK[f.kind])return sum(BLOCK[f.kind],r=>mine(op,r)===0?-6:t*7);const q=T(n*t*3/4);
  switch(f.kind){case'MASONS':return sc({type:'BuildWall',amount:q})-2;case'CAMP':return sc({type:'AttackPlayer',amount:q})-4;case'PLAGUE':case'BLEED':case'POISON':return 6+T(q/4)+(oLow?10:0);case'BLOOD_MOON':return has(ai,'BLOOD_MOON')?0:2+ai.hand.filter(c=>c.effects.some(e=>e.type==='AttackPlayer')).length*n;
   case'BONFIRE':return sc({type:'BuildCastle',amount:q})-2;case'FORGE':case'SHRINE':case'QUARRY':return sc({type:'AddResource',amount:q})-1;case'OBSERVATORY':{const b=mx(0,hs+n-7);return!ai.deck.length?-4-fPen(n*t):b>0?-4-b*6:n*t*4-(hs>=5?4:0)}case'SINKHOLE':return op.wallHP<=0?2:4+T(mn(op.wallHP,n*t)/3);case'HEX':return 2+n*t;case'WATCH':return 1+T(n*t*2/3);
   case'FOREMAN':return has(ai,'FOREMAN')?0:mn(t,[...ai.hand,...ai.deck].filter(c=>typ(c)==='Stavba').length)*n*2-1;case'PRICE':return 3+op.hand.length*n*2;case'LEECH':return sc({type:'StealCastle',amount:q})-1;case'CRIPPLE':case'MUD':return has(op,f.kind)?0:4+(lowHp?10:0);case'WEB':return has(op,'WEB')?0:7;case'LEGION':return sc({type:'AttackPlayer',amount:q})+t*2*LEGION-3;
   case'DRUMS':case'ZEAL':case'FLOW':return has(ai,f.kind)?0:2+(cnt(PER[f.kind],ow)+2*t)*(n+1);case'LICH':return has(ai,'LICH')?0:mn(30,T(n*(skel()+3)*2/3));case'ALTAR':return sc({type:'BuildCastle',amount:q})+sc({type:'BuildWall',amount:q})-3;case'CURSED_GATE':return has(ai,'CURSED_GATE')?0:4*t;case'CODEX':return has(ai,'CODEX')?0:3+curseCards(ai)*3;
   case'CROWN':return has(ai,'CROWN')?0:4+curseCards(ai)*4+sum(auras(op).filter(a=>CURSE.has(a.kind)&&a.amount>0),a=>a.amount*mn(3,a.turnsLeft))}return 0};
 function sc(f,X=0,ow=null){if(warded(op)&&HURT.has(f.type))return-6;const n=f.amount||0;switch(f.type){
  case'WallStrike':return ai.wallHP<=0?-10:sc({type:'AttackPlayer',amount:ai.wallHP})+sc({type:'BuildWall',amount:-ai.wallHP});case'AttackPerDiscard':return sc(plain(f,ai));case'AddCardsToHand':return cl(7-hs,0,f.count||1)*5;
  case'ExtendAuras':return sum(auras(ai).filter(a=>!CURSE.has(a.kind)&&a.kind!=='WARD'),a=>T(worth(a)/mx(1,a.turnsLeft))*f.turns)-1;case'RandomAura':return 8;case'RandomCurse':return warded(op)?2:10;case'RandomCurseCards':return(f.count||1)*(f.toHand?6:3);case'DecisionCastAura':return f.curse?(warded(op)?4:12):10;
  case'DrawAuraCard':return ai.deck.some(E.isAuraCard)?sc({type:'DrawCard',count:1})+1:0;case'RandomAuraCard':return!f.toHand?(f.count||1)*3:hs>=7?0:(f.count||1)*6;case'Ward':return warded(ai)?-5:lowHp?20:7;case'DecisionDispelAura':{const b=dispel(ai,op);return b?4+Math.abs(worth(b[1])):-8}
  case'DecisionStealAura':{const a=steal(ai,op);return a?4+worth(a)*(slot(ai,a.kind)?2:1):sc({type:'AddResource',amount:f.chaos||0})}case'CleanseCurses':{const l=auras(ai).filter(a=>CURSE.has(a.kind));return l.length?4-sum(l,worth):-4}case'DispelRandomAura':{const l=auras(op).filter(a=>!CURSE.has(a.kind));return l.length?2+T(sum(l,worth)/l.length):0}
  case'AddAura':return aura(f,ow);case'DecisionChooseEffect':return sum(f.options[bestEff(f,ai,op)],e=>sc(e));case'DecisionDiscardCopies':{const b=maxBy(ai.discardPile.filter(c=>!junk(c)),c=>c.cost||0);return b?4+T((b.cost||0)/2):-6}case'ResourcePerWall':return T(ai.wallHP/mx(1,f.per||1))*2;case'DecisionConvertResource':{const z=convert(ai).zisk;return z<=0?-6:4+z}
  case'AttackPlayer':{const a=dmg(n);if(n>0&&!a)return-8;return pUrg(oLow?20:oWin?6:8,a)+T(a/4)+(oW>0?0:4)}case'AttackCastle':{const a=dmg(n);if(n>0&&!a)return-8;return pUrg(oLow?22:oWin?8:6,a)+T(a/5)}case'AttackWall':return n>0&&!dmg(n)?-8:oW<=0?-15:n>=30&&oW<n?2+T(oW/3):oW<n?2+T(oW/4):4+T(oW/6);
  case'BuildCastle':return n>=0?(lowHp?20:aWin?12:5)+T(n*2/5):n*2;case'BuildWall':{if(n<0)return T(-(mn(-n,ai.wallHP)+1)/2);const e=mn(n,room);return e===0?-5:lowW?16:e<n?2+T(e/3):2+T(n/4)}case'ResetCastleWall':{const z=ai.startCastle-ai.castleHP;return z<5?-10:(lowHp?20:2)+T(z*2/5)+T((ai.startWall-ai.wallHP)/4)}case'ConvertWallToCastle':return ai.wallHP<=0?-6:(lowHp?20:aWin?12:5)+T(ai.wallHP/4);case'AddMine':return 9;
  case'StealResource':{const v=have(op,f.resType);return v?7+mn(4,v):-5}case'DrainResource':{const v=have(op,f.resType);return v?6+mn(3,v):-5}case'AddResource':return 3+T(n/2);case'AddResourceDelayed':return n*2;case'DestroyMine':{const v=mine(op,f.resType),m=f.resType==='CHAOS'?0:1;return v<=m?-8:8+(v-m)*2}case'StealCard':return slots?8:-4;case'BurnCard':return op.hand.length?6:-8;
  case'AddCardsToDeck':return f.cardId==='141'||f.cardId==='142'?20:4;case'AddToOpponentDeck':return(f.count||1)*5;case'ExplodeCards':{const n=vyb(f,op);return n?n*7:-8}case'TrapOnDraw':return 0;case'DrawCard':{const k=f.count||1,d=fat?mn(k,ai.deck.length):k,u=mn(d,slots);return u*5-(d-u)*4-fPen(k)}case'StealCastle':return n+(oLow?8:0)+(lowHp?8:0);case'ConditionalEffect':return cond(f.condition)?sc(f.effect,X):0;
  case'XScaledAttackPlayer':return(oLow?20:oWin?6:8)+dmg(T(X/f.divisor))*2+(oW>0?0:4);case'XScaledAttackCastle':return(oLow?22:oWin?8:7)+dmg(T(X/f.divisor))*2;case'XScaledBuildCastle':return(lowHp?20:aWin?12:5)+T(X/f.divisor)*2;case'XScaledDualResource':return 5+T(X/f.divisor)*2;case'SwapHands':return op.hand.length>hs?10+(op.hand.length-hs)*2:3;
  case'RandomizeHands':return(hs<3&&ai.deck.length?12:op.hand.length>hs?8:2)-fPen(hs-1)+fGain(op.hand.length);case'GiveRandomCard':return 6;case'ModifyHandCost':return f.targetOpponent?op.hand.length*f.delta*2:hs*-f.delta*2;case'DrawPerCardPlayed':{const m=cnt(f.cardType,ow);return m?5+m*4:-2}case'GainResourcePerCardPlayed':case'GainCastlePerCardPlayed':{const m=cnt(f.cardType,ow);return m?4+m*(n+1):-2}
  case'ShapeShift':return 5;case'DecisionBurnOpponent':return 6;case'DecisionChooseType':return 5;case'DecisionFromDiscard':return 4;case'DecisionFromDeck':return 5;case'DecisionDrawFromDeck':return 5+(f.costReduction||0)*2;case'DecisionMine':return 6;case'ConvertMine':return f.from==='MAGIC'&&mine(ai,'MAGIC')>=1?4+mine(ai,'CHAOS'):0;
  case'DrawBoth':{const k=f.count||1,d=fat?mn(k,ai.deck.length):k,o=fat?mn(k,op.deck.length):k,u=mn(d,slots);return u*5-(d-u)*4-o*2-fPen(k)+fGain(k)}case'CloneNextPlayed':return 6;case'SmartJoker':return 8;case'Breakthrough':return op.wallHP<=6?9:0;case'MomentumAttack':return f.base+(ai.attackCardsThisTurn||0)*f.bonusPerAttack;case'PeekAndStealHand':return op.hand.length?8+op.hand.length:2;
  case'DecisionChooseResource':{if(!f.drain)return mx(...f.options.map(o=>o.amount));const b=bestDrain(f,op),v=b?mn(b.amount,have(op,b.resType)):0;return v?5+v:-5}case'Mirror':case'Clone':{const x=f.type==='Mirror'?op.lastPlayedCard:ai.lastPlayedCard;return!x?-100:x.effects.some(e=>e.type==='Mirror'||e.type==='Clone')?2:cl(sum(x.effects,e=>sc(e)),2,f.type==='Mirror'?20:25)}
  case'NextCardIsCombo':return ai.hand.some(c=>c.id!==ow&&!junk(c)&&have(ai,c.costType)>=eff(c))?6:0;case'DiscountRandomCard':return(f.delta||0)*(f.count||1)}nezname.add(f.type);return 0}
 const lethal=(c,X)=>{let w=op.wallHP,d=0,b=0;const wd=warded(op);(function pr(l){for(const f0 of l){const f=plain(f0,ai);if(wd&&f.type!=='BuildCastle'&&f.type!=='ConditionalEffect')continue;switch(f.type){case'AttackPlayer':case'XScaledAttackPlayer':{const a=dmg(f.type==='AttackPlayer'?f.amount:T(X/f.divisor));d+=mx(0,a-w);w=mx(0,w-a);break}case'AttackCastle':d+=dmg(f.amount);break;case'XScaledAttackCastle':d+=dmg(T(X/f.divisor));break;case'StealCastle':d+=f.amount;b+=f.amount;break;case'BuildCastle':if(f.amount>0)b+=f.amount;break;case'XScaledBuildCastle':b+=T(X/f.divisor);break;case'ExplodeCards':d+=vyb(f,op)*f.castle;break;case'DecisionChooseEffect':pr(f.options[bestEff(f,ai,op)].filter(e=>e.type==='ExplodeCards'));break;case'ConditionalEffect':if(cond(f.condition))pr([f.effect])}}})(c.effects);return d>=op.castleHP||ai.castleHP+b>=cilA};
 const turns=cl(mn(mx(0,mn(cilA-ai.castleHP,op.castleHP)),mx(0,mn(cilO-op.castleHP,ai.castleHP)))/6,1,12),cq=c=>sum(c.effects,f=>f.type==='AddResource'||f.type==='AddResourceDelayed'?1:f.type==='AddMine'?(turns>=6?sc(f,0,c.id):2):['CloneNextPlayed','Clone','Mirror','AddCardsToDeck'].includes(f.type)?0:mx(0,sc(f,0,c.id))),cv=(c,k)=>Math.round(k*cq(c)*cl(turns/(ai.deck.length+k),0,1));
 const gd=c=>{const X=c.isXCost?have(ai,c.costType):0;const one=f0=>{const f=plain(f0,ai);switch(f.type){case'AttackPlayer':case'AttackCastle':return f.amount>0?dmg(f.amount):0;case'AttackWall':return f.amount>0?mn(dmg(f.amount),oW):0;case'StealCastle':return f.amount;case'XScaledAttackPlayer':case'XScaledAttackCastle':return dmg(T(X/f.divisor));case'MomentumAttack':return dmg(f.base+(ai.attackCardsThisTurn||0)*f.bonusPerAttack);case'ConditionalEffect':return cond(f.condition)?one(f.effect):0}return 0};return sum(E.playEffects(c,ai),one)};
 let gate=auras(op).find(a=>a.kind==='CURSED_GATE'&&a.turnsLeft>0);if(op.gateFired||warded(op))gate=null;let gtd=null;
 const gateTurn=()=>{if(gtd!==null)return gtd;const l={...ai.resources},pay=c=>{const k=c.isXCost?0:eff(c);if((l[c.costType]||0)<k)return false;l[c.costType]-=k;return true},at=ai.hand.map(c=>[c,gd(c)]).filter(x=>x[1]>0).sort((a,b)=>b[1]-a[1]);if(ai.webbedTurn){const x=at.find(x=>pay(x[0]));return gtd=x?x[1]:0}const f=at.filter(x=>!x[0].isCombo).find(x=>pay(x[0]));return gtd=(f?f[1]:0)+sum(at.filter(x=>x[0].isCombo),x=>pay(x[0])?x[1]:0)};
 const gPen=c=>{if(!gate)return 0;const o=gd(c);if(o<=0||oLow||oWin||full||empty)return 0;if(gateTurn()<10*mx(1,gate.amount||0)+(has(op,'CROWN')?8:0)+(has(op,'CODEX')?3:0))return-14;return-mn(4,T((mx(...aff.map(gd),aff.length?0:o)-o)/3))};
 const zb=c=>{const r={...ai.resources};r[c.costType]=mx(0,(r[c.costType]||0)-eff(c));return r};
 function score(c){const X=c.isXCost?have(ai,c.costType):0;if(lethal(c,X))return 1000+rnd(2);if(harmJ(c))return(full?10:2)-eff(c)+rnd(1);if(c.isXCost&&!empty&&X<(lowHp&&oLow?2:lowHp||oLow?4:8))return-20+rnd(2);
  const pd=drawToto.filter(t=>!t||t===typ(c)).length;if(pd>0&&fcost(ai,pd)>=ai.castleHP&&fat)return-1000;const self=l=>sum(l,f=>f.type==='BuildCastle'&&f.amount<0?-f.amount:f.type==='ConditionalEffect'&&E.checkCondition(f.condition,ai)?self([f.effect]):0),sd=self(c.effects);
  if(sd>0&&sd>=ai.castleHP){const w=mx(0,op.wallHP-sum(c.effects.filter(f=>f.type==='AttackWall'),f=>f.amount)),od=sum(c.effects,f=>f.type==='AttackCastle'?f.amount:f.type==='AttackPlayer'?mx(0,f.amount-w):f.type==='XScaledAttackCastle'?T(X/f.divisor):f.type==='XScaledAttackPlayer'?mx(0,T(X/f.divisor)-w):0);if(op.castleHP-od>0)return-500+rnd(2)}
  let v=sum(E.playEffects(c,ai),f=>sc(f,X,c.id))-(c.isXCost?X:eff(c))-(c.costType==='CHAOS'&&chaos<eff(c)?100:0)+rnd(2);
  const tf=toto(c);if(tf.length){const r=zb(c);if(ai.webbedTurn||!tf.some(t=>ai.hand.some(o=>o.id!==c.id&&tm(t,typ(o))&&(r[o.costType]||0)>=eff(o))))v-=25}
  if(!buff&&ai.hand.some(o=>o.id!==c.id&&toto(o).some(t=>tm(t,typ(c)))&&have(ai,o.costType)>=eff(o)))v-=8;
  const cn=c.effects.find(f=>f.type==='CloneNextPlayed');if(cn){const r=zb(c),fu=ai.hand.filter(o=>o.id!==c.id&&!o.effects.some(f=>f.type==='CloneNextPlayed')&&(r[o.costType]||0)>=eff(o));if(ai.webbedTurn||ai.cloneNextPlayed||!fu.length)v-=30;else{const b=mx(...fu.map(o=>cv(o,cn.count||1)));v+=b<5?-15:b}}
  v+=10*drawToto.filter(t=>tm(t,typ(c))).length+(gains.some(x=>tm(x.cardType,typ(c)))?6:0)+(gCastle.some(x=>tm(x.cardType,typ(c)))?6:0);return v+gPen(c)}
 const ds=f=>{const n=f.amount||0,k=f.count||1;switch(f.type){case'AddResource':return n*3;case'AddMine':return n*9;case'BuildCastle':return n*2;case'BuildWall':return n;case'AttackCastle':return T(n/2);case'AttackPlayer':case'AttackWall':return T(n/3);case'DrawCard':return k*4;case'ResourcePerWall':return T(ai.wallHP/mx(1,f.per||1))*3;case'AddCardsToDeck':case'RandomCurseCards':return k*3;case'StealResource':return n*4;case'DrainResource':return n*2;case'BurnCard':case'StealCard':return 6}return 0};
 const worst=()=>minBy(ai.hand.filter(c=>harm(c)===0||harmJ(c)&&have(ai,c.costType)<eff(c)&&mine(ai,c.costType)<=0),c=>(noop(c)?0:mx(0,sum(c.effects,f=>sc(f))))*2-mn(4,mx(0,eff(c)-have(ai,c.costType))/mx(1,mine(ai,c.costType)))*2+T(eff(c)/2)-sum(dfx(c),ds));
 const dv=c=>sum(dfx(c),f=>f.type==='DrawCard'?(k=>ai.deck.length?mn(k,mx(0,7-(hs-1)),ai.deck.length)*(hs-1<=2?7:5)-fPen(k):-fPen(k))(f.count||1):f.type==='AddResource'&&f.amount>0?3+T(f.amount/2):ds(f)),kv=c=>sum(c.effects,f=>sc(f,0,c.id))-eff(c);
 const plus=c=>dfx(c).filter(f=>f.type==='AddResource'&&f.amount>0);
 const delib=()=>canD?maxBy(ai.hand.filter(c=>dfx(c).length&&dv(c)>0&&dv(c)-kv(c)>0),c=>dv(c)-kv(c)):null;
 const toAfford=b=>{if(!canD)return null;let p=null,pn=0;for(const d of ai.hand){const a=plus(d);if(!a.length)continue;const r={...ai.resources};a.forEach(f=>r[f.resType]=(r[f.resType]||0)+f.amount);for(const t of ai.hand){if(t===d||t.isXCost||noop(t)||have(ai,t.costType)>=eff(t)||(r[t.costType]||0)<eff(t))continue;const n=score(t)-kv(d);if(n>0&&n>b&&n>pn){p=d;pn=n}}}return p};
 const forRes=()=>canD?maxBy(ai.hand.filter(d=>{const a=plus(d)[0];return a&&ai.hand.some(t=>t!==d&&!t.isXCost&&t.costType===a.resType)}),d=>sum(plus(d),f=>f.amount)):null;
 const P=c=>['P',c.id],D=c=>['D',c.id],W=['E'],smaz=()=>{if(canD&&full&&ai.deck.length){const c=worst();if(c)return D(c)}return W};
 if(!ai.webbedTurn)for(const c of aff){if(!c.isCombo)continue;const a={...ai.resources};if(!c.isXCost)a[c.costType]=mx(0,(a[c.costType]||0)-eff(c));let z=false;for(const f of c.effects)if(f.type==='AddResource'){a[f.resType]=(a[f.resType]||0)+f.amount;z=true}if(z&&ai.hand.some(d=>d.id!==c.id&&have(ai,d.costType)<eff(d)&&(a[d.costType]||0)>=eff(d)&&lethal(d,d.isXCost?a[d.costType]||0:0)))return P(c)}
 const sk=()=>aff.map(c=>[c,score(c)]);
 if(empty){if(aff.length){const l=sk(),b=maxBy(l,x=>x[1]);if(b[1]>0)return P(b[0]);if(ai.castleHP<op.castleHP){const ra=l=>l.some(f=>['AttackPlayer','AttackCastle','StealCastle','WallStrike','AttackPerDiscard'].includes(f.type)||f.type==='BuildCastle'&&f.amount>0||f.type==='ConditionalEffect'&&cond(f.condition)&&ra([f.effect])),x=maxBy(l.filter(x=>ra(x[0].effects)),x=>x[1]);if(x)return P(x[0]);return b[1]<=-50||sum(b[0].effects,f=>sc(f))<=0?W:P(b[0])}}return W}
 if(!aff.length){const d=toAfford(0)||forRes()||delib();return d?D(d):smaz()}
 const l=sk(),b=maxBy(l,x=>x[1]);
 if(ai.cloneNextPlayed){const x=maxBy(l,x=>x[1]+cv(x[0],ai.cloneNextPlayed));return x[1]+cv(x[0],ai.cloneNextPlayed)>0?P(x[0]):W}
 if(b[1]<1000){const d=toAfford(mx(0,b[1]))||forRes()||delib();if(d)return D(d)}
 return b[1]<=0?smaz():P(b[0])}
const nezname=new Set();
module.exports={tah,volba,nezname};

};
DEF["features"]=(module,exports,require)=>{// Co síť o hře vidí. Jen to, co smí vědět hráč: svoji ruku, SLOŽENÍ svého balíčku (ne pořadí),
// svůj odhazovací balíček, soupeřův veřejný stav a karty, které soupeř už ukázal.
const {E,C,O}=require('./sim.js');const {knownDeck}=require('./known.js');
/* bez karet bossů kampaně (Bxx): síť je nezná a mimo kampaň se neobjeví */const IDS=C.ALL_CARDS.map(c=>c.id).filter(x=>!/^B\d\d$/.test(x)).sort(),IX=Object.fromEntries(IDS.map((x,i)=>[x,i])),N=IDS.length;
const KINDS=Object.keys(E.AURA_SOURCE),KX=Object.fromEntries(KINDS.map((k,i)=>[k,i]));
const RES=['MAGIC','ATTACK','STONES','CHAOS'],MIN=['MAGIC','ATTACK','STONES','CHAOS'];
// Povaha karty: 0 útok, 1 přímo do hradu, 2 boření hradeb, 3 stavba hradu, 4 hradby, 5 doly, 6 suroviny,
// 7 líznutí a karty navíc, 8 kletba, 9 aura, 10 kombo, 11–14 cena podle suroviny, 15 karty z ruky soupeře, 16 ničení dolů, 17 očista a ochrana
const NS=18;const AU={LEECH:[[1,1],[3,1]],BLEED:[[1,1]],POISON:[[1,1]],BONFIRE:[[3,1]],ALTAR:[[3,1],[4,1]],MASONS:[[4,1]],OBSERVATORY:[[7,1]],CAMP:[[6,1]],FORGE:[[6,1]],QUARRY:[[6,1]]};
function stat(c){const v=new Float32Array(NS);const f=(e,w)=>{if(!e)return;const a=(+e.amount||0)*w;switch(e.type){
 case'AttackPlayer':v[0]+=a;break;case'AttackPerDiscard':v[0]+=((e.base||0)+8)*w;break;case'WallStrike':v[0]+=12*w;break;case'MomentumAttack':v[0]+=(a||4*w);break;case'XScaledAttackPlayer':v[0]+=8*w;break;
 case'AttackCastle':v[1]+=a;break;case'XScaledAttackCastle':v[1]+=6*w;break;case'StealCastle':v[1]+=a;v[3]+=a;break;case'AttackWall':v[2]+=a;break;
 case'BuildCastle':v[3]+=a;break;case'ConvertWallToCastle':v[3]+=12*w;break;case'XScaledBuildCastle':v[3]+=6*w;break;case'BuildWall':v[4]+=a;break;
 case'AddMine':v[5]+=(a||w);break;case'ConvertMine':v[5]+=.3*w;break;case'AddResource':v[6]+=a;break;case'StealResource':case'DrainResource':v[6]+=a;break;case'DrawCard':v[7]+=(a||w);break;
 case'DecisionDrawFromDeck':case'DecisionFromDeck':case'DecisionFromDiscard':case'DecisionChooseType':case'DecisionMine':case'SmartJoker':case'DrawAuraCard':case'Mirror':case'Clone':case'CloneNextPlayed':case'RandomAuraCard':v[7]+=w;break;
 case'GiveRandomCard':case'AddCardsToHand':v[7]+=(e.count||1)*w;break;case'DrawPerCardPlayed':v[7]+=2*w;break;case'AddCardsToDeck':v[7]+=.2*(e.count||1)*w;break;
 case'StealCard':v[7]+=(e.count||1)*w;v[15]+=(e.count||1)*w;break;case'PeekAndStealHand':v[7]+=w;v[15]+=1.3*w;break;case'BurnCard':v[15]+=(e.count||1)*w;break;case'DecisionBurnOpponent':v[15]+=.3*w;break;
 case'DestroyMine':v[16]+=(a||w);break;case'ModifyHandCost':v[6]+=-4*(e.delta||0)*w;break;case'DiscountRandomCard':v[6]+=(e.delta||2)*(e.count||1)*w;break;case'DecisionChooseResource':v[6]+=((e.options||[])[0]||{}).amount*w||0;break;
 case'XScaledDualResource':v[6]+=4*w;break;case'GainCastlePerCardPlayed':v[3]+=2*a;break;case'GainResourcePerCardPlayed':v[6]+=2*a;break;case'Ward':v[17]+=w;break;case'CleanseCurses':case'DecisionDispelAura':case'DispelRandomAura':v[17]+=w;break;
 case'DecisionStealAura':v[9]+=w;v[17]+=w;break;case'RandomAura':case'ExtendAuras':v[9]+=w;break;case'DecisionCastAura':v[e.curse?8:9]+=w;break;case'NextCardIsCombo':v[10]+=.7*w;break;case'Breakthrough':v[7]+=.6*w;break;
 case'AddToOpponentDeck':v[1]+=2.5*(e.count||1)*w;break;case'ExplodeCards':v[1]+=3*e.castle*w;v[2]+=3*e.wall*w;break;case'RandomCurse':case'RandomCurseCards':v[8]+=w;break;case'ConditionalEffect':f(e.effect,w*.6);break;case'DecisionChooseEffect':(e.options||[]).forEach(o=>(o.effects||[o.effect||o]).forEach(x=>f(x,w/((e.options||[]).length||1))));break;
 case'AddAura':v[E.CURSE_AURAS.has(e.kind)?8:9]+=w;for(const[i,k]of AU[e.kind]||[])v[i]+=(e.amount||1)*Math.min(4,e.turns||1)*k*w;break}};
 (c.effects||[]).forEach(e=>f(e,1));for(const i of[0,1,2,3,4])v[i]/=10;v[6]/=5;if(c.isCombo)v[10]=1;v[11+RES.indexOf(c.costType)]=(c.cost||0)/8;return v}
const ST=Object.fromEntries(C.ALL_CARDS.map(c=>[c.id,stat(c)]));
const bid=c=>{const b=c.displayBaseId||c.baseId||String(c.id).split('_')[0];return b in IX?b:null};
// Útoky karty: [cíl 0 hráč / 1 hrad / 2 hradby, síla, zvláštní výpočet, váha podmíněného efektu]
const atk=c=>{const r=[];const f=(e,w)=>{if(!e)return;switch(e.type){case'AttackPlayer':r.push([0,e.amount,null,w]);break;case'AttackCastle':r.push([1,e.amount,null,w]);break;case'AttackWall':r.push([2,e.amount,null,w]);break;case'StealCastle':r.push([1,e.amount,'sat',w]);break;
 case'AttackPerDiscard':case'WallStrike':case'MomentumAttack':r.push([0,0,e,w]);break;case'XScaledAttackCastle':r.push([1,0,e,w]);break;case'ConditionalEffect':f(e.effect,w*.6)}};(c.effects||[]).forEach(e=>f(e,1));return r};
const AT=Object.fromEntries(C.ALL_CARDS.map(c=>[c.id,atk(c)]));
const PER=6+4+4+3+KINDS.length;const TIPS=22,SKRYTE=10,BL=17,BLIZKO=2*BL+3,D=2*PER+2+4*NS+TIPS+SKRYTE+BLIZKO,F=D+3*N;
/** x = Float32Array(F). Pozice „hráč side právě skončil tah“. */
function features(g,side,x=new Float32Array(F)){x.fill(0);let o=0;
 for(const s of[side,O(side)]){const p=g.state[s],T=g.winTarget[s],c=Math.max(0,p.castleHP);
  x[o]=c/50;x[o+1]=p.wallHP/20;x[o+2]=Math.max(0,20-c)/20;x[o+3]=Math.max(0,c-(T-25))/25;x[o+4]=(T-c)/50;x[o+5]=Math.max(0,10-p.wallHP)/10;o+=6;
  for(const r of RES)x[o++]=Math.min(30,p.resources[r]||0)/10;for(const r of MIN)x[o++]=(p.mines[r]||0)/3;
  x[o++]=p.hand.length/7;x[o++]=p.deck.length/30;x[o++]=(p.pendingResources||[]).length/2;
  for(const a of p.auras||[])if(a.turnsLeft>0&&a.kind in KX)x[o+KX[a.kind]]+=Math.min(4,a.turnsLeft)/3;o+=KINDS.length}
 x[o++]=g.turnNumber/30;x[o++]=g.mode==='super_random'?1:0;
 const me=g.state[side],op=g.state[O(side)];const add=(list,so,oo,w)=>{for(const c of list){const b=bid(c);if(!b)continue;const t=ST[b];for(let i=0;i<NS;i++)x[so+i]+=t[i]*w;if(oo>=0)x[oo+IX[b]]+=1}};
 add(me.hand,o,D,.25);for(const c of me.hand)x[o+11]+=(c.costModifier||0)*.03;
 const kd=g.mode==='super_random'?knownDeck(g,side).map(id=>C.CARD_MAP.get(id)):me.deck;add(kd,o+NS,D+N,1/Math.max(6,kd.length)*2);
 const all=me.deck.length+me.discardPile.length+me.hand.length;if(g.mode!=='super_random'){for(const l of[me.deck,me.hand,me.discardPile])add(l,o+2*NS,-1,2/all)}else add(me.discardPile,o+2*NS,-1,.1);
 add(op.discardPile,o+3*NS,D+2*N,.1);tips(g,side,x,o+4*NS);skryte(me,op,x,o+4*NS+TIPS);blizko(me,op,x,o+4*NS+TIPS+SKRYTE);return x}
const lich=p=>{let s=0;for(const a of p.auras||[])if(a.kind==='LICH'&&a.turnsLeft>0)s+=a.amount||0;return s};
// Zamíchané bomby a krysy (oba o nich vědí, neví se jen kde jsou) a trvalé posílení kostlivců: nejdřív soupeř, pak já.
function skryte(me,op,x,o){[op,me].forEach((p,i)=>{let b=0,k=0;for(const c of p.deck)if(c.isGenerated){const t=bid(c);if(t==='C37')b++;else if(t==='134')k++}const n=Math.max(1,p.deck.length);
 x[o+i*5]=b/3;x[o+i*5+1]=Math.min(1,3*b/n);x[o+i*5+2]=k/3;x[o+i*5+3]=Math.min(1,3*k/n);let s=lich(p);for(const v of Object.values(p.cardAttackBoost||{}))s+=v;x[o+i*5+4]=s/6})}
// Na co myslí člověk: co půjde zahrát příští kolo, jestli je v ruce výhra, co chybí a co propadne.
function tips(g,side,x,o){const me=g.state[side],op=g.state[O(side)],T=g.winTarget[side];const need={MAGIC:0,ATTACK:0,STONES:0,CHAOS:0},P=pristi(me,op),next=P.r;let dmg=0,wall=0,cas=0,build=0,play=0,combo=0,bestD=0,bestB=0,cheap=0;const left={...next};
 const rana=(b,left,cost,ct)=>{const t=[0,0,0];for(const[cil,a,e,w]of AT[b]||[]){let v=a;if(e==='sat')v=a;else{if(e)v=e.type==='AttackPerDiscard'?(e.base||0)+Math.floor((me.discardPile.length+1)/Math.max(1,e.every||1))*(e.perCard||1):e.type==='WallStrike'?me.wallHP+P.zed:e.type==='MomentumAttack'?e.base:Math.floor((next[ct]||0)/(e.divisor||1));
   else if(cil===0)v+=((me.cardAttackBoost||{})[b]||0)+(b==='166'?lich(me):0);v=Math.max(0,v+P.bon)}t[cil]+=v*w}return t};
 const hand=me.hand.map(c=>{const b=bid(c),t0=ST[b];if(!t0)return[c,null,0];const t=Float32Array.from(t0),k=Math.max(0,(c.cost||0)+(c.costModifier||0)+P.cena);if((AT[b]||[]).length){const d=rana(b,0,k,c.costType);t[0]=d[0]/10;t[1]=d[1]/10;t[2]=d[2]/10}return[c,t,k]}).filter(h=>h[1]).sort((a,b)=>(b[0].isCombo?1:0)-(a[0].isCombo?1:0)||a[2]-b[2]);
 for(const[c,t,k]of hand){const r=c.costType;need[r]+=k;if(k<=next[r]){play++;bestD=Math.max(bestD,(t[0]+t[1])*10);bestB=Math.max(bestB,t[3]*10)}
  if(c.isCombo&&!P.web&&k<=left[r]){left[r]-=k;combo++;dmg+=t[0]*10;cas+=t[1]*10;wall+=t[2]*10;build+=t[3]*10;if(t[6])left[r]+=t[6]*5}}
 let endD=0,endC=0,endB=0;for(const[c,t,k]of hand)if((!c.isCombo||P.web)&&k<=left[c.costType]){endD=Math.max(endD,t[0]*10);endC=Math.max(endC,t[1]*10);endB=Math.max(endB,t[3]*10)}
 const oc=Math.max(1,op.castleHP),ow=Math.max(0,op.wallHP-wall),hit=Math.max(0,dmg+endD-ow)+cas+endC,miss=Math.max(1,T-me.castleHP);
 x[o]=play/5;x[o+1]=combo/4;x[o+2]=Math.min(2,hit/oc);x[o+3]=hit>=oc?1:0;x[o+4]=Math.min(2,(build+endB)/miss);x[o+5]=build+endB>=miss?1:0;x[o+6]=bestD/15;x[o+7]=bestB/15;
 for(let i=0;i<4;i++){const r=RES[i];x[o+8+i]=Math.min(3,Math.max(0,need[r]-next[r])/10);x[o+12+i]=Math.min(3,Math.max(0,next[r]-need[r])/10)}
 x[o+16]=Math.max(0,me.hand.length+1-(me.maxHandSize||7))+(me.hand.length>=6?.5:0);x[o+17]=Math.max(0,me.wallHP-28)/12;x[o+18]=play===0?1:0;
 // soupeř: kolik hradu mu nejvýš chybí k výhře a jak moc je zásoben
 x[o+19]=Math.max(0,20-(g.winTarget[O(side)]-op.castleHP))/20;let s=0;for(const r of RES)s+=(op.resources[r]||0)+(op.mines[r]||0);x[o+20]=s/30;x[o+21]=(me.castleHP-op.castleHP+(me.wallHP-op.wallHP)/2)/50}
/** Co hráče [p] čeká na začátku jeho příštího tahu: suroviny po dolech, blokádách a odebírání, změna hradu a hradeb, úprava útoků, zdražení, Pavoučí síť. */
function pristi(p,q){const au=p.auras||[],crown=(q.auras||[]).some(a=>a.kind==='CROWN'&&a.turnsLeft>0),bl=new Set(),r={MAGIC:0,ATTACK:0,STONES:0,CHAOS:0};let hrad=0,celkem=0,zed=0,bon=0,utok=0,cena=0,web=0,watch=0,hex=0;
 if(au.length){const m=E.mineBlockedTurns(p);for(const t in m)if(m[t]>0)bl.add(t)}
 for(const t of RES)r[t]=(p.resources[t]||0)+(bl.has(t)?0:p.mines[t]||0);for(const x of p.pendingResources||[])if(x.turnsLeft<=1)r[x.type]=(r[x.type]||0)+x.amount;
 for(const a of au){if(!(a.turnsLeft>0))continue;const n=a.turnsLeft,m=(a.amount||0)*(crown&&E.CURSE_AURAS.has(a.kind)?2:1);switch(a.kind){case'BLOOD_MOON':bon+=m;break;case'CRIPPLE':case'MUD':bon-=m;break;case'WEB':web=1;break;case'PRICE':cena+=m;break;
  case'BONFIRE':hrad+=m;celkem+=m*n;break;case'ALTAR':hrad+=m;zed+=m;celkem+=m*n;break;case'MASONS':zed+=m;break;case'SINKHOLE':zed-=m;break;case'PLAGUE':case'BLEED':case'POISON':case'LEECH':hrad-=m;celkem-=m*n;break;
  case'FORGE':r.ATTACK+=m;break;case'SHRINE':r.MAGIC+=m;break;case'QUARRY':r.STONES+=m;break;case'CAMP':case'LEGION':utok+=m;break;case'WATCH':watch+=m;break;case'HEX':hex+=m}}
 r.ATTACK=Math.max(0,r.ATTACK-watch-hex);r.STONES=Math.max(0,r.STONES-hex);if(utok)utok=Math.max(0,utok+bon);
 return{r,hrad,celkem,zed,bon,utok,cena,web,bloku:bl.size}}
/** Za kolik vlastních tahů hráče zabije Únava (balíček + rostoucí ztráty), když se nic nezmění. */
function unavaTahu(p,extra){let c=p.castleHP+extra,f=p.fatigue||0,n=p.deck.length;while(c>0&&n<99){f+=2;c-=f;n++}return n}
function blizko(me,op,x,o){const kon=[];[[me,op],[op,me]].forEach(([p,q],i)=>{const P=pristi(p,q),b=o+i*BL;x[b]=P.hrad/10;x[b+1]=P.celkem/20;x[b+2]=P.zed/10;x[b+3]=P.bon/6;x[b+4]=P.utok/10;x[b+5]=P.cena/2;x[b+6]=P.web;x[b+7]=P.bloku/2;
  for(let j=0;j<4;j++)x[b+8+j]=Math.min(30,P.r[RES[j]])/10;x[b+12]=p.castleHP+P.celkem<=0?1:0;let k=0;for(const a of p.auras||[])if(a.turnsLeft>0&&E.CURSE_AURAS.has(a.kind))k++;x[b+13]=k/3;
  if(p.fatigueOn){const n=unavaTahu(p,P.celkem);kon.push(n);x[b+14]=6/(n+3);x[b+15]=Math.max(0,6-p.deck.length)/6;x[b+16]=(p.fatigue||0)/10}});
 if(kon.length===2){x[o+2*BL]=1;const d=kon[1]-kon[0];x[o+2*BL+1]=Math.max(-6,Math.min(6,d))/6;x[o+2*BL+2]=(d>=0?1:-1)*4/(Math.min(...kon)+2)}}
module.exports={ST,features,F,D,N,NS,TIPS,SKRYTE,BLIZKO,PER,IDS,KINDS,pristi};

};
DEF["rada"]=(module,exports,require)=>{// „Rada“: rychlá síť, která opravuje AI ze hry (hra.js). Pro pozici a možný tah odhadne, o kolik se zvýší šance na výhru proti tahu AI ze hry.
// Učí se z dohrávání (dohra.js): node gen.js … dohra → train_rada.py. Vstup = stav (features.js + rozehraný tah) + popis tahu; jeden výpočet stavu pro všechny tahy.
const fs=require('fs'),S=require('./sim.js'),{features,D,F,N,NS,IDS,KINDS,ST}=require('./features.js');const {moves,O}=S,UNI=S.E.isUniqueDeck;const H0=require('./hra.js').tah;
const IX=Object.fromEntries(IDS.map((x,i)=>[x,i])),KX=Object.fromEntries(KINDS.map((k,i)=>[k,i])),K=KINDS.length,RES=['MAGIC','ATTACK','STONES','CHAOS'];
const EX=13,SLOT=3*N+6+3*K,MD=3*NS+3,bid=c=>{for(const b of[c.displayBaseId,c.baseId,String(c.id).split('_')[0]])if(b in IX)return b;return null};
/** Co features.js nevidí: rozehraný tah. */
function extra(g,s,x,o){const p=g.state[s];x[o]=g.discardUsedThisTurn[s]?1:0;x[o+1]=p.nextCardIsCombo?1:0;x[o+2]=p.cloneNextPlayed||0;x[o+3]=(p.attackCardsThisTurn||0)/3;x[o+4]=p.webbedTurn?1:0;x[o+5]=(p.drawCardOnPlay||[]).length;x[o+6]=(p.gainResourcePerCardPlayed||[]).length;x[o+7]=(p.gainCastlePerCardPlayed||[]).length;
 x[o+8]=((p.attackBonusTurn||0)-(p.damageMalusTurn||0))/6;x[o+9]=g.pendingDecision?1:0;let n=0;for(const c of p.hand)if(c.isXCost||(p.resources[c.costType]||0)>=(c.cost||0)+(c.costModifier||0))n++;x[o+10]=n/5;x[o+11]=g.fatigueOn||p.fatigueOn?1:0;x[o+12]=UNI(p)?1:0/* v lízacím balíčku nejsou dvě stejné karty (Poslední svého rodu) */}
/** Číslo tahu a jeho popis: [slot, d], d = vlastnosti karty zvlášť pro hrát / zahodit / vybrat, změna ceny, zbytek surovin, je to tah AI ze hry. */
function popis(g,s,m,ja){const d=new Float32Array(MD),p=g.state[s];d[MD-1]=ja?1:0;if(m[0]==='E')return[3*N,d];const t=m[0]==='P'?0:m[0]==='D'?1:2;let c=null;
 if(t<2)c=p.hand.find(c=>c.id===m[1]);else{const q=g.pendingDecision,id=m[1];if(id===null||id===undefined)return[3*N+5+3*K,d];c=(q&&q.options||[]).find(c=>c.id===id);const r=RES.indexOf(id);if(r>=0)return[3*N+1+r,d];
  const a=/^__(aura_opp|aura_me|cast)_(.+)$/.exec(String(id));if(a&&a[2] in KX)return[3*N+5+['aura_opp','aura_me','cast'].indexOf(a[1])*K+KX[a[2]],d]}
 const b=c&&bid(c);if(!b)return[3*N+5+3*K,d];const v=ST[b];for(let i=0;i<NS;i++)d[t*NS+i]=v[i];d[MD-3]=(c.costModifier||0)/2;d[MD-2]=Math.max(-1,((p.resources[c.costType]||0)-(c.cost||0)-(c.costModifier||0))/10);return[t*N+IX[b],d]}
/** Stejná karta = stejný tah. */
const klic=(g,s,m)=>{const k=m[0]==='R'?null:g.state[s].hand.find(x=>x.id===m[1]);return m[0]+(k?(k.baseId||k.id)+'/'+(k.costModifier||0):m[1])};
/** Možné tahy bez stejných karet; tah AI ze hry je vždy mezi nimi. */
function moznosti(g,side,muj){const kl=m=>m.join();let c=moves(g,side);if(!g.pendingDecision)c.push(['E']);if(!c.some(m=>kl(m)===kl(muj)))c.push(muj);const vid=new Set(),mj=klic(g,side,muj);
 return c.filter(m=>{const j=klic(g,side,m);if(j===mj)return kl(m)===kl(muj);if(vid.has(j))return false;vid.add(j);return true})}
function nacti(file){const j=typeof file==='string'?JSON.parse(fs.readFileSync(file,'utf8')):file,f=k=>j[k]instanceof Float32Array?j[k]:new Float32Array(Uint8Array.from(Buffer.from(j[k],'base64')).buffer);if(j.F!==F+EX||j.SLOT!==SLOT||j.MD!==MD)throw new Error('rada je pro jiné vstupy');
 const H=j.H1,L=j.H2,W1=f('W1'),b1=f('b1'),ES=f('ES'),EM=f('EM'),W2=f('W2'),b2=f('b2'),W3=f('W3'),x=new Float32Array(F+EX),h=new Float32Array(H),k=new Float32Array(L);
 /** Všechny tahy s hodnotou sítě: {c, z, p (popisy), i (který je tah AI ze hry), x (vstup stavu, přepisuje se)}. */
 const skore=(g,side)=>{const muj=H0(g,side),c=moznosti(g,side,muj);if(c.length<2)return{c:[muj],z:[0],p:[],i:0,x};features(g,side,x.subarray(0,F));extra(g,side,x,F);h.set(b1);for(let i=0,o=0;i<F+EX;i++,o+=H){const v=x[i];if(v!==0)for(let a=0;a<H;a+=4){h[a]+=v*W1[o+a];h[a+1]+=v*W1[o+a+1];h[a+2]+=v*W1[o+a+2];h[a+3]+=v*W1[o+a+3]}}
  const mk=muj.join(),Z=[],PP=[];let I=0;for(const m of c){const ja=m.join()===mk,pp=popis(g,side,m,ja),[s,d]=pp;PP.push(pp);k.set(b2);const di=[];for(let i=0;i<MD;i++)if(d[i]!==0)di.push(i);for(let a=0;a<H;a++){let v=h[a]+ES[s*H+a];for(const i of di)v+=d[i]*EM[i*H+a];if(v>0)for(let q=0,o=a*L;q<L;q++)k[q]+=v*W2[o+q]}
   let z=0;for(let q=0;q<L;q++)if(k[q]>0)z+=k[q]*W3[q];if(ja)I=Z.length;Z.push(z)}return{c,z:Z,p:PP,i:I,x}};
 /** Tah: AI ze hry, pokud síť nevidí tah lepší aspoň o [prah]. */
 const tah=(g,side,prah=.01)=>{const{c,z,i}=skore(g,side);let b=i;for(let j=0;j<c.length;j++)if(z[j]>z[b])b=j;return z[b]-z[i]>prah?c[b]:c[i]};tah.skore=skore;return tah}
module.exports={klic,nacti,extra,popis,moznosti,EX,SLOT,MD};

};
DEF["kritik"]=(module,exports,require)=>{// Odhad výsledku z pozice, když jsou vidět obě ruce (kritik z train_hry.py, VIDI=1). Jen pro rozdané světy v dohra.js, ne pro skutečnou hru: skutečnou ruku soupeře nikdo nezná.
// Vytvoření: python kritik_export.py <kritik_vidi.npz> <výstup.json>
const fs=require('fs'),{features,D,F,N}=require('./features.js'),R=require('./rada.js'),{O}=require('./sim.js');
function nacti(file){const j=typeof file==='string'?JSON.parse(fs.readFileSync(file,'utf8')):file,f=k=>j[k]instanceof Float32Array?j[k]:new Float32Array(Uint8Array.from(Buffer.from(j[k],'base64')).buffer),V1=f('V1'),c1=f('c1'),V2=f('V2'),c2=f('c2')[0],H=c1.length,I=F+R.EX+F;if(V1.length!==I*H)throw new Error('kritik je pro jiné vstupy');
 const x=new Float32Array(I),h=new Float32Array(H);
 return(g,side)=>{features(g,side,x.subarray(0,F));R.extra(g,side,x,F);features(g,O(side),x.subarray(F+R.EX));h.set(c1);for(let i=0,o=0;i<I;i++,o+=H){const v=x[i];if(v!==0)for(let a=0;a<H;a++)h[a]+=v*V1[o+a]}
  let z=c2;for(let a=0;a<H;a++)if(h[a]>0)z+=h[a]*V2[a];return 1/(1+Math.exp(-z))}}
module.exports={nacti};

};
DEF["vyhra"]=(module,exports,require)=>{'use strict';
// Jistá výhra v tomto tahu: dřív než Mistr začne dohrávat (dohra.js), projde kombinace karet a zahraje tu, která vyhraje ve všech zkoušených světech. Návrh Astra 6.3.

var S = require('./sim.js');
var K = require('./known.js');
var D = require('./deep.js');

function ted() {
  return typeof performance !== 'undefined' && performance.now
    ? performance.now() : Date.now();
}

// clone zapíná probe, který by zastavil přechod do dalšího tahu.
function kopie(g) {
  var x = S.clone(g);
  x.probe = false;
  x.over = false;
  x.onTurnEnd = null;
  return x;
}

// Bezpečná horní mez jen pro jednoduché pozice.
// Počítáme i nezaplatitelné karty, všechny odhozy a ignorujeme hradby.
function nedosahne(x, s) {
  var p = x.state[s], q = x.state[S.O(s)];

  // Složitější případy rozhodne simulace.
  if (!x.unava || !(x.turnNumber < 60) ||
      p.auras.length || q.auras.length ||
      p.drawCardOnPlay.length ||
      p.gainCastlePerCardPlayed.length ||
      (p.cardAttackBoost && Object.keys(p.cardAttackBoost).length) ||
      q.deck.some(function(c) {
        return (c.effects || []).some(function(f) {
          return f.type === 'TrapOnDraw';
        });
      })) return false;

  var dmg = 0, stavba = 0;
  var bonus = Math.max(0, p.attackBonusTurn || 0);

  for (var i = 0; i < p.hand.length; i++) {
    var c = p.hand[i];
    var fx = (c.effects || []).concat(c.discardEffects || []);

    for (var j = 0; j < fx.length; j++) {
      var f = fx[j];

      switch (f.type) {
        case 'AttackPlayer':
        case 'AttackCastle':
          dmg += Math.max(0, f.amount + bonus);
          break;

        case 'BuildCastle':
          stavba += Math.max(0, f.amount);
          break;

        case 'BuildWall':
        case 'AttackWall':
        case 'AddResource':
        case 'AddMine':
          break;

        default:
          // Neznámý nebo dynamický efekt odhad zakazuje.
          return false;
      }
    }
  }

  // Bez aur a pastí nejvýš běžný líz a quick_draw.
  var n = Math.max(0, 2 - q.deck.length);
  var unava = n * (q.fatigue || 0) + n * (n + 1);

  return q.castleHP > dmg + unava &&
         p.castleHP + stavba < x.winTarget[s];
}

// Stejná karta v různých světech může mít jiné instanční ID.
function moznosti(x, s) {
  var h = x.state[s].hand;
  var map = new Map();
  var list = S.moves(x, s);

  // moves samo konec tahu nenabízí.
  list.push(['E']);

  list.forEach(function(m) {
    var c = h.find(function(a) {
      return a.id === m[1];
    });

    var k = m[0] === 'E' ? 'E' : JSON.stringify([
      m[0],
      c.baseId || c.id,
      c.displayBaseId,
      c.costModifier || 0,
      c.cost,
      c.costType,
      !!c.isCombo,
      !!c.isXCost,
      c.effects,
      c.discardEffects
    ]);

    // Odhad slouží pouze k řazení, nikdy k vyřazení.
    var v = 0;
    var fx = c && (m[0] === 'P' ? c.effects : c.discardEffects);

    (fx || []).forEach(function(f) {
      switch (f.type) {
        case 'AttackCastle':
        case 'AttackPlayer':
        case 'StealCastle':
        case 'BuildCastle':
          v += f.amount || 0;
          break;

        case 'WallStrike':
          v += x.state[s].wallHP;
          break;
      }
    });

    map.set(k, {m:m, v:v});
  });

  return map;
}

// S.key nerozlišuje např. zdroj Klonu, sílu aur ani pořadí balíčku.
// Otiskujeme celý herní stav každého dosud nevyhraného světa.
function otisk(x) {
  return [
    x.state,
    x.actedThisTurn,
    x.skippedEmptyDeck,
    x.discardUsedThisTurn,
    x.quickDrawApplied,
    x.turnNumber,
    x.winTarget,
    x.unava
  ];
}

/**
 * První krok nejkratší nalezené výhry v tomto tahu.
 *
 * opt.svety  počet náhodných světů, výchozí 8
 * opt.ms     čas hledání, výchozí 300 ms
 * opt.uzlu   počet volání S.act, výchozí 12000
 * opt.H0     skutečná rozhodovací funkce z hra.js
 */
function vyhra(g, side, opt) {
  opt = opt || {};

  var konec = ted() + (opt.ms == null ? 300 : Number(opt.ms));
  var n = opt.svety == null ? 8 : Math.floor(opt.svety);
  var limit = opt.uzlu == null ? 12000 : Math.floor(opt.uzlu);

  if (!(n > 0 && isFinite(n) && limit > 0 && ted() < konec) ||
      g.phase !== 'playing' ||
      g.activeSide !== side ||
      g.pendingDecision ||
      g.over ||
      g._turnEnding) return null;

  var svety = [];
  var videne = new Set();
  var uzlu = 0;

  // Stejný postup jako v dohra.js, vždy bez spy.
  for (var i = 0; i < n; i++) {
    if (ted() >= konec) return null;

    var x = kopie(g);
    K.hide(x, side);
    S.C.shuffle(x.state[side].deck);
    D.deal(x, side, D.guess(g, side), new Map());

    // Stačí jediný svět, ve kterém výhra není možná.
    if (nedosahne(x, side)) return null;

    svety.push(x);
  }

  function proved(y, m) {
    if (uzlu >= limit || ted() >= konec) return false;
    uzlu++;
    return S.act(y, side, m);
  }

  // BFS po akcích Mistra. Odpovědi H0 jsou součástí karty.
  var rada = [{xs:svety, prvni:null}];

  for (var r = 0; r < rada.length; r++) {
    if (ted() >= konec || uzlu >= limit) return null;

    var a = rada[r];
    var volby = [];

    var mapy = a.xs.map(function(y) {
      return moznosti(y, side);
    });

    // Uvolni již prohledaný uzel.
    rada[r] = null;

    mapy[0].forEach(function(t, k) {
      volby.push({k:k, t:t});
    });

    volby.sort(function(b, c) {
      return c.t.v - b.t.v;
    });

    // Jedna společná akce ve všech zbývajících světech.
    dalsi:
    for (var j = 0; j < volby.length; j++) {
      var v = volby[j];
      var prvni = a.prvni || v.t.m;
      var zbyva = [];

      for (var w = 0; w < a.xs.length; w++) {
        if (ted() >= konec || uzlu >= limit) return null;

        var tah = mapy[w].get(v.k);

        // Karta chybí nebo ji v tomto světě nelze použít.
        if (!tah) continue dalsi;

        var y = kopie(a.xs[w]);

        if (!proved(y, tah.m)) continue dalsi;

        // Rozhoduje H0, včetně vícekrokové přeměny surovin.
        while (y.phase === 'playing' && y.pendingDecision) {
          if (y.activeSide !== side ||
              y.pendingDecision.side !== side ||
              typeof opt.H0 !== 'function' ||
              ted() >= konec ||
              uzlu >= limit) continue dalsi;

          var odp = opt.H0(y, side);

          if (!odp || odp[0] !== 'R' ||
              !proved(y, odp)) continue dalsi;
        }

        // Kontrola vítěze musí předcházet kontrole activeSide.
        // Při začátku soupeřova tahu už je activeSide změněná.
        if (y.phase === 'ended') {
          if (y.winner !== side) continue dalsi;

          // V tomto světě už další kroky nejsou potřeba.
        } else {
          // Soupeř nesmí dostat možnost zahrát kartu.
          if (tah.m[0] === 'E' ||
              y.phase !== 'playing' ||
              y.over ||
              y.activeSide !== side ||
              y.turnNumber !== g.turnNumber) continue dalsi;

          zbyva.push(y);
        }
      }

      if (ted() >= konec) return null;

      // Všechny světy skončily naší výhrou.
      if (!zbyva.length) return prvni;

      var klic = JSON.stringify(zbyva.map(otisk));

      if (videne.has(klic)) continue;

      videne.add(klic);
      rada.push({xs:zbyva, prvni:prvni});
    }
  }

  return null;
}

module.exports = { vyhra };

};
DEF["dohra"]=(module,exports,require)=>{// Hráč „dohrávání“: každý možný tah se mnohokrát dohraje až do konce hry AI ze hry (hra.js) za obě strany a porovná se s tahem,
// který by zahrála ona sama. Změní ho, jen když je jiný tah lepší o víc než [z] směrodatných chyb. Bez sítě, nezná předem žádný balíček.
// Všechny tahy se zkouší ve stejných světech (stejné karty soupeře i pořadí balíčků), porovnávají se tedy po dvojicích.
const S=require('./sim.js'),{clone,act,O,C}=S,D=require('./deep.js'),{hide}=require('./known.js'),H0=require('./hra.js').tah,P0={A:H0,B:H0},{moznosti}=require('./rada.js'),{vyhra}=require('./vyhra.js');
/** opt: rada (rychlá síť místo AI ze hry, viz rada.js), sims (nejvýš dohrání na tah), z (jistota), podvod (1 = vidí soupeřovu ruku; jen měření stropu),
 *  cas (nejvýš tolik ms na tah, pak rozhodne to, co stihl), rozh (1 = volby u rozhodovacích karet nechat na AI ze hry, tak to dělá aplikace),
 *  k (zkoušet jen k tahů, které rada cení nejvýš), kritik + kol (dohrát jen tolik kol a zbytek odhadnout, viz kritik.js) */
function dohraj(y,P,side,opt){if(!opt.kritik)return S.playOut(y,P);const cil=y.turnNumber+(opt.kol||2);let n=0;while(y.phase!=='ended'&&n++<1500){const s=y.activeSide;if(s===side&&y.turnNumber>=cil&&!y.pendingDecision)return opt.kritik(y,side);const m=P[s](y,s);if(!act(y,s,m))act(y,s,y.pendingDecision?['R',null]:['E'])}return y.winner}
/** Karta, která by teď jen zaplatila cenu a nic neudělala (Pohlcení hradeb bez hradeb). Zahrát ji má smysl jen s plnou rukou, kdy by jinak shořela líznutá karta.
 *  Zkouší se naostro na kopii: nezmění-li se nic kromě zaplacené ceny a samotné karty, je to marný tah. */
const otisk=(g,s)=>{const{resources,hand,discardPile,lastPlayedType,lastPlayedCard,...p}=g.state[s];return JSON.stringify([p,g.state[O(s)],g.phase,g.pendingDecision])},cenyRuky=(p,bez)=>p.hand.filter(c=>c.id!==bez).map(c=>c.id+'/'+(c.costModifier||0)+'/'+(c.displayBaseId||'')).join();
function marny(g,side,m){if(m[0]!=='P'||g.pendingDecision)return false;const p=g.state[side],k=p.hand.find(c=>c.id===m[1]);if(!k||!(k.effects||[]).length||p.hand.length>=(p.maxHandSize||7)&&p.deck.length)return false;
 // Výbuch krys by prozradil soupeřovu ruku; Klonu a útokům podle odhozu pomůže i karta bez účinku
 if(k.effects.some(f=>f.type==='ExplodeCards')||p.hand.some(c=>c!==k&&(c.effects||[]).some(f=>f.type==='Clone'||f.type==='AttackPerDiscard')))return false;
 const y=clone(g),q=()=>y.state[side];if(!act(y,side,m))return false;return otisk(y,side)===otisk(g,side)&&cenyRuky(q(),m[1])===cenyRuky(p,m[1])&&Object.keys(p.resources).every(t=>q().resources[t]<=p.resources[t])}
/** Vlastní tah a možnosti k dohrání bez marných tahů (opt.marne = 1 je nechá, jen pro srovnání). Vyřazují se před výběrem [k] tahů, ať nezaberou místo. */
function bezMarnych(g,side,muj,opt){const ok=m=>opt.marne||!marny(g,side,m);if(ok(muj))return[muj,vyber(g,side,muj,opt,ok)];
 if(opt.skore){const q=opt.skore(g,side);let b=-1;q.c.forEach((m,i)=>{if((b<0||q.z[i]>q.z[b])&&ok(m))b=i});if(b>=0)return[q.c[b],vyber(g,side,q.c[b],opt,ok)]}
 return[['E'],vyber(g,side,['E'],opt,ok)]}
function tah(g,side,opt){if(opt.rozh&&g.pendingDecision)return H0(g,side);const konec=opt.cas?performance.now()+opt.cas:Infinity;
 if(!opt.bezVyhry&&!g.pendingDecision){const v=vyhra(g,side,{H0,ms:opt.cas?600:300});if(v)return v}   // jistá výhra má přednost
 const H=opt.rada||H0,P=opt.rada?{A:H,B:H}:P0,kl=m=>m.join(),[muj,c]=bezMarnych(g,side,H(g,side),opt);
 if(c.length<2)return muj;const T=c.map(m=>({m,r:[],ja:kl(m)===kl(muj)})),zak=T.find(t=>t.ja);let zive=T,n=0;
 const svet=()=>{const y=clone(g);y.probe=false;y.over=false;y.onTurnEnd=null;hide(y,side);C.shuffle(y.state[side].deck);D.deal(y,side,opt.podvod?D.spy(g,side,opt.podvod):D.guess(g,side),new Map());return y};
 for(let kolo=0;n<opt.sims;kolo++){let k=Math.min(opt.sims-n,Math.max(opt.min||16,n)),stop=false;for(let i=0;i<k;i++){if(n+i>=8&&performance.now()>konec){k=i;stop=true;break}const w=svet();for(const t of zive){const y=clone(w);y.probe=false;y.over=false;y.onTurnEnd=null;if(!act(y,side,t.m)){t.r.push(-1);continue}const v=y.phase==='ended'?y.winner:dohraj(y,P,side,opt);t.r.push(typeof v==='number'?v:v===side?1:v===O(side)?0:.5)}}
  n+=k;for(const t of T)if(t.r.length===n&&!t.ja){const d=t.r.map((x,i)=>x-zak.r[i]),a=d.reduce((x,y)=>x+y,0)/n;t.d=a;t.e=Math.sqrt((d.reduce((x,y)=>x+(y-a)**2,0)+(opt.kritik?.05:1))/n/n)}
  const max=Math.max(0,...zive.filter(t=>!t.ja).map(t=>t.d));zive=zive.filter(t=>t.ja||t.d+1.5*t.e>=max&&t.d+t.e*2>0);if(stop||zive.length<2)break}
 if(opt.vypis)opt.vypis.push(...T.map(t=>({m:t.m,ja:t.ja,d:t.ja?0:t.d,p:t.r.reduce((x,y)=>x+y,0)/t.r.length,n:t.r.length})).sort((a,b)=>b.p-a.p));
 const b=zive.filter(t=>!t.ja).sort((a,b)=>b.d-a.d)[0];return b&&b.d>(opt.z??1)*b.e?b.m:muj}
/** Možné tahy; s opt.k jen ty, které rada cení nejvýš (její vlastní tah vždy). */
function vyber(g,side,muj,opt,ok){const kl=m=>m.join();if(!opt.k||!opt.skore)return moznosti(g,side,muj).filter(ok);const q=opt.skore(g,side),o=q.c.map((m,i)=>[m,q.z[i]]).sort((a,b)=>b[1]-a[1]).map(x=>x[0]);const v=[];for(const m of o){if(v.length>=opt.k)break;if(ok(m))v.push(m)}if(!v.some(m=>kl(m)===kl(muj)))v.push(muj);return v}
module.exports={tah};

};
DEF["most_app"]=(module,exports,require)=>{// Most mezi aplikací a hráčem dohra.js: běží uvnitř skrytého WebView (balí ho telefon.js), volá ho AiSearch.kt.
// AI.tah(stav) → {t:'P'|'D'|'E', id, ms, n}. Volby u rozhodovacích karet řeší aplikace sama (AiDecisions.kt).
const S=require('./sim.js'),{Sim,E,C}=S,RADA=require('./rada.js'),KRITIK=require('./kritik.js'),D=require('./dohra.js');
const sit=j=>{const o={};for(const[k,v]of Object.entries(j)){if(!v||!v.f16){o[k]=v;continue}const b=Uint8Array.from(atob(v.f16),c=>c.charCodeAt(0)),u=new Uint16Array(b.buffer),f=new Float32Array(u.length);
 for(let i=0;i<u.length;i++){const x=u[i],e=x>>10&31,m=x&1023,z=x&32768?-1:1;f[i]=z*(e===0?m*2**-24:(1+m/1024)*2**(e-15))}o[k]=f}return o};
let opt=null;const priprav=()=>{if(!opt){const r=RADA.nacti(sit(window.SITE.rada));opt={sims:256,z:1,k:4,kol:1,rozh:1,rada:(g,s)=>r(g,s),skore:r.skore,kritik:KRITIK.nacti(sit(window.SITE.kritik))}}return opt};
/** Karta z aplikace: b = základní id, i = id v ruce, m = úprava ceny, g = vytvořená během hry, s = podoba Měňavce. */
function karta(k){const t=C.CARD_MAP.get(k.s||k.b);if(!t)return null;const c={...t,id:k.i,baseId:k.b,costModifier:k.m||0};if(k.g)c.isGenerated=true;if(k.s){c.displayBaseId=k.s;c.morphKind='shape'}return c}
const karty=l=>(l||[]).map(karta).filter(Boolean);
function hrac(p){return{castleHP:p.hrad,wallHP:p.zed,maxWall:p.maxZed,startCastle:p.hradStart,startWall:p.zedStart,resources:{MAGIC:0,ATTACK:0,STONES:0,CHAOS:0,...p.sur},mines:{...p.doly},pendingResources:(p.ceka||[]).map(x=>({type:x.t,amount:x.a,turnsLeft:x.n})),deck:karty(p.balicek),hand:karty(p.ruka),discardPile:karty(p.odhoz),
 lastPlayedType:p.typ||null,lastPlayedCard:p.posledni?karta(p.posledni):null,maxHandSize:p.maxRuka||7,drawCardOnPlay:p.liz||[],gainResourcePerCardPlayed:(p.zisk||[]).map(x=>({resType:x.t,amount:x.a,cardType:x.c||null})),gainCastlePerCardPlayed:(p.stavba||[]).map(x=>({amount:x.a,cardType:x.c||null})),
 cloneNextPlayed:p.klon||0,attackCardsThisTurn:p.utoku||0,nextCardIsCombo:!!p.kombo,auras:(p.aury||[]).map(a=>({kind:a.k,turnsLeft:a.n,amount:a.a})),attackBonusTurn:p.bonus||0,damageMalusTurn:p.malus||0,webbedTurn:!!p.sit,gateFired:!!p.brana,cardAttackBoost:p.posil||{},fatigueOn:!!p.unava,fatigue:p.unavaKolik||0}}
/** A = hráč, B = AI na tahu. */
function hra(j){const g=new Sim('app',null,'A',null,'B',null,null,null,j.super?'super_random':'normal',[],[]);g.state={A:hrac(j.hrac),B:hrac(j.ai)};g.phase='playing';g.activeSide='B';g.turnNumber=Math.max(1,j.kolo);g.winTarget={A:j.cilHrac,B:j.cilAi};
 g.unava=!!j.ai.unava;g.returned={A:[],B:karty(j.vraceno)};g.discardUsedThisTurn={A:false,B:!!j.zahozeno};g.actedThisTurn={A:false,B:!!j.hral};g.skippedEmptyDeck={A:!!j.pasoval,B:false};g.pendingDecision=null;return g}
function tah(j){const t0=performance.now(),g=hra(j),v=[],m=D.tah(g,'B',{...priprav(),cas:j.cas||0,vypis:v});return{t:m[0],id:m[1]||null,ms:Math.round(performance.now()-t0),n:v.length?Math.max(...v.map(x=>x.n)):0}}
module.exports={priprav:()=>{priprav();return window.SITE.verze},tah,hra,S,test:pocet=>zkouska(pocet)};
/** Měření rychlosti: AI hraje obě strany super náhodné hry, vrátí časy jednotlivých tahů v ms. */
function zkouska(pocet){priprav();const l=[];while(l.length<pocet){const g=S.newGame(null,null,'super_random');let n=0;while(g.phase!=='ended'&&l.length<pocet&&n++<400){const s=g.activeSide,r=!g.pendingDecision,t=performance.now(),m=D.tah(g,s,opt),d=performance.now()-t;if(r)l.push(+d.toFixed(1));if(!S.act(g,s,m))S.act(g,s,g.pendingDecision?['R',null]:['E'])}}return l}

};
window.AI=req('most_app')})();

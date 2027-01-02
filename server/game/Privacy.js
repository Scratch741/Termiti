'use strict';
/**
 * Veřejná stránka /soukromi: jaké údaje hra a server ukládají (česky a anglicky). Odkaz na ni chce Google Play
 * i souhlasová obrazovka zálohy na Google Drive. Bez vyplněného kontaktu se stránka neukazuje.
 * Když se změní, co nebo jak dlouho server ukládá (Chat.js, GameLogger.js, zaloha.sh…), změň i tenhle text a datum.
 */
const { esc, page, slab } = require('./Web');

const CONTACT = process.env.PRIVACY_CONTACT || '';   // e-mail pro dotazy a žádosti o smazání
const UPDATED = ['1. 1. 2027', '1 January 2027'];

const list = a => `<ul>${a.map(x => `<li>${x}</li>`).join('')}</ul>`;

function buildPrivacyHtml(contact = CONTACT) {
  if (!contact) return null;
  const mail = `<a href="mailto:${esc(contact)}">${esc(contact)}</a>`;
  const cs = slab('Co se ukládá na serveru', list([
      '<b>ID hráče ze služby Google Play Hry.</b> Poznáme podle něj tvůj účet. Jméno, e-mail ani heslo ke Google účtu nedostáváme.',
      '<b>Herní profil:</b> přezdívka, číselný kód, obrázek, úroveň, hodnocení, výhry a prohry, čas posledního připojení. Přezdívku, kód, obrázek a výsledky vidí ostatní hráči, hodnocení je i ve veřejném žebříčku.',
      '<b>Přátelé:</b> seznam přátel, žádostí a zablokovaných hráčů.',
      '<b>Zprávy mezi přáteli:</b> nejdéle 30 dní. Nejsou koncově šifrované. Když někdo rozhovor nahlásí, správce si ho přečte a uloží se nejdéle na 90 dní.',
      '<b>Záznamy online zápasů:</b> balíčky, zahrané karty, přezdívky a ID hráčů, 14 dní.',
      '<b>Hlášení o pádu aplikace:</b> model zařízení, verze Androidu a hry a popis chyby. Drží se jen posledních 500.',
      '<b>Zákazy hraní:</b> ID účtu, důvod a délka zákazu. U nevhodné přezdívky i varování s původním jménem.',
      '<b>IP adresa:</b> server ji používá k ochraně před zahlcením. Do provozního záznamu se zapíše, jen když někdo limit překročí.',
    ])) + slab('Co zůstává u tebe', '<p>Balíčky, karty a postup v kampani jsou uložené v zařízení. Hra je také ukládá do tvého účtu ve službě Google Play Hry, aby šly obnovit na novém zařízení.</p>')
    + slab('K čemu údaje slouží', '<p>K provozu online hry, k hodnocení, k ochraně před podváděním a obtěžováním a k opravám chyb. Údaje neprodáváme a hra neobsahuje reklamy ani sledovací nástroje.</p>')
    + slab('Kde údaje jsou', '<p>Na našich serverech u společnosti Oracle. Jednou denně se zašifrovaná záloha nahraje na Google Drive autora hry, kde zůstane 30 dní. Aplikace „Darkmage backup“ slouží jen k tomuto nahrávání a na disku vidí pouze soubory, které sama vytvořila.</p>')
    + slab('Smazání a dotazy', `<p>Napiš na ${mail} a uveď svůj číselný kód z profilu (například #4821). Účet a údaje k němu smažeme do 30 dnů, ze záloh zmizí nejpozději za dalších 30 dní.</p>`);
  const en = slab('What the server stores', list([
      '<b>Your Google Play Games player ID.</b> It identifies your account. We do not receive your name, e-mail or Google password.',
      '<b>Game profile:</b> nickname, number code, picture, level, rating, wins and losses, time of the last connection. Other players can see your nickname, code, picture and results; the rating is also in the public leaderboard.',
      '<b>Friends:</b> your friends, requests and blocked players.',
      '<b>Messages between friends:</b> for at most 30 days. They are not end-to-end encrypted. If someone reports a conversation, the administrator reads it and it is kept for at most 90 days.',
      '<b>Records of online matches:</b> decks, cards played, nicknames and player IDs, 14 days.',
      '<b>Crash reports:</b> device model, Android and game version and a description of the error. Only the latest 500 are kept.',
      '<b>Bans:</b> account ID, reason and length. For an inappropriate nickname also the warning with the original name.',
      '<b>IP address:</b> used to protect the server from overload. It is written to the server log only when someone exceeds a limit.',
    ])) + slab('What stays with you', '<p>Decks, cards and campaign progress are stored on your device. The game also saves them to your Google Play Games account so that they can be restored on a new device.</p>')
    + slab('What the data is for', '<p>Running the online game, ratings, protection against cheating and harassment, and fixing errors. We do not sell data and the game contains no ads or tracking tools.</p>')
    + slab('Where the data is', '<p>On our servers at Oracle. Once a day an encrypted backup is uploaded to the Google Drive of the game’s author and kept for 30 days. The app “Darkmage backup” is used only for this upload and can see only the files it created itself.</p>')
    + slab('Deletion and questions', `<p>Write to ${mail} and include the number code from your profile (for example #4821). We delete the account and its data within 30 days; backups expire within another 30 days.</p>`);
  return page({ title: 'ochrana soukromí', here: '/soukromi', body: `<style>li{margin:0 0 8px}ul{margin:0;padding-left:20px}</style>
    <h1>Ochrana soukromí</h1><p class="status"><span class="muted">Platí od ${UPDATED[0]} · <a href="#en">English</a></span></p>${cs}
    <div lang="en" id="en"><h1>Privacy policy</h1><p class="status"><span class="muted">Effective ${UPDATED[1]}</span></p>${en}</div>` });
}

module.exports = { buildPrivacyHtml };

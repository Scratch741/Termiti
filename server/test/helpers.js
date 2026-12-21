'use strict';
/**
 * Testy běží nad KOPIÍ serveru v dočasné složce: moduly si ukládají hodnocení, bany a logy
 * do data/ a logs/ vedle sebe, takže nad originálem by testy psaly do ostrých dat.
 */
const fs   = require('fs');
const os   = require('os');
const path = require('path');

const SRC = path.join(__dirname, '..');

function copyServer() {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'termiti-test-'));
  fs.cpSync(path.join(SRC, 'game'), path.join(dir, 'game'), { recursive: true });
  for (const f of ['server.js', 'package.json']) fs.copyFileSync(path.join(SRC, f), path.join(dir, f));
  return dir;
}

function removeCopy(dir) { fs.rmSync(dir, { recursive: true, force: true, maxRetries: 5, retryDelay: 100 }); }

module.exports = { SRC, copyServer, removeCopy };

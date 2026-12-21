'use strict';
/** Soubory odvozené z cards.js musí odpovídat zdroji. Mimo repozitář (nasazený server) se přeskočí. */
const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs     = require('fs');
const path   = require('path');
const { ALL_CARDS } = require('../game/cards');

const read = f => JSON.parse(fs.readFileSync(f, 'utf8'));
const CLIENT = path.join(__dirname, '..', '..', 'app', 'src', 'main', 'assets', 'cards.json');

test('cards.json v aplikaci odpovídá cards.js', { skip: !fs.existsSync(CLIENT) }, () => {
  assert.deepEqual(read(CLIENT), JSON.parse(JSON.stringify(ALL_CARDS)));
});

test('card_data.json (přehrávač záznamů) odpovídá cards.js – jinak node tools/regen_card_data.js', () => {
  const data = read(path.join(__dirname, '..', 'game', 'card_data.json'));
  const wrong = ALL_CARDS.filter(c => ['name', 'cost', 'costType', 'rarity'].some(k => (data[c.id] || {})[k] !== c[k]));
  assert.deepEqual(wrong.map(c => `${c.id} ${c.name}`), []);
});

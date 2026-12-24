"""Zvuk začátku tahu (roh, gong a zvon) a tlačítka „Ukončit tah“ (kámen a petlice) ze Stable Audio 3 vrstev
(tools/sa3_gen.py tools/zvuky_batches/tah.json → design/zvuky_dalsi/tah) + zvuků efektů fxs_*.
Samotný hluboký úder zvonu (zacatek_v*) má těžiště kolem 100 Hz, v reproduktoru telefonu by nebyl slyšet.
Varianty vybrány podle rozboru, poslechem neověřeno. Spouštět z kořene repa."""
import os
src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'zvuk_karty_mezery.py'), encoding='utf-8').read()
exec(src.split("\nmake('")[0])          # load(), make(), X()
D = 'design/zvuky_dalsi/tah/'
make('turn_start', 1.6, [(D + 'zacatek_roh_v3.wav', 0, 1, 1.15, 0), (X('zvon'), .02, .55, 1, .1), (X('zare'), .1, .3, 1, -.15)], fade=.6, db=-16)
make('turn_end', .5, [(D + 'konec_v2.wav', 0, 1, .95, 0), (X('kamen'), .03, .45, 1, 0)], fade=.2, db=-17)

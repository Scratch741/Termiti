"""Zvuky pavoučích karet (Obří pavouk, Pavoučí síť) ze Stable Audio 3 vrstev
(tools/sa3_gen.py tools/zvuky_batches/pavouci.json → design/zvuky_dalsi/karty_pavouci) + zvuků efektů fxs_*.
Varianty vybrány podle rozboru, poslechem neověřeno. Spouštět z kořene repa."""
import os, re
src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'zvuk_karty_mezery.py'), encoding='utf-8').read()
exec(src.split("\nmake('")[0])          # load(), make(), X()
D = 'design/zvuky_dalsi/karty_pavouci/'
# sestup po vlákně (nohy), kousnutí v 0,69 s efektu, syčení; druhé kousnutí přidává efekt (FxSnd)
make('obri_pavouk', 1.9, [(D + 'pavouk_nohy_v2.wav', 0, .7, 1.15, 0), (D + 'pavouk_syceni_v3.wav', .5, 1, .9, .1)], fade=.5)
make('pavouci_sit', 1.3, [(D + 'sit_vrh_v3.wav', 0, 1, 1, 0), (X('svist'), .05, .45, 1, -.2)], fade=.4)

"""Zvuky běžných kleteb (Otrávený šíp, Rozbahněná cesta): vrstvy ze Stable Audio 3 (design/zvuky_dalsi/karty_kletby_2312)
+ zvuky efektů fxs_*. Varianty vybrány podle tvaru vlny, poslechem neověřeno. Spouštět z kořene repa."""

src = open('tools/zvuk_karty_mezery.py', encoding='utf8').read()
exec(src[:src.index("make('stavbyvedouci'")])   # load(), make(), X()
D = 'design/zvuky_dalsi/karty_kletby_2312/'
make('otraveny_sip', 1.5, [(X('sip'), 0, .5, 1, -.1), (D + 'otraveny_sip_v1.wav', .32, 1, 1, .1), (D + 'jed_syceni_v3.wav', .42, .45, .85, .15)], fade=.4)
make('rozbahnena_cesta', 1.7, [(D + 'rozbahnena_cesta_v2.wav', 0, 1, 1, 0), (X('tezky'), .05, .35, 1, -.2), (X('voda'), .3, .3, 1, .2)], fade=.45)

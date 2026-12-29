"""Zapíše výběr variant (klíč=číslo …) do tools/art_batches/revize/vyber.json a nasadí je do drawable.  python -X utf8 tools/revize_nasad.py sc_kral_1=1 sc_kral_2=2"""
import sys, os, json
sys.path.insert(0, 'tools'); import kampan_nasad as N
P = 'tools/art_batches/revize/vyber.json'; V = json.load(open(P, encoding='utf-8'))
nove = {k: int(v) for k, v in (a.split('=') for a in sys.argv[1:] if '=' in a)} or V
for k, v in nove.items(): N.uloz(f'{N.G}/revize/{k}_v{v}.png', k)
json.dump({**V, **nove}, open(P, 'w', encoding='utf-8'), indent=1)

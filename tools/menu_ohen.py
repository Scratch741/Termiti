"""Oheň loučí na bojišti (TorchFlame.kt, CastleTorches.kt). Spouštět z kořene repa. Koše v menu mají vlastní: tools/menu_scena.py.

Oheň počítá tools/avatar_ohen.py (stoupající horký plyn, smyčka 64 snímků). Výstup: menu_ohen.webp = mřížka 8×8 snímků 168×224.
"""
import os, sys, runpy
sys.argv, arg = [sys.argv[0], '', 'poly'], sys.argv[1:]      # z avatar_ohen jen funkce, nic nepřegenerovat
A = None
src_ = open('tools/avatar_ohen.py', encoding='utf-8').read().split("\nco = sys.argv")[0]
exec(src_)
W, H = 168, 224
z = poly([(30, 214), (52, 200), (84, 196), (116, 200), (138, 214), (120, 226), (48, 226)], 5, W, H + 20)[:H]
T = ohen(W, H, z, 1.12, .80, 21)
o = np.zeros((H * 8, W * 8, 4), 'float32'); m = okraj(W, H) * (1 - r_(np.arange(H)[:, None] + 0., H - 14, H))
for i, t in enumerate(T):
    y, x = i // 8 * H, i % 8 * W; o[y:y + H, x:x + W, :3] = barva(t * 1.04); o[y:y + H, x:x + W, 3] = hladce(t, .09, .23) * m
uloz(o[..., :3], o[..., 3], 'menu_ohen.webp')

"""Obří pavouk (fx_pavouk.webp): čistý okraj a zesvětlení. python tools/fx_pavouk.py <vyříznutý.png> <výstup.webp>"""
import sys
import numpy as np
from PIL import Image, ImageFilter
im = Image.open(sys.argv[1]).convert('RGBA')
a = im.getchannel('A').filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(.7))
A = np.asarray(a, float) / 255
A = np.clip((A - .15) / .8, 0, 1)
rgb = np.asarray(im.convert('RGB'), float)
# barva okraje se bere z plné části těla, ne ze zbytků pozadí
core = (np.asarray(im.getchannel('A')) > 250).astype(float)
core = np.asarray(Image.fromarray((core * 255).astype('uint8')).filter(ImageFilter.MinFilter(5)), float) / 255
blur = lambda x: np.asarray(Image.fromarray(np.clip(x, 0, 255).astype('uint8')).filter(ImageFilter.GaussianBlur(4)), float)
w = blur(core * 255) / 255; fill = np.stack([blur(rgb[..., i] * core) / np.maximum(w, 1e-3) for i in range(3)], -1)
k = core[..., None]; ok = (w > .02)[..., None]
rgb = np.where((k > .5) | ~ok, rgb, fill)
# Tmavá srst musí být na nočním bojišti čitelná: zesvětlit, nejvíc tenké nohy (daleko od plného těla)
body = np.asarray(im.getchannel('A').resize((128, 128)).filter(ImageFilter.MinFilter(9)).filter(ImageFilter.MaxFilter(9)).filter(ImageFilter.GaussianBlur(3)).resize(im.size), float)[..., None] / 255
rgb = 255 * (np.clip(rgb, 0, 255) / 255) ** (.72 * body + .56 * (1 - body))
rgb = rgb * 1.08 + np.array([10, 7, 5]) * (1 - body)
out = Image.fromarray(np.dstack([np.clip(rgb, 0, 255), A * 255]).astype('uint8'), 'RGBA')
out = out.crop(out.getchannel('A').point(lambda v: 255 if v > 8 else 0).getbbox())
out = out.resize((round(out.width * 600 / out.height), 600), Image.LANCZOS)
out.save(sys.argv[2], quality=92, method=6); print(out.size)

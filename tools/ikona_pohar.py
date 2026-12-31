"""Ikona poháru (vítězství): bronzová malba z ComfyUI (krea + darkmage, seed 886475148843) přebarvená na zlato jako star_icon.
python tools/ikona_pohar.py <trophy_icon_v1.png> → drawable/trophy_icon.webp"""
import sys, numpy as np
from PIL import Image, ImageFilter
a = np.asarray(Image.open(sys.argv[1]).convert('RGBA')).astype(float).copy(); a[..., 3] = np.clip((a[..., 3]-110)*1.76, 0, 255)
im = Image.fromarray(a.astype('uint8')); im = im.crop(im.getchannel('A').point(lambda v: 255*(v > 60)).getbbox())
z = 244/max(im.size); im = im.resize((round(im.width*z), round(im.height*z)), Image.LANCZOS); a = np.asarray(im).astype(float).copy(); m = a[..., 3] > 200
l = a[..., :3].max(-1); s = np.asarray(Image.fromarray(l.astype('uint8')).filter(ImageFilter.GaussianBlur(3))).astype(float); l = l*.5+s*.5   # klidnější malba
lo, hi = np.percentile(l[m], (3, 98)); q = np.clip((l-lo)/(hi-lo), 0, 1)**.5
x = (0, .22, .5, .78, 1); g = np.stack([np.interp(q, x, c) for c in ((38, 104, 196, 246, 255), (20, 58, 130, 196, 246), (10, 16, 32, 78, 196))], -1)
e = np.asarray(im.getchannel('A').point(lambda v: 255*(v > 200)).filter(ImageFilter.MinFilter(5)).filter(ImageFilter.GaussianBlur(.8))).astype(float)[..., None]/255
a[..., :3] = g*e+np.array((34, 18, 8))*(1-e)   # tmavý obrys místo světlého lemu
im = Image.fromarray(np.clip(a, 0, 255).astype('uint8')).filter(ImageFilter.UnsharpMask(1.5, 60, 2))
o = Image.new('RGBA', (256, 256)); o.paste(im, ((256-im.width)//2, (256-im.height)//2)); o.save('app/src/main/res/drawable-nodpi/trophy_icon.webp', lossless=True); print(im.size)

"""Náhled praporů na hradech: body z tools/castle_banners.json na plátně stavu 0.

  python tools/castle_banners.py [prapor] → design/hrad_prapory/nahled_<n>.jpg
  python tools/castle_banners.py build    → app/.../CastleBannerData.kt (neupravovat ručně)
Šířka praporu je u každého bodu (výška = 2× šířka), stejně jako CastleBanners.kt.
"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import castle_damage as cd
from PIL import Image, ImageDraw, ImageFont

A = {k: v for k, v in json.load(open('tools/castle_banners.json', encoding='utf-8')).items() if not k.startswith('_')}


def compose(im, pts, b):
    """Nakreslí prapory (obrázek b) do plátna 768 im podle bodů [u, v, sklon, šířka]."""
    for u, v, sk, bw in pts:
        bh = round(2 * bw * 768); w = round(bw * 768 * (1 - 0.7 * abs(sk))); bb = b.resize((w, bh), Image.LANCZOS)
        pad = round(abs(sk) * w) + 1; off = pad if sk < 0 else 0
        # zkosení: horní i dolní okraj klesá o sk na jednotku šířky (zdrojové y = y − sk·x − off)
        sh = bb.transform((w, bh + pad), Image.AFFINE, (1, 0, 0, -sk, 1, -off), Image.BICUBIC)
        im.alpha_composite(sh, (round(u * 768 - w / 2), round(v * 768 - off - sk * w / 2)))


def main(skin='banner_red', grid=''):
    b = Image.open(f'app/src/main/res/drawable-nodpi/arena_{skin}.webp').convert('RGBA')
    F = ImageFont.truetype('arial.ttf', 22)
    os.makedirs('design/hrad_prapory', exist_ok=True)
    ids = list(A); per = 4 if grid else 8; N = 640 if grid else 384
    for pg in range(0, len(ids), per):
        o = Image.new('RGB', ((2 if grid else 4) * N, 2 * N), (70, 66, 70)); d = ImageDraw.Draw(o)
        for k, i in enumerate(ids[pg:pg + per]):
            im, _ = cd.canvas(f'{cd.D}/{i}.webp')
            compose(im, A[i], b)
            if grid:
                g = Image.new('RGBA', (768, 768), (90, 90, 90, 255)); g.alpha_composite(im); im = g; dg = ImageDraw.Draw(im)
                for q in range(0, 41):
                    c = q / 40 * 768; major = q % 4 == 0
                    dg.line([(c, 0), (c, 768)], fill=(255, 255, 0) if major else (120, 120, 60)); dg.line([(0, c), (768, c)], fill=(0, 230, 230) if major else (60, 120, 120))
                    if major: dg.text((c + 2, 2), f'{q/40:.1f}', fill='yellow', font=F); dg.text((2, c + 2), f'{q/40:.1f}', fill='cyan', font=F)
            t = im.crop((96, 0, 672, 768)).resize((N * 576 // 768, N))
            cols = 2 if grid else 4
            o.paste(t, ((k % cols) * N + (N - t.width) // 2, (k // cols) * N), t)
            d.text(((k % cols) * N + 30, (k // cols) * N + 24), i, fill='white', font=F)
        nm = f'design/hrad_prapory/{"mrizka" if grid else "nahled"}_{pg // per + 1}.jpg'
        o.save(nm, quality=88); print(nm)


def build():
    k = ['package com.example.termiti', '', '// Generuje tools/castle_banners.py build z tools/castle_banners.json – neupravovat ručně.', '',
         '/** Prapor na hradu: horní střed (u, v) v plátně stavu poškození, sklon stěny (pokles na jednotku šířky), šířka (zlomek plátna, výška = 2×). */',
         'internal class CastleBannerSpot(val u: Float, val v: Float, val slope: Float, val w: Float)', '',
         'internal val CASTLE_BANNERS: Map<Int, List<CastleBannerSpot>> = mapOf(']
    for i, pts in A.items():
        k.append(f'    R.drawable.{i} to listOf(' + ', '.join(f'CastleBannerSpot({u:.3f}f, {v:.3f}f, {sk:.3f}f, {w:.3f}f)' for u, v, sk, w in pts) + '),')
    k += [')']
    open('app/src/main/java/com/example/termiti/CastleBannerData.kt', 'w', encoding='utf-8', newline='\n').write('\n'.join(k) + '\n')


if __name__ == '__main__':
    if sys.argv[1:2] == ['build']: build()
    else: main(*sys.argv[1:])

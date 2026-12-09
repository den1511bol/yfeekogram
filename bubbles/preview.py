#!/usr/bin/env python3
# Приблизительный предпросмотр скина без телефона (форма и цвета, без шрифтов Telegram).
# Использование: python3 bubbles/preview.py папка_скина [выход.png]
# Разработчик: @yfeeeee
import json, sys, os
from PIL import Image, ImageDraw, ImageFilter, ImageFont


def col(s, d=(0, 0, 0, 255)):
    if not s:
        return d
    s = s.lstrip('#')
    if len(s) == 6:
        return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4)) + (255,)
    if len(s) == 8:
        return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4, 6))
    return d


def grad(size, colors, angle):
    w, h = size
    img = Image.new('RGBA', size)
    px = img.load()
    import math
    a = math.radians(angle)
    dx, dy = math.cos(a), math.sin(a)
    mn = min(0, dx * w) + min(0, dy * h)
    mx = max(0, dx * w) + max(0, dy * h)
    span = (mx - mn) or 1
    cs = [col(c) for c in colors]
    for y in range(h):
        for x in range(w):
            t = ((x * dx + y * dy) - mn) / span
            t = min(1, max(0, t)) * (len(cs) - 1)
            i = min(int(t), len(cs) - 2)
            f = t - i
            px[x, y] = tuple(int(cs[i][k] * (1 - f) + cs[i + 1][k] * f) for k in range(4))
    return img


def bubble(layer, folder, size, scale=3):
    w, h = size[0] * scale, size[1] * scale
    rad = (layer.get('radius', {}).get('big', 12)) * scale
    near = (layer.get('radius', {}).get('near', 4)) * scale
    pad = 14 * scale
    canvas = Image.new('RGBA', (w + pad * 2, h + pad * 2), (0, 0, 0, 0))
    mask = Image.new('L', (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, h - 1), rad, fill=255)
    body = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    f = layer.get('fill')
    if f:
        cs = f.get('colors', ['#000000'])
        body = grad((w, h), cs, f.get('angle', 90)) if len(cs) > 1 else Image.new('RGBA', (w, h), col(cs[0]))
    im = layer.get('image')
    if im and os.path.exists(os.path.join(folder, im.get('file', ''))):
        src = Image.open(os.path.join(folder, im['file'])).convert('RGBA')
        if im.get('mode', 'cover') == 'cover':
            k = max(w / src.width, h / src.height)
            src = src.resize((int(src.width * k) + 1, int(src.height * k) + 1))
            src = src.crop(((src.width - w) // 2, (src.height - h) // 2, (src.width - w) // 2 + w, (src.height - h) // 2 + h))
        else:
            src = src.resize((w, h))
        al = im.get('alpha', 1)
        src.putalpha(src.getchannel('A').point(lambda v: int(v * al)))
        body.alpha_composite(src)
    g = layer.get('glow')
    if g:
        gl = Image.new('RGBA', canvas.size, (0, 0, 0, 0))
        m2 = Image.new('L', canvas.size, 0)
        ImageDraw.Draw(m2).rounded_rectangle((pad, pad, pad + w, pad + h), rad, fill=255)
        m2 = m2.filter(ImageFilter.MaxFilter(3)).filter(ImageFilter.GaussianBlur(g.get('width', 4) * scale / 1.5))
        c = col(g.get('color', '#ffffff55'))
        gl.paste(Image.new('RGBA', canvas.size, c), (0, 0), m2)
        canvas.alpha_composite(gl)
    canvas.paste(body, (pad, pad), mask)
    b = layer.get('border')
    if b and b.get('width', 0) > 0:
        bw = int(b['width'] * scale)
        cs = b.get('colors', ['#ffffff'])
        bimg = grad((w, h), cs, b.get('angle', 45)) if len(cs) > 1 else Image.new('RGBA', (w, h), col(cs[0]))
        ring = Image.new('L', (w, h), 0)
        d = ImageDraw.Draw(ring)
        d.rounded_rectangle((0, 0, w - 1, h - 1), rad, fill=255)
        d.rounded_rectangle((bw, bw, w - 1 - bw, h - 1 - bw), max(0, rad - bw), fill=0)
        canvas.paste(bimg, (pad, pad), ring)
    return canvas


def main():
    folder = sys.argv[1]
    out = sys.argv[2] if len(sys.argv) > 2 else 'preview.png'
    sk = json.load(open(os.path.join(folder, 'skin.json'), encoding='utf-8'))
    bg = Image.new('RGBA', (900, 1000), (14, 8, 20, 255))
    y = 30
    for side, texts in (('in', [(300, 90), (520, 140)]), ('out', [(420, 90), (260, 70), (560, 160)]), ('in', [(380, 70)]), ('out', [(300, 90)])):
        layer = sk.get(side)
        for (bw, bh) in texts:
            if layer:
                b = bubble(layer, folder, (bw, bh))
                s = b.width // 3
                x = 20 if side == 'in' else 900 - 20 - b.width // 3
                b = b.resize((b.width // 3 * 2 // 2, b.height // 3 * 2 // 2)) if False else b.resize((b.width // 3, b.height // 3), Image.LANCZOS)
                bg.alpha_composite(b, (x, y))
            y += bh + 40
    bg.convert('RGB').save(out)
    print('сохранено', out)


if __name__ == '__main__':
    main()

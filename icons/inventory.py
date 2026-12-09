#!/usr/bin/env python3
"""Опись всех значков клиента: icons/inventory.json, icons/INVENTORY.md и листы-превью icons/sheets/*.png.
Запуск из корня репозитория: python3 icons/inventory.py   (нужен Pillow)
Разработчик: @yfeeeee"""
import json, os, re, sys, colorsys
from PIL import Image, ImageDraw, ImageFont

RES = 'TMessagesProj/src/main/res'
OUT = 'icons'
DENS = {'mdpi': 1.0, 'hdpi': 1.5, 'xhdpi': 2.0, 'xxhdpi': 3.0}


def mono_kind(img):
    """mask — одноцветный значок (приложение красит его само); color — цветной (цвета важны)."""
    im = img.convert('RGBA')
    px = [p for p in im.getdata() if p[3] > 40]
    if not px:
        return 'mask'
    sat = 0
    for r, g, b, a in px[:6000]:
        h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
        if s > 0.25 and v > 0.25:
            sat += 1
    return 'color' if sat / float(min(len(px), 6000)) > 0.25 else 'mask'


def vec_size(path):
    try:
        t = open(path, encoding='utf-8').read(3000)
        w = re.search(r'android:width="([\d.]+)dp"', t)
        h = re.search(r'android:height="([\d.]+)dp"', t)
        return (float(w.group(1)), float(h.group(1))) if w and h else None
    except Exception:
        return None


def main():
    items = {}
    base = os.path.join(RES, 'drawable-xxhdpi')
    for f in sorted(os.listdir(base)):
        n, e = os.path.splitext(f)
        if e.lower() not in ('.webp', '.png'):
            continue
        try:
            im = Image.open(os.path.join(base, f))
            items[n] = {'name': n, 'kind': 'bitmap', 'xxhdpi': list(im.size), 'tint': mono_kind(im)}
        except Exception:
            pass
    vdir = os.path.join(RES, 'drawable')
    for f in sorted(os.listdir(vdir)):
        n, e = os.path.splitext(f)
        if e == '.xml' and n not in items:
            s = vec_size(os.path.join(vdir, f))
            if s:
                items[n] = {'name': n, 'kind': 'vector', 'dp': list(s)}
    os.makedirs(os.path.join(OUT, 'sheets'), exist_ok=True)
    json.dump(sorted(items.values(), key=lambda x: x['name']), open(os.path.join(OUT, 'inventory.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=0)

    cats = {}
    for it in items.values():
        m = re.match(r'([a-z]+)_', it['name'])
        cats.setdefault(m.group(1) if m else 'other', []).append(it)
    with open(os.path.join(OUT, 'INVENTORY.md'), 'w', encoding='utf-8') as md:
        md.write('# Опись значков\n\nАвтогенерация `icons/inventory.py`. bitmap — картинка (размер в px для xxhdpi), vector — xml (размер в dp).\n`mask` — одноцветный значок, приложение красит его само: рисуй **белым с прозрачностью**. `color` — цветной, цвета сохраняются.\n\n')
        md.write('Всего: %d (bitmap: %d, vector: %d)\n\n' % (len(items), sum(1 for i in items.values() if i['kind'] == 'bitmap'), sum(1 for i in items.values() if i['kind'] == 'vector')))
        for c in sorted(cats):
            md.write('## %s (%d)\n' % (c, len(cats[c])))
            for it in sorted(cats[c], key=lambda x: x['name']):
                if it['kind'] == 'bitmap':
                    md.write('- `%s` %dx%d px %s\n' % (it['name'], it['xxhdpi'][0], it['xxhdpi'][1], it['tint']))
                else:
                    md.write('- `%s` %gx%g dp vector\n' % (it['name'], it['dp'][0], it['dp'][1]))
            md.write('\n')

    # листы-превью растровых значков на тёмном фоне, mask — белым
    bit = sorted([i for i in items.values() if i['kind'] == 'bitmap'], key=lambda x: x['name'])
    cell, cols, rows = 110, 10, 9
    per = cols * rows
    try:
        font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 9)
    except Exception:
        font = ImageFont.load_default()
    for s in range(0, len(bit), per):
        sheet = Image.new('RGB', (cols * cell, rows * cell), (30, 20, 40))
        d = ImageDraw.Draw(sheet)
        for k, it in enumerate(bit[s:s + per]):
            x, y = (k % cols) * cell, (k // cols) * cell
            for ext in ('.webp', '.png'):
                p = os.path.join(base, it['name'] + ext)
                if os.path.exists(p):
                    im = Image.open(p).convert('RGBA')
                    if im.width > 72 or im.height > 72:
                        im.thumbnail((72, 72))
                    if it['tint'] == 'mask':
                        a = im.getchannel('A')
                        im = Image.merge('RGBA', (a, a, a, a))
                    sheet.paste(im, (x + (cell - im.width) // 2, y + 8 + (72 - im.height) // 2), im)
                    break
            d.text((x + 3, y + 88), it['name'][:20], fill=(220, 200, 255), font=font)
        sheet.save(os.path.join(OUT, 'sheets', 'sheet_%02d.png' % (s // per + 1)))
    print('значков: %d, листов: %d' % (len(items), (len(bit) + per - 1) // per))


if __name__ == '__main__':
    main()

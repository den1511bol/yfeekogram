#!/usr/bin/env python3
"""Применяет перерисованные значки из icons/pack/ к ресурсам клиента.
Положи в icons/pack/ файлы <имя_значка>.png|webp|svg (имя — из INVENTORY.md), нарисованные в размере xxhdpi (или любом с теми же пропорциями).
Запуск из корня репозитория:
    python3 icons/apply.py            # применить всё из icons/pack
    python3 icons/apply.py --check    # только проверить, ничего не менять
Скрипт сам делает mdpi/hdpi/xhdpi/xxhdpi, для xml-векторов удаляет xml и кладёт картинки.
SVG поддерживается, если установлен cairosvg. Разработчик: @yfeeeee"""
import json, os, re, sys, glob, colorsys
from PIL import Image

RES = os.environ.get('YFEE_RES', 'TMessagesProj/src/main/res')
PACK = 'icons/pack'
DENS = [('mdpi', 1.0), ('hdpi', 1.5), ('xhdpi', 2.0), ('xxhdpi', 3.0)]
check_only = '--check' in sys.argv


def load(path):
    if path.lower().endswith('.svg'):
        import cairosvg, io
        return Image.open(io.BytesIO(cairosvg.svg2png(url=path, output_width=1024))).convert('RGBA')
    return Image.open(path).convert('RGBA')


def sat_share(im):
    px = [p for p in im.getdata() if p[3] > 40][:6000]
    if not px:
        return 0
    n = 0
    for r, g, b, a in px:
        h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
        if s > 0.25 and v > 0.25:
            n += 1
    return n / float(len(px))


def vec_dp(name):
    p = os.path.join(RES, 'drawable', name + '.xml')
    if not os.path.exists(p):
        return None
    t = open(p, encoding='utf-8').read(3000)
    w = re.search(r'android:width="([\d.]+)dp"', t)
    h = re.search(r'android:height="([\d.]+)dp"', t)
    return (float(w.group(1)), float(h.group(1))) if w and h else None


def main():
    inv = {i['name']: i for i in json.load(open('icons/inventory.json', encoding='utf-8'))}
    files = sorted(glob.glob(os.path.join(PACK, '*.png')) + glob.glob(os.path.join(PACK, '*.webp')) + glob.glob(os.path.join(PACK, '*.svg')))
    if not files:
        print('в icons/pack/ нет файлов')
        return
    ok = bad = 0
    for f in files:
        name = os.path.splitext(os.path.basename(f))[0]
        it = inv.get(name)
        if not it:
            print('! %s: нет такого значка в INVENTORY.md' % name)
            bad += 1
            continue
        try:
            im = load(f)
        except Exception as e:
            print('! %s: не открылся (%s)' % (name, e))
            bad += 1
            continue
        if it['kind'] == 'bitmap':
            tw, th = it['xxhdpi']
            sizes = {d: (max(1, round(tw * k / 3.0)), max(1, round(th * k / 3.0))) for d, k in DENS}
            if it['tint'] == 'mask' and sat_share(im) > 0.25:
                print('? %s: должен быть одноцветным (белым с прозрачностью), у тебя цветной, приложение перекрасит его' % name)
        else:
            dw, dh = it['dp']
            sizes = {d: (max(1, round(dw * k)), max(1, round(dh * k))) for d, k in DENS}
        ratio_old = sizes['xxhdpi'][0] / float(sizes['xxhdpi'][1])
        ratio_new = im.width / float(im.height)
        if abs(ratio_old - ratio_new) > 0.08:
            print('? %s: пропорции %.2f вместо %.2f, картинка будет сплющена' % (name, ratio_new, ratio_old))
        if check_only:
            ok += 1
            continue
        for d, (w, h) in sizes.items():
            out = im.resize((w, h), Image.LANCZOS)
            folder = os.path.join(RES, 'drawable-' + d)
            for ext in ('.webp', '.png'):
                old = os.path.join(folder, name + ext)
                if os.path.exists(old):
                    os.remove(old)
            out.save(os.path.join(folder, name + '.webp'), 'WEBP', lossless=True)
        if it['kind'] == 'vector':
            for xml in glob.glob(os.path.join(RES, 'drawable*', name + '.xml')):
                os.remove(xml)
        ok += 1
    print(('проверено' if check_only else 'применено') + ': %d, с ошибками: %d' % (ok, bad))


if __name__ == '__main__':
    main()
